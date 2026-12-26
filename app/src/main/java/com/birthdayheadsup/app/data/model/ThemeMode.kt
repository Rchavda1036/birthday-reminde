package com.birthdayheadsup.app.data.model

enum class ThemeMode(val label: String, val subtitle: String) {
    LIGHT("Light Mode", "Clean crisp white theme"),
    DARK("Dark Mode", "Easy on the eyes in low light"),
    SYSTEM("Follow System Theme", "Matches your device appearance");

    companion object {
        fun fromStorage(raw: String?): ThemeMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
        }
    }
}
