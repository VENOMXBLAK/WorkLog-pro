package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EntryIdGeneratorTest {
    @Test
    fun usesCurrentTimeWhenItIsAheadOfExistingIds() {
        assertEquals(1_800_000_000_000L, EntryIdGenerator.next(1_800_000_000_000L, listOf(10L, 20L)))
    }

    @Test
    fun incrementsWhenSeveralRecordsShareTheSameMillisecond() {
        assertEquals(102L, EntryIdGenerator.next(100L, listOf(100L, 101L)))
    }

    @Test
    fun remainsMonotonicWhenDeviceClockMovesBackwards() {
        assertEquals(501L, EntryIdGenerator.next(400L, listOf(500L)))
    }

    @Test
    fun rejectsInvalidClockAndExhaustedIdSpace() {
        assertThrows(IllegalArgumentException::class.java) { EntryIdGenerator.next(0L, emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { EntryIdGenerator.next(10L, listOf(Long.MAX_VALUE)) }
    }
}
