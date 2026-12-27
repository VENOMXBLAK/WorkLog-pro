package com.worklog.pro

/** Progressive delay after repeated incorrect PIN attempts. */
object PinAttemptPolicy {
    fun lockDurationMillis(failedAttempts: Int): Long {
        require(failedAttempts >= 0) { "Attempt count cannot be negative" }
        return when {
            failedAttempts >= 15 -> 30L * 60L * 1000L
            failedAttempts >= 10 -> 5L * 60L * 1000L
            failedAttempts >= 5 -> 30L * 1000L
            else -> 0L
        }
    }

    fun remainingMillis(lockUntilMillis: Long, nowMillis: Long): Long =
        (lockUntilMillis - nowMillis).coerceAtLeast(0L)
}
