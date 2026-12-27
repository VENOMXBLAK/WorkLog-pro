package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AttendanceTimeCalculatorTest {
    @Test
    fun calculatesNormalShiftDuration() {
        assertEquals(480, AttendanceTimeCalculator.durationMinutes("09:00", "17:00"))
    }

    @Test
    fun calculatesOvernightShiftDuration() {
        assertEquals(360, AttendanceTimeCalculator.durationMinutes("22:00", "04:00"))
    }

    @Test
    fun calculatesMinutePrecision() {
        assertEquals(495, AttendanceTimeCalculator.durationMinutes("08:15", "16:30"))
    }

    @Test
    fun rejectsEqualTimes() {
        assertNull(AttendanceTimeCalculator.durationMinutes("09:00", "09:00"))
    }

    @Test
    fun rejectsMalformedOrOutOfRangeTimes() {
        assertNull(AttendanceTimeCalculator.durationMinutes("9am", "17:00"))
        assertNull(AttendanceTimeCalculator.durationMinutes("24:00", "17:00"))
        assertNull(AttendanceTimeCalculator.durationMinutes("09:60", "17:00"))
    }
}