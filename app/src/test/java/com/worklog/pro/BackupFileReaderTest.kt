package com.worklog.pro

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupFileReaderTest {
    @Test
    fun readsUtf8WithinLimit() {
        val value = """{"format":"WorkLogProBackup"}"""
        assertEquals(value, BackupFileReader.readUtf8(ByteArrayInputStream(value.toByteArray()), 128))
    }

    @Test
    fun rejectsFilesLargerThanLimit() {
        val input = ByteArrayInputStream(ByteArray(11) { 65 })
        assertThrows(IllegalArgumentException::class.java) {
            BackupFileReader.readUtf8(input, 10)
        }
    }

    @Test
    fun rejectsEmptyFiles() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupFileReader.readUtf8(ByteArrayInputStream(ByteArray(0)))
        }
    }
}
