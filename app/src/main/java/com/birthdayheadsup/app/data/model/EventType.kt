package com.birthdayheadsup.app.data.model

enum class EventType(val label: String, val pluralLabel: String) {
    BIRTHDAY("Birthday", "Birthdays"),
    ANNIVERSARY("Anniversary", "Anniversaries");

    companion object {
        fun fromStorage(raw: String?): EventType {
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: BIRTHDAY
        }
    }
}
