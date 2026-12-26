package com.birthdayheadsup.app.backup

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Lightweight pure-Kotlin OpenXML (.xlsx) reader and writer.
 * Produces real Excel workbooks compatible with Microsoft Excel, Google Sheets, and LibreOffice
 * without pulling in 20+ MB of Apache POI/AWT dependencies.
 */
object XlsxCodec {
    private const val SHEET_PATH = "xl/worksheets/sheet1.xml"
    private const val SHARED_STRINGS_PATH = "xl/sharedStrings.xml"

    fun export(events: List<BackupEventDto>, outputStream: OutputStream) {
        val rows = mutableListOf<List<String>>()
        rows.add(CsvCodec.HEADERS)
        events.forEach { e ->
            val timeStr = if (e.reminderHour != null && e.reminderMinute != null) {
                String.format("%02d:%02d", e.reminderHour, e.reminderMinute)
            } else {
                ""
            }
            rows.add(
                listOf(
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
            )
        }

        ZipOutputStream(outputStream).use { zip ->
            writeEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeEntry(zip, "_rels/.rels", rootRelsXml())
            writeEntry(zip, "xl/workbook.xml", workbookXml())
            writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeEntry(zip, "xl/styles.xml", stylesXml())
            writeEntry(zip, SHEET_PATH, buildSheetXml(rows))
        }
    }

    fun import(inputStream: InputStream): Pair<List<BackupEventDto>, Int> {
        var sharedStringsBytes: ByteArray? = null
        var sheetBytes: ByteArray? = null

        ZipInputStream(inputStream).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                val name = entry.name.replace('\\', '/')
                when {
                    name.equals(SHARED_STRINGS_PATH, ignoreCase = true) -> {
                        sharedStringsBytes = readAllBytes(zip)
                    }
                    sheetBytes == null && name.startsWith("xl/worksheets/sheet", ignoreCase = true) && name.endsWith(".xml", ignoreCase = true) -> {
                        sheetBytes = readAllBytes(zip)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val targetSheet = sheetBytes ?: return emptyList<BackupEventDto>() to 0
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        val rows = parseSheetRows(targetSheet, sharedStrings)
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
            val parsed = CsvCodec.parseRow(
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

    private fun writeEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun readAllBytes(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var read = input.read(buf)
        while (read != -1) {
            out.write(buf, 0, read)
            read = input.read(buf)
        }
        return out.toByteArray()
    }

    private fun buildSheetXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            sb.append("""<row r="$rowNum">""")
            row.forEachIndexed { cIdx, value ->
                val ref = "${columnLetters(cIdx)}$rowNum"
                val escaped = xmlEscape(value)
                val styleAttr = if (rIdx == 0) """ s="1"""" else ""
                sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t xml:space="preserve">$escaped</t></is></c>""")
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = newPullParser(bytes)
        var insideSi = false
        var insideT = false
        val buffer = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> {
                        insideSi = true
                        buffer.setLength(0)
                    }
                    "t" -> if (insideSi) insideT = true
                }
                XmlPullParser.TEXT -> if (insideSi && insideT) buffer.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> insideT = false
                    "si" -> {
                        insideSi = false
                        result.add(buffer.toString())
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseSheetRows(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = newPullParser(bytes)
        var currentCells = mutableMapOf<Int, String>()
        var currentColIdx = 0
        var currentCellType: String? = null
        var insideV = false
        var insideT = false
        val textBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentCells = mutableMapOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r")
                        currentColIdx = if (ref != null) cellRefToColumnIndex(ref) else currentCells.size
                        currentCellType = parser.getAttributeValue(null, "t")
                        textBuf.setLength(0)
                    }
                    "v" -> {
                        insideV = true
                        textBuf.setLength(0)
                    }
                    "t" -> {
                        insideT = true
                        textBuf.setLength(0)
                    }
                }
                XmlPullParser.TEXT -> if (insideV || insideT) textBuf.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> insideV = false
                    "t" -> insideT = false
                    "c" -> {
                        val raw = textBuf.toString()
                        val resolved = when (currentCellType) {
                            "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            "b" -> if (raw == "1") "true" else "false"
                            else -> normalizeNumeric(raw)
                        }
                        currentCells[currentColIdx] = resolved
                        currentCellType = null
                    }
                    "row" -> {
                        if (currentCells.isNotEmpty()) {
                            val maxCol = currentCells.keys.maxOrNull() ?: 0
                            val rowList = List(maxCol + 1) { idx -> currentCells[idx].orEmpty() }
                            rows.add(rowList)
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun normalizeNumeric(raw: String): String {
        // Excel stores integers as "12.0" in some exports
        return if (raw.endsWith(".0") && raw.toDoubleOrNull() != null) {
            raw.dropLast(2)
        } else {
            raw
        }
    }

    private fun newPullParser(bytes: ByteArray): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        return factory.newPullParser().apply {
            setInput(ByteArrayInputStream(bytes), StandardCharsets.UTF_8.name())
        }
    }

    private fun columnLetters(index: Int): String {
        var i = index
        val sb = StringBuilder()
        do {
            sb.append(('A' + (i % 26)))
            i = (i / 26) - 1
        } while (i >= 0)
        return sb.reverse().toString()
    }

    private fun cellRefToColumnIndex(ref: String): Int {
        var result = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                result = result * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                result = result * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    private fun xmlEscape(value: String): String {
        val sb = StringBuilder(value.length)
        value.forEach { ch ->
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                '\n', '\r', '\t' -> sb.append(ch)
                else -> if (ch.code >= 0x20) sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun contentTypesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Birthdays" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFE11D48"/></patternFill></fill>
  </fills>
  <borders count="1"><border/></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
}
