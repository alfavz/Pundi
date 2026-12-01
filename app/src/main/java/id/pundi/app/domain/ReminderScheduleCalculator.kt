package id.pundi.app.domain

import java.time.ZonedDateTime

object ReminderScheduleCalculator {
    private val shortDayNames = mapOf(
        1 to "Sen",
        2 to "Sel",
        3 to "Rab",
        4 to "Kam",
        5 to "Jum",
        6 to "Sab",
        7 to "Min",
    )

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDays: Set<Int>,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long {
        val activeDays = if (repeatDays.isEmpty()) {
            setOf(1, 2, 3, 4, 5, 6, 7)
        } else {
            repeatDays.filter { it in 1..7 }.toSet().ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
        }
        val clampedHour = hour.coerceIn(0, 23)
        val clampedMinute = minute.coerceIn(0, 59)

        for (offset in 0L..7L) {
            val candidateDate = now.toLocalDate().plusDays(offset)
            if (candidateDate.dayOfWeek.value !in activeDays) continue
            val candidate = now
                .withYear(candidateDate.year)
                .withMonth(candidateDate.monthValue)
                .withDayOfMonth(candidateDate.dayOfMonth)
                .withHour(clampedHour)
                .withMinute(clampedMinute)
                .withSecond(0)
                .withNano(0)
            if (candidate.isAfter(now)) {
                return candidate.toInstant().toEpochMilli()
            }
        }

        // Fallback 7 days ahead (unreachable when activeDays is non-empty)
        return now.plusDays(7)
            .withHour(clampedHour)
            .withMinute(clampedMinute)
            .withSecond(0)
            .withNano(0)
            .toInstant()
            .toEpochMilli()
    }

    fun formatTime(hour: Int, minute: Int): String =
        "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun formatRepeatDays(repeatDays: Set<Int>): String {
        val normalized = repeatDays.filter { it in 1..7 }.sorted()
        if (normalized.isEmpty() || normalized.size == 7) return "Setiap Hari"
        if (normalized == listOf(1, 2, 3, 4, 5)) return "Senin - Jumat"
        if (normalized == listOf(6, 7)) return "Akhir Pekan"
        return normalized.mapNotNull { shortDayNames[it] }.joinToString(", ")
    }
}
