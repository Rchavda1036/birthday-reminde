package com.birthdayheadsup.app.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupReminderDto(
    val offsetType: String,
    val offsetAmount: Int = 0,
    val customHour: Int? = null,
    val customMinute: Int? = null,
    val enabled: Boolean = true
)

@Serializable
data class BackupEventDto(
    val name: String,
    val eventType: String = "BIRTHDAY",
    val day: Int,
    val month: Int,
    val year: Int? = null,
    val hideAge: Boolean = false,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val relationship: String = "Friend",
    val isFavourite: Boolean = false,
    val notes: String = "",
    val customMessage: String = "",
    val default7DayReminderEnabled: Boolean = true,
    val onDayReminderEnabled: Boolean = true,
    val reminders: List<BackupReminderDto> = emptyList(),
    val photoBase64: String? = null
)

@Serializable
data class BackupSettingsDto(
    val themeMode: String = "SYSTEM",
    val accentColor: String = "OCEAN",
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0
)

@Serializable
data class FullEncryptedBackupPayload(
    val schemaVersion: Int = 1,
    val app: String = "Birthday Heads-Up",
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val settings: BackupSettingsDto = BackupSettingsDto(),
    val customRelationships: List<String> = emptyList(),
    val events: List<BackupEventDto> = emptyList()
)

data class ImportSummary(
    val imported: Int,
    val skippedDuplicates: Int,
    val invalidRows: Int = 0
) {
    fun toUserMessage(formatLabel: String): String {
        val parts = buildList {
            add("Imported $imported from $formatLabel")
            if (skippedDuplicates > 0) add("skipped $skippedDuplicates duplicate(s)")
            if (invalidRows > 0) add("ignored $invalidRows invalid row(s)")
        }
        return parts.joinToString(" • ") + "."
    }
}
