package com.worklog.pro

data class AttendanceDeductionDays(
    val unpaidLeaveDays: Int,
    val absenceDays: Int,
    val halfDays: Int
)

/** Counts unique dates and prevents charging the same date more than once. */
object AttendanceDeductionCalculator {
    fun calculate(records: List<Pair<String, String>>, year: String): AttendanceDeductionDays {
        val inYear = records.filter { it.first.startsWith("$year-") }
        val unpaid = inYear.filter { it.second == "إجازة بدون مرتب" }.map { it.first }.toSet()
        val absent = inYear.filter { it.second == "غياب" }.map { it.first }.toSet() - unpaid
        val half = inYear.filter { it.second == "نص يوم" }.map { it.first }.toSet() - unpaid - absent
        return AttendanceDeductionDays(unpaid.size, absent.size, half.size)
    }
}
