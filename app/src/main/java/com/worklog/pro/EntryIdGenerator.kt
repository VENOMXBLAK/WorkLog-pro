package com.worklog.pro

/**
 * Produces positive, unique record IDs even when multiple entries are created
 * during the same millisecond or the device clock moves backwards.
 */
object EntryIdGenerator {
    fun next(nowMillis: Long, existingIds: Collection<Long>): Long {
        require(nowMillis > 0L) { "Current time must be positive" }
        val maxExisting = existingIds.maxOrNull() ?: 0L
        require(maxExisting < Long.MAX_VALUE) { "No record IDs remain" }
        return maxOf(nowMillis, maxExisting + 1L)
    }
}
