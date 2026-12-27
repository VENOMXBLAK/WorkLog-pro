package com.worklog.pro

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts the app's private work data with an AES-256-GCM key held by Android Keystore.
 * The key is non-exportable and is not included in Android backups.
 */
class LocalDataCipher {
    companion object {
        private const val KEY_ALIAS = "worklog_local_data_aes_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFIX = "WLP_LOCAL_V1:"
        private const val IV_LENGTH = 12
        private const val TAG_LENGTH_BITS = 128
    }

    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val payload = cipher.iv + cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    fun decrypt(value: String): String {
        require(value.startsWith(PREFIX)) { "Unsupported encrypted local data format" }
        val payload = Base64.decode(value.removePrefix(PREFIX), Base64.NO_WRAP)
        require(payload.size >= IV_LENGTH + 16) { "Encrypted local data is incomplete" }
        val iv = payload.copyOfRange(0, IV_LENGTH)
        val ciphertext = payload.copyOfRange(IV_LENGTH, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}

/**
 * Transactional encrypted storage for business data. Legacy plaintext values are kept until
 * the encrypted payload has been written, read back, decrypted, and compared successfully.
 */
class EncryptedWorkLogStore(
    private val preferences: SharedPreferences,
    private val cipher: LocalDataCipher = LocalDataCipher()
) {
    companion object {
        private const val ENCRYPTED_KEY = "secure_worklog_payload_v1"
        private val LEGACY_KEYS = setOf(
            "salary", "days", "leave", "hours_per_day", "entries", "audit_log"
        )
    }

    private var payload: JSONObject? = null

    @Synchronized
    fun initializeForRecovery(): Boolean {
        payload = JSONObject()
        return true
    }

    @Synchronized
    fun initialize(): Boolean {
        return try {
            val encrypted = preferences.getString(ENCRYPTED_KEY, null)
            val loaded = if (encrypted != null) {
                JSONObject(cipher.decrypt(encrypted))
            } else {
                val legacy = JSONObject()
                for (key in LEGACY_KEYS) {
                    if (preferences.contains(key)) {
                        when (val value = preferences.all[key]) {
                            is String -> legacy.put(key, value)
                            is Int -> legacy.put(key, value)
                            is Long -> legacy.put(key, value)
                            is Boolean -> legacy.put(key, value)
                            is Float -> legacy.put(key, value.toDouble())
                            is Double -> legacy.put(key, value)
                        }
                    }
                }
                legacy
            }

            val serialized = loaded.toString()
            val previousEncrypted = encrypted
            val encryptedValue = cipher.encrypt(serialized)
            val migrationWriteSucceeded = preferences.edit().putString(ENCRYPTED_KEY, encryptedValue).commit()
            if (!migrationWriteSucceeded) {
                restoreEncryptedValue(previousEncrypted)
                throw IllegalStateException("Could not save encrypted local data")
            }
            val decrypted = try {
                cipher.decrypt(preferences.getString(ENCRYPTED_KEY, null)!!)
            } catch (error: Exception) {
                restoreEncryptedValue(previousEncrypted)
                throw error
            }
            if (decrypted != serialized) {
                restoreEncryptedValue(previousEncrypted)
                throw IllegalStateException("Encrypted local data verification failed")
            }
            val verified = JSONObject(decrypted)

            val cleanup = preferences.edit()
            LEGACY_KEYS.forEach { cleanup.remove(it) }
            check(cleanup.commit()) { "Could not finish secure data migration" }

            payload = verified
            true
        } catch (_: Exception) {
            payload = null
            false
        }
    }

    @Synchronized
    fun getString(key: String, defaultValue: String): String {
        val data = requireReady()
        return if (data.has(key) && !data.isNull(key)) data.optString(key, defaultValue) else defaultValue
    }

    @Synchronized
    fun getInt(key: String, defaultValue: Int): Int {
        val data = requireReady()
        return if (data.has(key) && !data.isNull(key)) data.optInt(key, defaultValue) else defaultValue
    }

    @Synchronized
    fun putString(key: String, value: String): Boolean {
        require(key in LEGACY_KEYS) { "Unsupported secure data key" }
        return update { it.put(key, value) }
    }

    @Synchronized
    fun putAll(values: Map<String, Any>): Boolean = update { target ->
        values.forEach { (key, value) ->
            require(key in LEGACY_KEYS) { "Unsupported secure data key" }
            when (value) {
                is String, is Int, is Long, is Boolean -> target.put(key, value)
                is Float -> {
                    require(value.isFinite())
                    target.put(key, value.toDouble())
                }
                is Double -> {
                    require(value.isFinite())
                    target.put(key, value)
                }
                else -> throw IllegalArgumentException("Unsupported secure data value")
            }
        }
    }

    private fun update(change: (JSONObject) -> Unit): Boolean {
        var previousEncrypted: String? = null
        var writeAttempted = false
        return try {
            val updated = JSONObject(requireReady().toString())
            change(updated)
            previousEncrypted = preferences.getString(ENCRYPTED_KEY, null)
            val encrypted = cipher.encrypt(updated.toString())
            writeAttempted = true
            if (!preferences.edit().putString(ENCRYPTED_KEY, encrypted).commit()) {
                restoreEncryptedValue(previousEncrypted)
                return false
            }
            val decrypted = cipher.decrypt(preferences.getString(ENCRYPTED_KEY, null)!!)
            if (decrypted != updated.toString()) {
                restoreEncryptedValue(previousEncrypted)
                return false
            }
            payload = JSONObject(decrypted)
            true
        } catch (_: Exception) {
            if (writeAttempted) restoreEncryptedValue(previousEncrypted)
            false
        }
    }

    private fun restoreEncryptedValue(previous: String?) {
        val editor = preferences.edit()
        if (previous == null) editor.remove(ENCRYPTED_KEY) else editor.putString(ENCRYPTED_KEY, previous)
        editor.commit()
    }

    private fun requireReady(): JSONObject =
        payload ?: throw IllegalStateException("Encrypted local storage is not initialized")
}
