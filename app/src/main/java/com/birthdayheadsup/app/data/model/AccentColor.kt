package com.birthdayheadsup.app.data.model

enum class AccentColor(val label: String) {
    OCEAN("Ocean"),
    INDIGO("Indigo"),
    VIOLET("Violet"),
    TEAL("Teal"),
    EMERALD("Emerald"),
    AMBER("Amber"),
    CORAL("Coral"),
    ROSE("Rose");

    companion object {
        val DEFAULT = OCEAN

        fun fromStorage(raw: String?): AccentColor {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEFAULT
        }
    }
}
