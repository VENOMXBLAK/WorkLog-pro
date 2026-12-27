package com.worklog.pro

object LeaveBalanceCalculator {
    /**
     * Only full "إجازة" records consume annual leave.
     * Multiple records on the same date count as one leave day.
     */
    fun usedLeaveDays(records: List<Pair<String, String>>, year: String): Int {
        return records.asSequence()
            .filter { (date, type) -> date.startsWith("$year-") && type == "إجازة" }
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