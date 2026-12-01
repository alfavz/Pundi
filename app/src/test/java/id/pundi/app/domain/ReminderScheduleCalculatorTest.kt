package id.pundi.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduleCalculatorTest {
    @Test
    fun computeNextTriggerMillis_picksSameDayIfLater() {
        val zone = ZoneId.of("Asia/Jakarta")
        // Sunday 2026-11-29 08:30 (ISO day 7)
        val now = ZonedDateTime.of(2026, 11, 29, 8, 30, 0, 0, zone)

        val trigger = ReminderScheduleCalculator.computeNextTriggerMillis(
            hour = 19,
            minute = 15,
            repeatDays = emptySet(),
            now = now,
        )

        val scheduled = Instant.ofEpochMilli(trigger).atZone(zone)
        assertEquals(2026, scheduled.year)
        assertEquals(11, scheduled.monthValue)
        assertEquals(29, scheduled.dayOfMonth)
        assertEquals(19, scheduled.hour)
        assertEquals(15, scheduled.minute)
    }

    @Test
    fun computeNextTriggerMillis_skipsNonMatchingDays() {
        val zone = ZoneId.of("Asia/Jakarta")
        // Sunday 2026-11-29 20:00 (ISO day 7)
        val now = ZonedDateTime.of(2026, 11, 29, 20, 0, 0, 0, zone)

        // Repeat only on Wednesday (3)
        val trigger = ReminderScheduleCalculator.computeNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDays = setOf(3),
            now = now,
        )

        val scheduled = Instant.ofEpochMilli(trigger).atZone(zone)
        assertEquals(2026, scheduled.year)
        assertEquals(12, scheduled.monthValue)
        assertEquals(2, scheduled.dayOfMonth)
        assertEquals(7, scheduled.hour)
        assertEquals(0, scheduled.minute)
    }

    @Test
    fun formatRepeatDays_formatsReadableLabels() {
        assertEquals("Setiap Hari", ReminderScheduleCalculator.formatRepeatDays(emptySet()))
        assertEquals("Setiap Hari", ReminderScheduleCalculator.formatRepeatDays(setOf(1, 2, 3, 4, 5, 6, 7)))
        assertEquals("Senin - Jumat", ReminderScheduleCalculator.formatRepeatDays(setOf(1, 2, 3, 4, 5)))
        assertEquals("Akhir Pekan", ReminderScheduleCalculator.formatRepeatDays(setOf(6, 7)))
        assertEquals("Sen, Rab, Jum", ReminderScheduleCalculator.formatRepeatDays(setOf(5, 1, 3)))
    }
}
