package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Test

class PinAttemptPolicyTest {
    @Test
    fun appliesProgressiveLockoutsAtFiveTenAndFifteenFailures() {
        assertEquals(0L, PinAttemptPolicy.lockDurationMillis(4))
        assertEquals(30_000L, PinAttemptPolicy.lockDurationMillis(5))
        assertEquals(300_000L, PinAttemptPolicy.lockDurationMillis(10))
        assertEquals(1_800_000L, PinAttemptPolicy.lockDurationMillis(15))
    }

    @Test
    fun calculatesRemainingLockTimeWithoutNegativeValues() {
        assertEquals(10_000L, PinAttemptPolicy.remainingMillis(20_000L, 10_000L))
        assertEquals(0L, PinAttemptPolicy.remainingMillis(10_000L, 20_000L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeAttemptCount() {
        PinAttemptPolicy.lockDurationMillis(-1)
    }
}
