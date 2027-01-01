package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Test

class AttendanceDeductionCalculatorTest {
    @Test
    fun countsUniqueDaysAndAvoidsDoubleDeductions() {
        val result = AttendanceDeductionCalculator.calculate(
            listOf(
                "2026-01-01" to "إجازة بدون مرتب",
                "2026-01-01" to "غياب",
                "2026-01-02" to "غياب",
                "2026-01-02" to "نص يوم",
                "2026-01-03" to "نص يوم",
                "2025-12-31" to "غياب"
            ),
            "2026"
        )
        assertEquals(1, result.unpaidLeaveDays)
        assertEquals(1, result.absenceDays)
        assertEquals(1, result.halfDays)
    }
    @Test
    fun halfDayUnpaidLeaveIsSeparateAndHasPriorityOverAbsence() {
        val result = AttendanceDeductionCalculator.calculate(listOf("2026-02-01" to "نص يوم بدون مرتب", "2026-02-01" to "غياب", "2026-02-02" to "نص يوم بدون مرتب", "2026-02-02" to "نص يوم", "2026-02-03" to "إجازة بدون مرتب", "2026-02-03" to "نص يوم بدون مرتب"), "2026")
        assertEquals(1, result.unpaidLeaveDays)
        assertEquals(2, result.unpaidHalfLeaveDays)
        assertEquals(0, result.absenceDays)
        assertEquals(0, result.halfDays)
    }
}
