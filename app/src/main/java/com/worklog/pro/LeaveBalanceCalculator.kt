package com.worklog.pro

object LeaveBalanceCalculator {
    /** Legacy "إجازة" records and explicit annual leave consume the annual allowance. */
    fun usedLeaveDays(records: List<Pair<String, String>>, year: String): Int {
        return records.asSequence()
            .filter { (date, type) -> date.startsWith("$year-") && (type == "إجازة" || type == "إجازة سنوية") }
            .map { it.first }
            .distinct()
            .count()
    }

    /** Unpaid leave is counted separately and deducted from salary, never from annual balance. */
    fun unpaidLeaveDays(records: List<Pair<String, String>>, year: String): Int {
        return records.asSequence()
            .filter { (date, type) -> date.startsWith("$year-") && type == "إجازة بدون مرتب" }
            .map { it.first }
            .distinct()
            .count()
    }

    fun remainingLeave(annualAllowance: Int, usedDays: Int): Int {
        require(annualAllowance >= 0) { "Annual allowance cannot be negative" }
        require(usedDays >= 0) { "Used days cannot be negative" }
        return (annualAllowance - usedDays).coerceAtLeast(0)
    }
}