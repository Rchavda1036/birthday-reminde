package com.birthdayheadsup.app.data.model

import com.birthdayheadsup.app.data.local.EventEntity
import com.birthdayheadsup.app.data.local.ReminderEntity
import com.birthdayheadsup.app.domain.DateCalculator
import java.time.LocalDate

data class EventWithReminders(
    val event: EventEntity,
    val reminders: List<ReminderEntity> = emptyList()
) {
    val eventType: EventType
        get() = EventType.fromStorage(event.eventType)

    fun nextOccurrence(today: LocalDate = LocalDate.now()): LocalDate =
        DateCalculator.nextOccurrence(event.month, event.day, today)

    fun daysUntil(today: LocalDate = LocalDate.now()): Long =
        DateCalculator.daysUntil(event.month, event.day, today)

    fun countdownText(today: LocalDate = LocalDate.now()): String =
        DateCalculator.countdownLabel(daysUntil(today))

    /**
     * Returns turning age (for Birthday) or years celebrating (for Anniversary)
     * ONLY when year is provided AND hideAge is false.
     */
    fun displayYears(today: LocalDate = LocalDate.now()): Int? {
        if (event.hideAge || event.year == null) return null
        val upcoming = nextOccurrence(today)
        val years = upcoming.year - event.year
        return if (years > 0) years else null
    }

    fun displayYearsLabel(today: LocalDate = LocalDate.now()): String? {
        val years = displayYears(today) ?: return null
        return when (eventType) {
            EventType.BIRTHDAY -> "Turning $years"
            EventType.ANNIVERSARY -> "${DateCalculator.ordinal(years)} anniversary"
        }
    }

    fun shortDateLabel(): String = DateCalculator.shortMonthDay(event.month, event.day)

    fun effectiveReminderHour(): Int = event.reminderHour ?: 9
    fun effectiveReminderMinute(): Int = event.reminderMinute ?: 0
}

data class FilterState(
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.UPCOMING,
    val favouritesOnly: Boolean = false,
    val eventTypeFilter: EventType? = null,
    val relationshipFilter: String? = null
)
