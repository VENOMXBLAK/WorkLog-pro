package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupEncryptionTest {
    @Test
    fun encryptedBackupRoundTrips() {
        val original = """{"format":"WorkLogProBackup","salary":12500.0}"""
        val encrypted = BackupEncryption.encrypt(original, "safe-pass-123")
        assertTrue(BackupEncryption.isEncrypted(encrypted))
        assertFalse(encrypted.contains("WorkLogProBackup"))
        assertEquals(original, BackupEncryption.decrypt(encrypted, "safe-pass-123"))
    }

    @Test
    fun eachBackupUsesFreshRandomSaltAndIv() {
        val first = BackupEncryption.encrypt("same data", "safe-pass-123")
        val second = BackupEncryption.encrypt("same data", "safe-pass-123")
        assertNotEquals(first, second)
    }

    @Test(expected = Exception::class)
    fun wrongPasswordIsRejected() {
        val encrypted = BackupEncryption.encrypt("private data", "safe-pass-123")
        BackupEncryption.decrypt(encrypted, "wrong-pass-123")
    }

    @Test(expected = Exception::class)
    fun modifiedCiphertextIsRejected() {
        val encrypted = BackupEncryption.encrypt("private data", "safe-pass-123")
        val chars = encrypted.toCharArray()
        val index = BackupEncryption.PREFIX.length + 24
        chars[index] = if(chars[index] == 'A') 'B' else 'A'
        val changed = String(chars)
        BackupEncryption.decrypt(changed, "safe-pass-123")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsShortPassword() {
        BackupEncryption.encrypt("data", "short")
    }
}
