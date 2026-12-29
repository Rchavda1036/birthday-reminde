package com.birthdayheadsup.app

import com.birthdayheadsup.app.backup.BackupEventDto
import com.birthdayheadsup.app.backup.BackupReminderDto
import com.birthdayheadsup.app.backup.BackupSettingsDto
import com.birthdayheadsup.app.backup.CsvCodec
import com.birthdayheadsup.app.backup.EncryptedBackupCodec
import com.birthdayheadsup.app.backup.FullEncryptedBackupPayload
import com.birthdayheadsup.app.backup.VCardCodec
import com.birthdayheadsup.app.backup.XlsxCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class CodecsTest {

    private val sampleEvents = listOf(
        BackupEventDto(
            name = "Riya, Patel",
            eventType = "BIRTHDAY",
            day = 14,
            month = 3,
            year = 1995,
            hideAge = true,
            reminderHour = 8,
            reminderMinute = 30,
            relationship = "Elder Sister",
            isFavourite = true,
            notes = "Loves \"dark\" chocolate\nand flowers",
            customMessage = "Happy Birthday Riya!",
            reminders = listOf(BackupReminderDto("DAYS_BEFORE", 3))
        ),
        BackupEventDto(
            name = "Mom & Dad",
            eventType = "ANNIVERSARY",
            day = 22,
            month = 11,
            year = null,
            relationship = "Mentor"
        )
    )

    @Test
    fun `CSV round-trip preserves commas quotes and newlines`() {
        val csv = CsvCodec.export(sampleEvents)
        val (parsed, invalid) = CsvCodec.import(csv)
        assertEquals(0, invalid)
        assertEquals(2, parsed.size)
        assertEquals("Riya, Patel", parsed[0].name)
        assertEquals(true, parsed[0].hideAge)
        assertEquals(8, parsed[0].reminderHour)
        assertEquals(30, parsed[0].reminderMinute)
        assertEquals("Loves \"dark\" chocolate\nand flowers", parsed[0].notes)
        assertEquals("ANNIVERSARY", parsed[1].eventType)
        assertEquals(null, parsed[1].year)
    }

    @Test
    fun `XLSX round-trip exports and parses valid OpenXML workbook`() {
        val out = ByteArrayOutputStream()
        XlsxCodec.export(sampleEvents, out)
        val (parsed, invalid) = XlsxCodec.import(ByteArrayInputStream(out.toByteArray()))
        assertEquals(0, invalid)
        assertEquals(2, parsed.size)
        assertEquals("Riya, Patel", parsed[0].name)
        assertEquals("Elder Sister", parsed[0].relationship)
        assertEquals(1995, parsed[0].year)
        assertEquals("Mom & Dad", parsed[1].name)
        assertEquals("ANNIVERSARY", parsed[1].eventType)
    }

    @Test
    fun `vCard round-trip preserves birthdays and anniversaries`() {
        val vcf = VCardCodec.export(sampleEvents)
        val (parsed, invalid) = VCardCodec.import(vcf)
        assertEquals(0, invalid)
        assertEquals(2, parsed.size)
        assertEquals("Riya, Patel", parsed[0].name)
        assertEquals("BIRTHDAY", parsed[0].eventType)
        assertEquals(14, parsed[0].day)
        assertEquals(3, parsed[0].month)
        assertEquals("ANNIVERSARY", parsed[1].eventType)
        assertEquals(22, parsed[1].day)
        assertEquals(11, parsed[1].month)
    }

    @Test
    fun `Encrypted backup round-trip works and rejects wrong passphrase`() {
        val payload = FullEncryptedBackupPayload(
            settings = BackupSettingsDto(
                themeMode = "DARK",
                accentColor = "TEAL",
                defaultReminderHour = 8,
                defaultReminderMinute = 15
            ),
            customRelationships = listOf("Mentor", "Neighbour"),
            events = sampleEvents
        )
        val encrypted = EncryptedBackupCodec.encrypt(payload, "correct-horse-99")
        val decrypted = EncryptedBackupCodec.decrypt(encrypted, "correct-horse-99")
        assertEquals("DARK", decrypted.settings.themeMode)
        assertEquals("TEAL", decrypted.settings.accentColor)
        assertEquals(listOf("Mentor", "Neighbour"), decrypted.customRelationships)
        assertEquals(2, decrypted.events.size)

        assertThrows(IllegalArgumentException::class.java) {
            EncryptedBackupCodec.decrypt(encrypted, "wrong-passphrase")
        }
    }
}
