package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Test

class LeaveBalanceCalculatorTest {
    @Test
    fun countsUniqueFullLeaveDatesOnlyWithinSelectedYear() {
        val records = listOf(
            "2026-01-03" to "إجازة سنوية",
            "2026-01-03" to "إجازة سنوية",
            "2026-02-10" to "إجازة",
            "2026-03-01" to "نص يوم",
            "2026-04-02" to "إجازة بدون مرتب",
            "2026-04-02" to "إجازة بدون مرتب",
            "2025-12-31" to "إجازة"
        )
        assertEquals(2, LeaveBalanceCalculator.usedLeaveDays(records, "2026"))
    }

    @Test
    fun unpaidLeaveIsCountedSeparatelyAndDoesNotUseAnnualBalance() {
        val records = listOf("2026-04-02" to "إجازة بدون مرتب", "2026-04-02" to "إجازة بدون مرتب", "2026-04-03" to "إجازة بدون مرتب")
        assertEquals(2, LeaveBalanceCalculator.unpaidLeaveDays(records, "2026"))
        assertEquals(0, LeaveBalanceCalculator.usedLeaveDays(records, "2026"))
    }

    @Test
    fun remainingBalanceNeverGoesBelowZero() {
        assertEquals(5, LeaveBalanceCalculator.remainingLeave(7, 2))
        assertEquals(0, LeaveBalanceCalculator.remainingLeave(7, 9))
    }
    @Test
    fun annualHalfDayConsumesHalfLeaveAndDeduplicatesSameDate() {
        val records = listOf("2026-05-01" to "نص يوم سنوي", "2026-05-01" to "نص يوم سنوي", "2026-05-02" to "نص يوم سنوي", "2026-05-03" to "إجازة سنوية", "2026-05-03" to "نص يوم سنوي")
        assertEquals(2.0, LeaveBalanceCalculator.usedLeaveUnits(records, "2026"), 0.001)
        assertEquals(19.0, LeaveBalanceCalculator.remainingLeaveUnits(21, 2.0), 0.001)
    }
}