package com.birthdayheadsup.app.data.model

enum class ReminderOffsetType(val label: String) {
    DAYS_BEFORE("Days before"),
    HOURS_BEFORE("Hours before"),
    ON_DAY("On the day")
}

object ReminderPresets {
    data class Preset(
        val label: String,
        val type: ReminderOffsetType,
        val amount: Int,
        val hour: Int? = null,
        val minute: Int? = null
    )

    val all: List<Preset> = listOf(
        Preset("7 days before", ReminderOffsetType.DAYS_BEFORE, 7),
        Preset("3 days before", ReminderOffsetType.DAYS_BEFORE, 3),
        Preset("1 day before", ReminderOffsetType.DAYS_BEFORE, 1),
        Preset("2 hours before", ReminderOffsetType.HOURS_BEFORE, 2),
        Preset("Exact time on the day", ReminderOffsetType.ON_DAY, 0)
    )

    fun formatLabel(
        type: ReminderOffsetType,
        amount: Int,
        customHour: Int?,
        customMinute: Int?
    ): String {
        val timeSuffix = if (customHour != null && customMinute != null) {
            " at ${formatTime(customHour, customMinute)}"
        } else {
            ""
        }
        return when (type) {
            ReminderOffsetType.ON_DAY -> "On the day$timeSuffix"
            ReminderOffsetType.DAYS_BEFORE -> {
                if (amount <= 0) "On the day$timeSuffix"
                else if (amount == 1) "1 day before$timeSuffix"
                else "$amount days before$timeSuffix"
            }
            ReminderOffsetType.HOURS_BEFORE -> {
                if (amount <= 0) "Exact time on the day$timeSuffix"
                else if (amount == 1) "1 hour before"
                else "$amount hours before"
            }
        }
    }

    fun formatTime(hour: Int, minute: Int): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val period = if (hour < 12) "AM" else "PM"
        return String.format("%d:%02d %s", h12, minute, period)
    }
}
