package com.worklog.pro

import kotlin.math.roundToLong

data class PayrollInput(
    val monthlySalary: Double,
    val workDaysInMonth: Int,
    val hoursPerWorkDay: Int = 8,
    val lateMinutes: Int = 0,
    val permissionMinutes: Int = 0,
    val overtimeMinutes: Int = 0,
    val bonuses: Double = 0.0,
    val manualDeductions: Double = 0.0,
    val unpaidLeaveDays: Int = 0,
    val absentDays: Int = 0,
    val halfDays: Int = 0
)

data class PayrollResult(
    val dailyRate: Double,
    val hourlyRate: Double,
    val minuteRate: Double,
    val lateDeduction: Double,
    val permissionDeduction: Double,
    val overtimePay: Double,
    val bonuses: Double,
    val manualDeductions: Double,
    val unpaidLeaveDeduction: Double,
    val absenceDeduction: Double,
    val halfDayDeduction: Double,
    val totalDeductions: Double,
    val netExpected: Double
)

/** Personal payroll engine. Employer-specific policies are never assumed. */
object PayrollCalculator {
    fun calculate(input: PayrollInput): PayrollResult {
        require(input.monthlySalary.isFinite() && input.monthlySalary >= 0.0) { "Monthly salary must be finite and non-negative" }
        require(input.workDaysInMonth > 0) { "Work days must be greater than zero" }
        require(input.hoursPerWorkDay > 0) { "Work hours must be greater than zero" }
        require(input.lateMinutes >= 0 && input.permissionMinutes >= 0 && input.overtimeMinutes >= 0) {
            "Recorded minutes cannot be negative"
        }
        require(input.unpaidLeaveDays >= 0) { "Unpaid leave days cannot be negative" }
        require(input.absentDays >= 0) { "Absent days cannot be negative" }
        require(input.halfDays >= 0) { "Half days cannot be negative" }
        require(input.bonuses.isFinite() && input.manualDeductions.isFinite() && input.bonuses >= 0.0 && input.manualDeductions >= 0.0) { "Bonuses and deductions must be finite and non-negative" }
        val daily = input.monthlySalary / input.workDaysInMonth
        val hourly = daily / input.hoursPerWorkDay
        val minute = hourly / 60.0
        val late = money(minute * input.lateMinutes)
        val permission = money(minute * input.permissionMinutes)
        val overtime = money(minute * input.overtimeMinutes)
        val bonus = money(input.bonuses)
        val manual = money(input.manualDeductions)
        val unpaidLeave = money(daily * input.unpaidLeaveDays)
        val absence = money(daily * input.absentDays)
        val halfDay = money(daily * 0.5 * input.halfDays)
        val deductions = money(late + permission + manual + unpaidLeave + absence + halfDay)
        val net = money((input.monthlySalary + overtime + bonus - deductions).coerceAtLeast(0.0))
        return PayrollResult(
            dailyRate = money(daily), hourlyRate = money(hourly), minuteRate = money(minute),
            lateDeduction = late, permissionDeduction = permission, overtimePay = overtime,
            bonuses = bonus, manualDeductions = manual, unpaidLeaveDeduction = unpaidLeave,
            absenceDeduction = absence, halfDayDeduction = halfDay, totalDeductions = deductions, netExpected = net
        )
    }
    private fun money(value: Double): Double = (value * 100.0).roundToLong() / 100.0
}