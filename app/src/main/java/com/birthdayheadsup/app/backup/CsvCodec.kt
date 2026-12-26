package com.birthdayheadsup.app.backup

import com.birthdayheadsup.app.data.model.EventType

/**
 * RFC 4180 compliant CSV exporter/importer with zero third-party dependencies.
 */
object CsvCodec {
    val HEADERS: List<String> = listOf(
        "Name",
        "EventType",
        "Day",
        "Month",
        "Year",
        "HideAge",
        "ReminderTime",
        "Relationship",
        "Favourite",
        "Notes",
        "CustomMessage",
        "Default7DayReminder",
        "OnDayReminder"
    )

    fun export(events: List<BackupEventDto>): String {
        val sb = StringBuilder()
        sb.append(HEADERS.joinToString(",") { escape(it) }).append("\r\n")
        events.forEach { e ->
            val timeStr = if (e.reminderHour != null && e.reminderMinute != null) {
                String.format("%02d:%02d", e.reminderHour, e.reminderMinute)
            } else {
                ""
            }
            val row = listOf(
                e.name,
                e.eventType,
                e.day.toString(),
                e.month.toString(),
                e.year?.toString().orEmpty(),
                e.hideAge.toString(),
                timeStr,
                e.relationship,
                e.isFavourite.toString(),
                e.notes,
                e.customMessage,
                e.default7DayReminderEnabled.toString(),
                e.onDayReminderEnabled.toString()
            )
            sb.append(row.joinToString(",") { escape(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun import(csvText: String): Pair<List<BackupEventDto>, Int> {
        val rows = parseRows(csvText)
        if (rows.isEmpty()) return emptyList<BackupEventDto>() to 0

        val headerRow = rows.first().map { it.trim().lowercase().replace(" ", "").replace("_", "") }
        fun col(name: String): Int = headerRow.indexOf(name.lowercase().replace(" ", "").replace("_", ""))

        val nameIdx = col("name").takeIf { it >= 0 } ?: 0
        val typeIdx = col("eventtype").takeIf { it >= 0 } ?: col("type")
        val dayIdx = col("day")
        val monthIdx = col("month")
        val yearIdx = col("year")
        val dateIdx = col("date")
        val hideAgeIdx = col("hideage")
        val timeIdx = col("remindertime")
        val relIdx = col("relationship")
        val favIdx = col("favourite").takeIf { it >= 0 } ?: col("favorite")
        val notesIdx = col("notes")
        val msgIdx = col("custommessage").takeIf { it >= 0 } ?: col("message")
        val d7Idx = col("default7dayreminder")
        val onDayIdx = col("ondayreminder")

        val hasHeader = dayIdx >= 0 || monthIdx >= 0 || dateIdx >= 0 || headerRow.contains("name")
        val dataRows = if (hasHeader) rows.drop(1) else rows

        val events = mutableListOf<BackupEventDto>()
        var invalid = 0

        dataRows.forEach { row ->
            if (row.all { it.isBlank() }) return@forEach
            val parsed = parseRow(
                row = row,
                nameIdx = nameIdx,
                typeIdx = typeIdx,
                dayIdx = dayIdx,
                monthIdx = monthIdx,
                yearIdx = yearIdx,
                dateIdx = dateIdx,
                hideAgeIdx = hideAgeIdx,
                timeIdx = timeIdx,
                relIdx = relIdx,
                favIdx = favIdx,
                notesIdx = notesIdx,
                msgIdx = msgIdx,
                d7Idx = d7Idx,
                onDayIdx = onDayIdx
            )
            if (parsed != null) events.add(parsed) else invalid++
        }
        return events to invalid
    }

    internal fun parseRow(
        row: List<String>,
        nameIdx: Int,
        typeIdx: Int,
        dayIdx: Int,
        monthIdx: Int,
        yearIdx: Int,
        dateIdx: Int,
        hideAgeIdx: Int,
        timeIdx: Int,
        relIdx: Int,
        favIdx: Int,
        notesIdx: Int,
        msgIdx: Int,
        d7Idx: Int,
        onDayIdx: Int
    ): BackupEventDto? {
        fun get(idx: Int): String = if (idx in row.indices) row[idx].trim() else ""

        val name = get(nameIdx)
        if (name.isBlank()) return null

        var day = get(dayIdx).toIntOrNull()
        var month = get(monthIdx).toIntOrNull()
        var year = get(yearIdx).toIntOrNull()?.takeIf { it in 1900..2100 }

        if ((day == null || month == null) && dateIdx >= 0) {
            val parsedDate = parseFlexibleDate(get(dateIdx))
            if (parsedDate != null) {
                day = parsedDate.first
                month = parsedDate.second
                if (year == null) year = parsedDate.third
            }
        }
        if (day == null || month == null || day !in 1..31 || month !in 1..12) return null

        val timeParts = parseTime(get(timeIdx))
        val eventType = EventType.fromStorage(get(typeIdx)).name

        return BackupEventDto(
            name = name,
            eventType = eventType,
            day = day,
            month = month,
            year = year,
            hideAge = parseBool(get(hideAgeIdx), false),
            reminderHour = timeParts?.first,
            reminderMinute = timeParts?.second,
            relationship = get(relIdx).ifBlank { "Friend" },
            isFavourite = parseBool(get(favIdx), false),
            notes = get(notesIdx),
            customMessage = get(msgIdx),
            default7DayReminderEnabled = parseBool(get(d7Idx), true),
            onDayReminderEnabled = parseBool(get(onDayIdx), true)
        )
    }

    internal fun parseFlexibleDate(raw: String): Triple<Int, Int, Int?>? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        // yyyy-MM-dd or yyyy/MM/dd
        Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$").matchEntire(cleaned)?.let { m ->
            return Triple(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
        }
        // --MM-DD (vCard style)
        Regex("^--(\\d{2})-?(\\d{2})$").matchEntire(cleaned)?.let { m ->
            return Triple(m.groupValues[2].toInt(), m.groupValues[1].toInt(), null)
        }
        // dd-MM-yyyy or dd/MM/yyyy
        Regex("^(\\d{1,2})[-/](\\d{1,2})[-/](\\d{4})$").matchEntire(cleaned)?.let { m ->
            return Triple(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        }
        // dd-MM or dd/MM
        Regex("^(\\d{1,2})[-/](\\d{1,2})$").matchEntire(cleaned)?.let { m ->
            return Triple(m.groupValues[1].toInt(), m.groupValues[2].toInt(), null)
        }
        return null
    }

    internal fun parseTime(raw: String): Pair<Int, Int>? {
        val match = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(raw.trim()) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    internal fun parseBool(raw: String, default: Boolean): Boolean {
        return when (raw.trim().lowercase()) {
            "true", "1", "yes", "y" -> true
            "false", "0", "no", "n" -> false
            else -> default
        }
    }

    private fun escape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseRows(text: String): List<List<String>> {
        val cleaned = text.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < cleaned.length && cleaned[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                        if (i + 1 < cleaned.length && cleaned[i + 1] == '\n') i++
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
