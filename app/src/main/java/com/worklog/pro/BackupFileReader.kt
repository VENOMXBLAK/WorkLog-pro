package com.worklog.pro

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Reads portable backup files with a hard byte limit before JSON parsing. The limit accounts for Base64 expansion of encrypted 25 MiB backups.
 * This prevents an unexpectedly large or hostile document from exhausting memory.
 */
object BackupFileReader {
    const val MAX_BACKUP_BYTES = 40 * 1024 * 1024

    fun readUtf8(input: InputStream, maxBytes: Int = MAX_BACKUP_BYTES): String {
        require(maxBytes > 0) { "Maximum size must be positive" }
        val output = ByteArrayOutputStream(minOf(maxBytes, 8192))
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            require(total <= maxBytes - count) { "Backup file exceeds the allowed size" }
            output.write(buffer, 0, count)
            total += count
        }
        require(total > 0) { "Backup file is empty" }
        return output.toByteArray().toString(Charsets.UTF_8)
    }
}
