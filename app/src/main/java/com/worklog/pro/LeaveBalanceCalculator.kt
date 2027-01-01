package com.worklog.pro

object LeaveBalanceCalculator {
    fun usedLeaveUnits(records: List<Pair<String, String>>, year: String): Double {
        val inYear = records.filter { it.first.startsWith("$year-") }
        val fullDates = inYear.filter { it.second == "إجازة" || it.second == "إجازة سنوية" }.map { it.first }.toSet()
        val halfDates = inYear.filter { it.second == "نص يوم سنوي" }.map { it.first }.toSet() - fullDates
        return fullDates.size.toDouble() + halfDates.size * 0.5
    }
    fun usedLeaveDays(records: List<Pair<String, String>>, year: String): Int = records.asSequence()
        .filter { (date, type) -> date.startsWith("$year-") && (type == "إجازة" || type == "إجازة سنوية") }
        .map { it.first }.distinct().count()
    fun unpaidLeaveDays(records: List<Pair<String, String>>, year: String): Int = records.asSequence()
        .filter { (date, type) -> date.startsWith("$year-") && type == "إجازة بدون مرتب" }.map { it.first }.distinct().count()
    fun remainingLeave(annualAllowance: Int, usedDays: Int): Int {
        require(annualAllowance >= 0 && usedDays >= 0)
        return (annualAllowance - usedDays).coerceAtLeast(0)
    }
    fun remainingLeaveUnits(annualAllowance: Int, usedUnits: Double): Double {
        require(annualAllowance >= 0 && usedUnits.isFinite() && usedUnits >= 0.0)
        return (annualAllowance - usedUnits).coerceAtLeast(0.0)
    }
}