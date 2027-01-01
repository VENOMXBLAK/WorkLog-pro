package com.worklog.pro

import kotlin.math.roundToLong

data class PayrollInput(val monthlySalary: Double, val workDaysInMonth: Int, val hoursPerWorkDay: Int = 8, val lateMinutes: Int = 0, val permissionMinutes: Int = 0, val overtimeMinutes: Int = 0, val bonuses: Double = 0.0, val manualDeductions: Double = 0.0, val unpaidLeaveDays: Int = 0, val absentDays: Int = 0, val halfDays: Int = 0, val unpaidHalfLeaveDays: Int = 0)

data class PayrollResult(val dailyRate: Double, val hourlyRate: Double, val minuteRate: Double, val lateDeduction: Double, val permissionDeduction: Double, val overtimePay: Double, val bonuses: Double, val manualDeductions: Double, val unpaidLeaveDeduction: Double, val absenceDeduction: Double, val halfDayDeduction: Double, val totalDeductions: Double, val netExpected: Double, val unpaidHalfLeaveDeduction: Double = 0.0)

object PayrollCalculator {
    fun calculate(input: PayrollInput): PayrollResult {
        require(input.monthlySalary.isFinite() && input.monthlySalary >= 0.0)
        require(input.workDaysInMonth > 0 && input.hoursPerWorkDay > 0)
        require(input.lateMinutes >= 0 && input.permissionMinutes >= 0 && input.overtimeMinutes >= 0)
        require(input.unpaidLeaveDays >= 0 && input.absentDays >= 0 && input.halfDays >= 0 && input.unpaidHalfLeaveDays >= 0)
        require(input.bonuses.isFinite() && input.manualDeductions.isFinite() && input.bonuses >= 0.0 && input.manualDeductions >= 0.0)
        val daily = input.monthlySalary / input.workDaysInMonth
        val hourly = daily / input.hoursPerWorkDay
        val minute = hourly / 60.0
        val late = money(minute * input.lateMinutes)
        val permission = money(minute * input.permissionMinutes)
        val overtime = money(minute * input.overtimeMinutes)
        val bonus = money(input.bonuses)
        val manual = money(input.manualDeductions)
        val unpaidLeave = money(daily * input.unpaidLeaveDays)
        val unpaidHalf = money(daily * 0.5 * input.unpaidHalfLeaveDays)
        val absence = money(daily * input.absentDays)
        val halfDay = money(daily * 0.5 * input.halfDays)
        val deductions = money(late + permission + manual + unpaidLeave + unpaidHalf + absence + halfDay)
        val net = money((input.monthlySalary + overtime + bonus - deductions).coerceAtLeast(0.0))
        return PayrollResult(money(daily), money(hourly), money(minute), late, permission, overtime, bonus, manual, unpaidLeave, absence, halfDay, deductions, net, unpaidHalf)
    }
    private fun money(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}