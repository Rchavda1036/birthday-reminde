package com.birthdayheadsup.app.backup

import android.content.Context
import android.net.Uri
import com.birthdayheadsup.app.data.local.EventEntity
import com.birthdayheadsup.app.data.local.PhotoStorage
import com.birthdayheadsup.app.data.local.ReminderEntity
import com.birthdayheadsup.app.data.local.SettingsRepository
import com.birthdayheadsup.app.data.model.AccentColor
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.data.model.ThemeMode
import com.birthdayheadsup.app.data.repository.EventRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

class ImportExportManager(
    private val context: Context,
    private val repository: EventRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend fun exportCsv(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val dtos = repository.getAllEventsOnce().map { it.toBackupDto(includePhoto = false) }
            val text = CsvCodec.export(dtos)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Unable to open destination file.")
            dtos.size
        }
    }

    suspend fun importCsv(uri: Uri): Result<ImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(StandardCharsets.UTF_8).readText()
            } ?: error("Unable to read selected CSV file.")
            val (records, invalid) = CsvCodec.import(text)
            importRecordsWithDedup(records, invalid)
        }
    }

    suspend fun exportXlsx(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val dtos = repository.getAllEventsOnce().map { it.toBackupDto(includePhoto = false) }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                XlsxCodec.export(dtos, out)
            } ?: error("Unable to open destination file.")
            dtos.size
        }
    }

    suspend fun importXlsx(uri: Uri): Result<ImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val (records, invalid) = context.contentResolver.openInputStream(uri)?.use { input ->
                XlsxCodec.import(input)
            } ?: error("Unable to read selected Excel file.")
            importRecordsWithDedup(records, invalid)
        }
    }

    suspend fun exportVCard(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val dtos = repository.getAllEventsOnce().map { it.toBackupDto(includePhoto = false) }
            val text = VCardCodec.export(dtos)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(StandardCharsets.UTF_8))
            } ?: error("Unable to open destination file.")
            dtos.size
        }
    }

    suspend fun importVCard(uri: Uri): Result<ImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(StandardCharsets.UTF_8).readText()
            } ?: error("Unable to read selected vCard file.")
            val (records, invalid) = VCardCodec.import(text)
            importRecordsWithDedup(records, invalid)
        }
    }

    suspend fun exportEncryptedBackup(
        uri: Uri,
        passphrase: String,
        includePhotos: Boolean = true
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val events = repository.getAllEventsOnce()
            val dtos = events.map { it.toBackupDto(includePhoto = includePhotos) }
            val customRels = repository.getCustomRelationshipsOnce().map { it.label }
            val settings = settingsRepository.getSettingsOnce()
            val payload = FullEncryptedBackupPayload(
                settings = BackupSettingsDto(
                    themeMode = settings.themeMode.name,
                    accentColor = settings.accentColor.name,
                    defaultReminderHour = settings.defaultReminderHour,
                    defaultReminderMinute = settings.defaultReminderMinute
                ),
                customRelationships = customRels,
                events = dtos
            )
            val encrypted = EncryptedBackupCodec.encrypt(payload, passphrase)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(encrypted)
            } ?: error("Unable to write encrypted backup file.")
            dtos.size
        }
    }

    suspend fun importEncryptedBackup(
        uri: Uri,
        passphrase: String,
        replaceExisting: Boolean
    ): Result<ImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes()
            } ?: error("Unable to read selected backup file.")
            val payload = EncryptedBackupCodec.decrypt(bytes, passphrase)

            settingsRepository.applyBackupSettings(
                themeMode = ThemeMode.fromStorage(payload.settings.themeMode),
                accentColor = AccentColor.fromStorage(payload.settings.accentColor),
                defaultHour = payload.settings.defaultReminderHour,
                defaultMinute = payload.settings.defaultReminderMinute
            )

            if (replaceExisting) {
                val pairs = payload.events.map { dto ->
                    val photoPath = dto.photoBase64?.let { PhotoStorage.savePhotoFromBase64(context, it) }
                    dto.toEntity(photoPath) to dto.reminders.map { it.toEntity(0L) }
                }
                repository.replaceAllData(pairs, payload.customRelationships)
                ImportSummary(imported = pairs.size, skippedDuplicates = 0)
            } else {
                payload.customRelationships.forEach { repository.saveCustomRelationshipIfNeeded(it) }
                importRecordsWithDedup(payload.events, 0)
            }
        }
    }

    private suspend fun importRecordsWithDedup(
        records: List<BackupEventDto>,
        invalidRows: Int
    ): ImportSummary {
        val existingKeys = repository.getAllEventsOnce()
            .map { dedupKey(it.event.name, it.event.eventType, it.event.month, it.event.day) }
            .toMutableSet()

        var imported = 0
        var skipped = 0
        records.forEach { dto ->
            val key = dedupKey(dto.name, dto.eventType, dto.month, dto.day)
            if (!existingKeys.add(key)) {
                skipped++
                return@forEach
            }
            val photoPath = dto.photoBase64?.let { PhotoStorage.savePhotoFromBase64(context, it) }
            val reminders = dto.reminders.map { it.toEntity(0L) }
            repository.upsertEvent(dto.toEntity(photoPath), reminders)
            imported++
        }
        repository.rescheduleAllAlarmsAndRefreshWidget()
        return ImportSummary(imported = imported, skippedDuplicates = skipped, invalidRows = invalidRows)
    }

    private fun dedupKey(name: String, eventType: String, month: Int, day: Int): String {
        return "${name.trim().lowercase()}|${eventType.trim().uppercase()}|$month|$day"
    }

    private suspend fun EventWithReminders.toBackupDto(includePhoto: Boolean): BackupEventDto {
        val photoB64 = if (includePhoto) PhotoStorage.readPhotoAsBase64(event.photoPath) else null
        return BackupEventDto(
            name = event.name,
            eventType = event.eventType,
            day = event.day,
            month = event.month,
            year = event.year,
            hideAge = event.hideAge,
            reminderHour = event.reminderHour,
            reminderMinute = event.reminderMinute,
            relationship = event.relationship,
            isFavourite = event.isFavourite,
            notes = event.notes,
            customMessage = event.customMessage,
            default7DayReminderEnabled = event.default7DayReminderEnabled,
            onDayReminderEnabled = event.onDayReminderEnabled,
            reminders = reminders.map {
                BackupReminderDto(
                    offsetType = it.offsetType,
                    offsetAmount = it.offsetAmount,
                    customHour = it.customHour,
                    customMinute = it.customMinute,
                    enabled = it.enabled
                )
            },
            photoBase64 = photoB64
        )
    }

    private fun BackupEventDto.toEntity(photoPath: String?): EventEntity = EventEntity(
        name = name.trim(),
        eventType = eventType,
        day = day,
        month = month,
        year = year,
        hideAge = hideAge,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute,
        photoPath = photoPath,
        relationship = relationship.trim().ifBlank { "Friend" },
        isFavourite = isFavourite,
        notes = notes,
        customMessage = customMessage,
        default7DayReminderEnabled = default7DayReminderEnabled,
        onDayReminderEnabled = onDayReminderEnabled
    )

    private fun BackupReminderDto.toEntity(eventId: Long): ReminderEntity = ReminderEntity(
        eventId = eventId,
        offsetType = offsetType,
        offsetAmount = offsetAmount,
        customHour = customHour,
        customMinute = customMinute,
        enabled = enabled
    )
}
