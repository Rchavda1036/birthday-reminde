package com.birthdayheadsup.app

import com.birthdayheadsup.app.data.local.EventEntity
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.domain.DateCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DateCalculatorTest {

    @Test
    fun `countdown labels match Today Tomorrow and In X days`() {
        val today = LocalDate.of(2026, 12, 26)
        assertEquals("Today", DateCalculator.countdownLabel(DateCalculator.daysUntil(12, 26, today)))
        assertEquals("Tomorrow", DateCalculator.countdownLabel(DateCalculator.daysUntil(12, 27, today)))
        assertEquals("In 5 days", DateCalculator.countdownLabel(DateCalculator.daysUntil(12, 31, today)))
        assertEquals(6L, DateCalculator.daysUntil(1, 1, today))
    }

    @Test
    fun `leap day resolves to Feb 28 in non-leap year and Feb 29 in leap year`() {
        assertEquals(LocalDate.of(2027, 2, 28), DateCalculator.resolveDateInYear(2027, 2, 29))
        assertEquals(LocalDate.of(2028, 2, 29), DateCalculator.resolveDateInYear(2028, 2, 29))
    }

    @Test
    fun `hideAge suppresses turning age even when birth year is saved`() {
        val today = LocalDate.of(2026, 5, 1)
        val visible = EventWithReminders(
            EventEntity(name = "Aarav", day = 10, month = 5, year = 2000, hideAge = false)
        )
        val hidden = EventWithReminders(
            EventEntity(name = "Maya", day = 10, month = 5, year = 2000, hideAge = true)
        )
        assertEquals(26, visible.displayYears(today))
        assertEquals("Turning 26", visible.displayYearsLabel(today))
        assertNull(hidden.displayYears(today))
        assertNull(hidden.displayYearsLabel(today))
    }

    @Test
    fun `anniversary formats ordinal years correctly`() {
        val today = LocalDate.of(2026, 1, 1)
        val anniv = EventWithReminders(
            EventEntity(
                name = "Mom & Dad",
                eventType = "ANNIVERSARY",
                day = 15,
                month = 2,
                year = 2005,
                hideAge = false
            )
        )
        assertEquals("21st anniversary", anniv.displayYearsLabel(today))
        assertEquals("11th", DateCalculator.ordinal(11))
        assertEquals("12th", DateCalculator.ordinal(12))
        assertEquals("13th", DateCalculator.ordinal(13))
        assertEquals("22nd", DateCalculator.ordinal(22))
        assertEquals("23rd", DateCalculator.ordinal(23))
    }

    @Test
    fun `nextTriggerMillis rolls forward when date already passed`() {
        val zone = ZoneId.of("UTC")
        val now = LocalDate.of(2026, 6, 10).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val trigger = DateCalculator.nextTriggerMillis(
            month = 6,
            day = 10,
            baseHour = 9,
            baseMinute = 0,
            daysBefore = 0,
            nowMillis = now,
            zoneId = zone
        )
        assertTrue(trigger > now)
    }
}
