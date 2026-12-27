package com.worklog.pro

data class AttendanceSummary(
    val attendanceDays: Int,
    val totalMinutes: Int,
    val averageMinutesPerDay: Double
)

object AttendanceSummaryCalculator {
    /**
     * Each pair contains an ISO date and the recorded worked minutes for one shift.
     * Multiple shifts on the same date count as one attendance day.
     */
    fun summarize(shifts: List<Pair<String, Int>>): AttendanceSummary {
        require(shifts.all { it.second >= 0 }) { "Worked minutes cannot be negative" }
        val days = shifts.map { it.first }.distinct().size
        val total = shifts.sumOf { it.second }
        return AttendanceSummary(
            attendanceDays = days,
            totalMinutes = total,
            averageMinutesPerDay = if (days == 0) 0.0 else total.toDouble() / days
        )
    }
}