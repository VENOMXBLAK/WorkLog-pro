package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Test

class AttendanceSummaryCalculatorTest {
    @Test
    fun countsUniqueDaysAndSumsMultipleShifts() {
        val result = AttendanceSummaryCalculator.summarize(
            listOf("2026-12-01" to 480, "2026-12-01" to 120, "2026-12-02" to 420)
        )
        assertEquals(2, result.attendanceDays)
        assertEquals(1020, result.totalMinutes)
        assertEquals(510.0, result.averageMinutesPerDay, 0.001)
    }

    @Test
    fun emptyMonthHasZeroAttendance() {
        val result = AttendanceSummaryCalculator.summarize(emptyList())
        assertEquals(0, result.attendanceDays)
        assertEquals(0, result.totalMinutes)
        assertEquals(0.0, result.averageMinutesPerDay, 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeWorkedMinutes() {
        AttendanceSummaryCalculator.summarize(listOf("2026-12-01" to -1))
    }
}