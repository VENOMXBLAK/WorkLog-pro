package com.worklog.pro

import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based authenticated encryption for portable backups.
 * The password and derived key are never persisted by this class.
 */
object BackupEncryption {
    const val PREFIX = "WORKLOG_ENC_V1:"
    const val MAX_PLAINTEXT_BACKUP_BYTES = 25 * 1024 * 1024
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 200_000
    private const val KEY_BITS = 256
    private val random = SecureRandom()

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    fun encrypt(plainText: String, password: String): String {
        require(password.length in 8..1024) { "Password length must be between 8 and 1024 characters" }
        require(plainText.toByteArray(Charsets.UTF_8).size <= MAX_PLAINTEXT_BACKUP_BYTES) { "Backup exceeds the allowed size" }
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(TAG_BITS, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val payload = salt + iv + encrypted
        return PREFIX + Base64Codec.encode(payload)
    }

    fun decrypt(encryptedText: String, password: String): String {
        require(isEncrypted(encryptedText)) { "Unsupported backup format" }
        require(password.isNotEmpty() && password.length <= 1024) { "Password length is invalid" }
        val payload = Base64Codec.decode(encryptedText.removePrefix(PREFIX).trim())
        require(payload.size >= SALT_BYTES + IV_BYTES + 16) { "Backup is incomplete" }
        val salt = payload.copyOfRange(0, SALT_BYTES)
        val iv = payload.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
        val encrypted = payload.copyOfRange(SALT_BYTES + IV_BYTES, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
                .generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}

/** Platform-independent Base64 codec for JVM tests and API 23 devices. */
private object Base64Codec {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    fun encode(data: ByteArray): String {
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val a = data[i].toInt() and 255
            val hasB = i + 1 < data.size
            val hasC = i + 2 < data.size
            val b = if (hasB) data[i + 1].toInt() and 255 else 0
            val c = if (hasC) data[i + 2].toInt() and 255 else 0
            out.append(ALPHABET[a ushr 2])
            out.append(ALPHABET[((a and 3) shl 4) or (b ushr 4)])
            out.append(if (hasB) ALPHABET[((b and 15) shl 2) or (c ushr 6)] else '=')
            out.append(if (hasC) ALPHABET[c and 63] else '=')
            i += 3
        }
        return out.toString()
    }
    fun decode(value: String): ByteArray {
        val clean = value.filterNot { it.isWhitespace() }
        require(clean.isNotEmpty() && clean.length % 4 == 0)
        val out = ByteArrayOutputStream((clean.length / 4) * 3)
        var i = 0
        while (i < clean.length) {
            val c0 = clean[i]; val c1 = clean[i + 1]
            val c2 = clean[i + 2]; val c3 = clean[i + 3]
            val a = ALPHABET.indexOf(c0); val b = ALPHABET.indexOf(c1)
            require(a >= 0 && b >= 0)
            val padC = c2 == '='; val padD = c3 == '='
            require(!padC || padD)
            val c = if (padC) 0 else ALPHABET.indexOf(c2)
            val d = if (padD) 0 else ALPHABET.indexOf(c3)
            require((padC || c >= 0) && (padD || d >= 0))
            require(i + 4 == clean.length || (!padC && !padD))
            out.write((a shl 2) or (b ushr 4))
            if (!padC) out.write(((b and 15) shl 4) or (c ushr 2))
            if (!padD) out.write(((c and 3) shl 6) or d)
            i += 4
        }
        return out.toByteArray()
    }
}
