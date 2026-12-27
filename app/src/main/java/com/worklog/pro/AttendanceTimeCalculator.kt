package com.worklog.pro

object AttendanceTimeCalculator {
    /**
     * Returns elapsed minutes between 24-hour HH:mm values.
     * An end time earlier than the start time is treated as an overnight shift.
     * Equal or malformed times are rejected because they are ambiguous.
     */
    fun durationMinutes(start: String, end: String): Int? {
        return try {
            val a = start.split(":")
            val b = end.split(":")
            if (a.size != 2 || b.size != 2) return null
            val fromHour = a[0].toInt()
            val fromMinute = a[1].toInt()
            val toHour = b[0].toInt()
            val toMinute = b[1].toInt()
            if (fromHour !in 0..23 || toHour !in 0..23 ||
                fromMinute !in 0..59 || toMinute !in 0..59) return null
            val from = fromHour * 60 + fromMinute
            val to = toHour * 60 + toMinute
            if (from == to) return null
            if (to > from) to - from else to + 1440 - from
        } catch (_: Exception) {
            null
        }
    }
}