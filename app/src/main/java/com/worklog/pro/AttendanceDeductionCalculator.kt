package com.worklog.pro

data class AttendanceDeductionDays(val unpaidLeaveDays: Int, val absenceDays: Int, val halfDays: Int, val unpaidHalfLeaveDays: Int = 0)

/** One deduction per date: full unpaid > half unpaid > absence > generic half day. */
object AttendanceDeductionCalculator {
    fun calculate(records: List<Pair<String, String>>, year: String): AttendanceDeductionDays {
        val inYear = records.filter { it.first.startsWith("$year-") }
        val unpaidFull = inYear.filter { it.second == "إجازة بدون مرتب" }.map { it.first }.toSet()
        val unpaidHalf = inYear.filter { it.second == "نص يوم بدون مرتب" }.map { it.first }.toSet() - unpaidFull
        val absent = inYear.filter { it.second == "غياب" }.map { it.first }.toSet() - unpaidFull - unpaidHalf
        val half = inYear.filter { it.second == "نص يوم" }.map { it.first }.toSet() - unpaidFull - unpaidHalf - absent
        return AttendanceDeductionDays(unpaidFull.size, absent.size, half.size, unpaidHalf.size)
    }
}