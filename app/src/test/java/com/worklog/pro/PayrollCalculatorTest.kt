package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Test

class PayrollCalculatorTest {
    @Test
    fun calculatesConfiguredRatesAndNetPay() {
        val result = PayrollCalculator.calculate(
            PayrollInput(
                monthlySalary = 12000.0, workDaysInMonth = 24, hoursPerWorkDay = 8,
                lateMinutes = 30, permissionMinutes = 60, overtimeMinutes = 120,
                bonuses = 50.0, manualDeductions = 10.0, unpaidLeaveDays = 1
            )
        )
        assertEquals(500.0, result.dailyRate, 0.001)
        assertEquals(62.5, result.hourlyRate, 0.001)
        assertEquals(31.25, result.lateDeduction, 0.001)
        assertEquals(62.5, result.permissionDeduction, 0.001)
        assertEquals(125.0, result.overtimePay, 0.001)
        assertEquals(500.0, result.unpaidLeaveDeduction, 0.001)
        assertEquals(603.75, result.totalDeductions, 0.001)
        assertEquals(11571.25, result.netExpected, 0.001)
    }

    @Test
    fun deductsManuallyRecordedAbsenceByDailyRate() {
        val result = PayrollCalculator.calculate(
            PayrollInput(monthlySalary = 12000.0, workDaysInMonth = 24, absentDays = 2)
        )
        assertEquals(1000.0, result.absenceDeduction, 0.001)
        assertEquals(1000.0, result.totalDeductions, 0.001)
        assertEquals(11000.0, result.netExpected, 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeAbsenceDays() {
        PayrollCalculator.calculate(
            PayrollInput(monthlySalary = 12000.0, workDaysInMonth = 24, absentDays = -1)
        )
    }

    @Test
    fun deductsHalfDayAtHalfOfDailyRate() {
        val result = PayrollCalculator.calculate(
            PayrollInput(monthlySalary = 12000.0, workDaysInMonth = 24, halfDays = 1)
        )
        assertEquals(250.0, result.halfDayDeduction, 0.001)
        assertEquals(250.0, result.totalDeductions, 0.001)
        assertEquals(11750.0, result.netExpected, 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeHalfDays() {
        PayrollCalculator.calculate(
            PayrollInput(monthlySalary = 12000.0, workDaysInMonth = 24, halfDays = -1)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroWorkDays() {
        PayrollCalculator.calculate(PayrollInput(monthlySalary = 10000.0, workDaysInMonth = 0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeMinutes() {
        PayrollCalculator.calculate(PayrollInput(monthlySalary = 10000.0, workDaysInMonth = 26, lateMinutes = -1))
    }
    @Test(expected = IllegalArgumentException::class)
    fun rejectsInfiniteSalary() {
        PayrollCalculator.calculate(PayrollInput(monthlySalary = Double.POSITIVE_INFINITY, workDaysInMonth = 24))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNaNBonus() {
        PayrollCalculator.calculate(PayrollInput(monthlySalary = 10000.0, workDaysInMonth = 24, bonuses = Double.NaN))
    }

    @Test
    fun netPayNeverFallsBelowZero() {
        val result = PayrollCalculator.calculate(
            PayrollInput(monthlySalary = 1000.0, workDaysInMonth = 20, manualDeductions = 5000.0)
        )
        assertEquals(5000.0, result.totalDeductions, 0.001)
        assertEquals(0.0, result.netExpected, 0.001)
    }

    @Test
    fun deductsUnpaidHalfDayAtHalfDailyRate() {
        val result = PayrollCalculator.calculate(PayrollInput(monthlySalary = 12000.0, workDaysInMonth = 24, unpaidHalfLeaveDays = 1))
        assertEquals(250.0, result.unpaidHalfLeaveDeduction, 0.001)
        assertEquals(250.0, result.totalDeductions, 0.001)
        assertEquals(11750.0, result.netExpected, 0.001)
    }
}