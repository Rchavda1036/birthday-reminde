package com.birthdayheadsup.app.domain

import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object DateCalculator {
    private val shortFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    private val fullFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault())
    private val monthDayFullFormatter = DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault())

    /**
     * Resolves (month, day) into a valid LocalDate in [year], mapping Feb 29 to Feb 28
     * in non-leap years so leap-day birthdays never crash or disappear.
     */
    fun resolveDateInYear(year: Int, month: Int, day: Int): LocalDate {
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = Month.of(safeMonth).length(java.time.Year.isLeap(year.toLong()))
        val safeDay = day.coerceIn(1, maxDay)
        return try {
            LocalDate.of(year, safeMonth, safeDay)
        } catch (_: DateTimeException) {
            LocalDate.of(year, safeMonth, 1)
        }
    }

    fun nextOccurrence(month: Int, day: Int, today: LocalDate = LocalDate.now()): LocalDate {
        val thisYear = resolveDateInYear(today.year, month, day)
        return if (!thisYear.isBefore(today)) {
            thisYear
        } else {
            resolveDateInYear(today.year + 1, month, day)
        }
    }

    fun daysUntil(month: Int, day: Int, today: LocalDate = LocalDate.now()): Long {
        val upcoming = nextOccurrence(month, day, today)
        return ChronoUnit.DAYS.between(today, upcoming)
    }

    fun countdownLabel(daysUntil: Long): String = when (daysUntil) {
        0L -> "Today"
        1L -> "Tomorrow"
        else -> "In $daysUntil days"
    }

    fun shortMonthDay(month: Int, day: Int): String {
        val ref = resolveDateInYear(2024, month, day) // leap year preserves Feb 29 label
        return ref.format(shortFormatter)
    }

    fun fullDateLabel(month: Int, day: Int, year: Int?): String {
        return if (year != null) {
            resolveDateInYear(year, month, day).format(fullFormatter)
        } else {
            resolveDateInYear(2024, month, day).format(monthDayFullFormatter)
        }
    }

    fun monthName(month: Int): String {
        return Month.of(month.coerceIn(1, 12)).getDisplayName(TextStyle.FULL, Locale.getDefault())
    }

    fun daysInMonth(month: Int, year: Int? = null): Int {
        val isLeap = if (year != null) java.time.Year.isLeap(year.toLong()) else true
        return Month.of(month.coerceIn(1, 12)).length(isLeap)
    }

    fun ordinal(n: Int): String {
        val mod100 = n % 100
        val suffix = if (mod100 in 11..13) {
            "th"
        } else {
            when (n % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return "$n$suffix"
    }

    /**
     * Computes the next future trigger timestamp in epoch millis for a given event date,
     * base reminder hour/minute, and offset. Automatically rolls over to next year if the
     * trigger for this year has already passed.
     */
    fun nextTriggerMillis(
        month: Int,
        day: Int,
        baseHour: Int,
        baseMinute: Int,
        daysBefore: Int = 0,
        hoursBefore: Int = 0,
        overrideHour: Int? = null,
        overrideMinute: Int? = null,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDateTime()
        val hour = (overrideHour ?: baseHour).coerceIn(0, 23)
        val minute = (overrideMinute ?: baseMinute).coerceIn(0, 59)

        for (yearOffset in 0..2) {
            val eventDate = resolveDateInYear(now.year + yearOffset, month, day)
            val triggerDateTime: LocalDateTime = eventDate
                .atTime(hour, minute)
                .minusDays(daysBefore.toLong().coerceAtLeast(0))
                .minusHours(hoursBefore.toLong().coerceAtLeast(0))

            if (triggerDateTime.isAfter(now)) {
                return triggerDateTime.atZone(zoneId).toInstant().toEpochMilli()
            }
        }
        return now.plusDays(1).atZone(zoneId).toInstant().toEpochMilli()
    }
}
