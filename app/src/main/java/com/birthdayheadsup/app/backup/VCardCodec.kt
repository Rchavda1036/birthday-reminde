package com.birthdayheadsup.app.backup

import com.birthdayheadsup.app.data.model.EventType

/**
 * Manual file-only vCard (.vcf) exporter and importer.
 * STRICTLY NO phone contacts access or READ_CONTACTS permission.
 */
object VCardCodec {
    fun export(events: List<BackupEventDto>): String {
        val sb = StringBuilder()
        events.forEach { e ->
            sb.append("BEGIN:VCARD\r\n")
            sb.append("VERSION:4.0\r\n")
            sb.append("FN:").append(escapeVCardValue(e.name)).append("\r\n")
            val dateVal = if (e.year != null) {
                String.format("%04d-%02d-%02d", e.year, e.month, e.day)
            } else {
                String.format("--%02d-%02d", e.month, e.day)
            }
            if (EventType.fromStorage(e.eventType) == EventType.ANNIVERSARY) {
                sb.append("ANNIVERSARY:").append(dateVal).append("\r\n")
            } else {
                sb.append("BDAY:").append(dateVal).append("\r\n")
            }
            if (e.relationship.isNotBlank()) {
                sb.append("X-BHU-RELATIONSHIP:").append(escapeVCardValue(e.relationship)).append("\r\n")
            }
            if (e.notes.isNotBlank()) {
                sb.append("NOTE:").append(escapeVCardValue(e.notes)).append("\r\n")
            }
            if (e.customMessage.isNotBlank()) {
                sb.append("X-BHU-CUSTOM-MESSAGE:").append(escapeVCardValue(e.customMessage)).append("\r\n")
            }
            sb.append("X-BHU-HIDE-AGE:").append(e.hideAge).append("\r\n")
            sb.append("X-BHU-FAVOURITE:").append(e.isFavourite).append("\r\n")
            if (e.reminderHour != null && e.reminderMinute != null) {
                sb.append("X-BHU-REMINDER-TIME:")
                    .append(String.format("%02d:%02d", e.reminderHour, e.reminderMinute))
                    .append("\r\n")
            }
            sb.append("END:VCARD\r\n")
        }
        return sb.toString()
    }

    fun import(vcfText: String): Pair<List<BackupEventDto>, Int> {
        val unfolded = unfoldLines(vcfText)
        val events = mutableListOf<BackupEventDto>()
        var invalid = 0

        var inCard = false
        var name = ""
        var bday: Triple<Int, Int, Int?>? = null
        var anniversary: Triple<Int, Int, Int?>? = null
        var relationship = "Friend"
        var notes = ""
        var customMessage = ""
        var hideAge = false
        var isFav = false
        var reminderTime: Pair<Int, Int>? = null

        fun resetCard() {
            name = ""
            bday = null
            anniversary = null
            relationship = "Friend"
            notes = ""
            customMessage = ""
            hideAge = false
            isFav = false
            reminderTime = null
        }

        for (rawLine in unfolded) {
            val line = rawLine.trim()
            if (line.equals("BEGIN:VCARD", ignoreCase = true)) {
                inCard = true
                resetCard()
                continue
            }
            if (line.equals("END:VCARD", ignoreCase = true)) {
                if (inCard) {
                    if (name.isBlank() || (bday == null && anniversary == null)) {
                        invalid++
                    } else {
                        bday?.let { (d, m, y) ->
                            events.add(
                                BackupEventDto(
                                    name = name,
                                    eventType = EventType.BIRTHDAY.name,
                                    day = d,
                                    month = m,
                                    year = y,
                                    hideAge = hideAge,
                                    reminderHour = reminderTime?.first,
                                    reminderMinute = reminderTime?.second,
                                    relationship = relationship.ifBlank { "Friend" },
                                    isFavourite = isFav,
                                    notes = notes,
                                    customMessage = customMessage
                                )
                            )
                        }
                        anniversary?.let { (d, m, y) ->
                            events.add(
                                BackupEventDto(
                                    name = name,
                                    eventType = EventType.ANNIVERSARY.name,
                                    day = d,
                                    month = m,
                                    year = y,
                                    hideAge = hideAge,
                                    reminderHour = reminderTime?.first,
                                    reminderMinute = reminderTime?.second,
                                    relationship = relationship.ifBlank { "Friend" },
                                    isFavourite = isFav,
                                    notes = notes,
                                    customMessage = customMessage
                                )
                            )
                        }
                    }
                }
                inCard = false
                continue
            }
            if (!inCard) continue

            val colonIdx = line.indexOf(':')
            if (colonIdx <= 0) continue
            val keyPart = line.substring(0, colonIdx).uppercase().substringBefore(';')
            val valuePart = unescapeVCardValue(line.substring(colonIdx + 1).trim())

            when (keyPart) {
                "FN" -> name = valuePart
                "N" -> if (name.isBlank()) {
                    val parts = valuePart.split(';').map { it.trim() }
                    val family = parts.getOrNull(0).orEmpty()
                    val given = parts.getOrNull(1).orEmpty()
                    name = listOf(given, family).filter { it.isNotBlank() }.joinToString(" ")
                }
                "BDAY" -> bday = parseVCardDate(valuePart)
                "ANNIVERSARY", "X-ANNIVERSARY", "X-ABDATE" -> {
                    if (anniversary == null) anniversary = parseVCardDate(valuePart)
                }
                "NOTE" -> notes = valuePart
                "X-BHU-RELATIONSHIP" -> relationship = valuePart
                "X-BHU-CUSTOM-MESSAGE" -> customMessage = valuePart
                "X-BHU-HIDE-AGE" -> hideAge = CsvCodec.parseBool(valuePart, false)
                "X-BHU-FAVOURITE" -> isFav = CsvCodec.parseBool(valuePart, false)
                "X-BHU-REMINDER-TIME" -> reminderTime = CsvCodec.parseTime(valuePart)
            }
        }
        return events to invalid
    }

    private fun parseVCardDate(raw: String): Triple<Int, Int, Int?>? {
        val cleaned = raw.trim().substringBefore('T')
        // 19950520
        Regex("^(\\d{4})(\\d{2})(\\d{2})$").matchEntire(cleaned)?.let { m ->
            val y = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val d = m.groupValues[3].toInt()
            if (mo in 1..12 && d in 1..31) return Triple(d, mo, y)
        }
        // --0520 or --05-20
        Regex("^--(\\d{2})-?(\\d{2})$").matchEntire(cleaned)?.let { m ->
            val mo = m.groupValues[1].toInt()
            val d = m.groupValues[2].toInt()
            if (mo in 1..12 && d in 1..31) return Triple(d, mo, null)
        }
        return CsvCodec.parseFlexibleDate(cleaned)?.takeIf { it.first in 1..31 && it.second in 1..12 }
    }

    private fun unfoldLines(text: String): List<String> {
        val rawLines = text.removePrefix("\uFEFF").split(Regex("\r?\n"))
        val unfolded = mutableListOf<String>()
        rawLines.forEach { line ->
            if ((line.startsWith(" ") || line.startsWith("\t")) && unfolded.isNotEmpty()) {
                unfolded[unfolded.lastIndex] = unfolded.last() + line.substring(1)
            } else {
                unfolded.add(line)
            }
        }
        return unfolded
    }

    private fun escapeVCardValue(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("\r", "")
            .replace(";", "\\;")
            .replace(",", "\\,")
    }

    private fun unescapeVCardValue(value: String): String {
        return value
            .replace("\\n", "\n")
            .replace("\\N", "\n")
            .replace("\\;", ";")
            .replace("\\,", ",")
            .replace("\\\\", "\\")
    }
}
