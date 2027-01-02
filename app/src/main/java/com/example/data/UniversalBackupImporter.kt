package com.example.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.StringReader
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Unified backup importer supporting all formats:
 * - SQLite databases (.db, .sqlite, SQLite format 3)
 * - JSON (.json)
 * - Excel OOXML (.xlsx)
 * - PDF (.pdf backup exported with embedded payload)
 * - ZIP archives (.zip containing JSON / Excel / PDF / CSV / XML / SQLite)
 * - SpreadsheetML / Custom XML (.xml)
 * - CSV / TSV (.csv, .tsv, .txt — single or multi-sheet, UTF-8 / UTF-16 / Windows-1256)
 */
object UniversalBackupImporter {

    fun parseToBackupJson(bytes: ByteArray, fileNameHint: String = ""): Result<String> {
        return parseInternal(bytes, fileNameHint, depth = 0)
    }

    private fun parseInternal(bytes: ByteArray, fileNameHint: String, depth: Int): Result<String> {
        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("الملف المحدد فارغ."))
        }

        // 0. SQLite database (SQLite format 3 header)
        if (bytes.size >= 16 && runCatching { String(bytes, 0, 15, Charsets.US_ASCII) == "SQLite format 3" }.getOrDefault(false)) {
            return parseSqliteDatabaseToJson(bytes)
        }

        // 1. PDF (%PDF)
        if (PdfExportManager.isPdfHeader(bytes)) {
            return PdfExportManager.parseBackupPdfToJson(bytes)
        }

        // 2. ZIP container (.xlsx OR .zip archive)
        if (ExcelExportManager.isZipHeader(bytes)) {
            val entries = runCatching { ExcelExportManager.readZipEntries(bytes) }
                .getOrElse { return Result.failure(it) }

            val looksLikeXlsx = entries.keys.any {
                it.equals("xl/workbook.xml", ignoreCase = true) ||
                    it.equals("[Content_Types].xml", ignoreCase = true) ||
                    it.startsWith("xl/worksheets/", ignoreCase = true)
            }
            if (looksLikeXlsx) {
                return ExcelExportManager.parseBackupExcelToJson(bytes)
            }

            if (depth >= 1) {
                return Result.failure(IllegalArgumentException("الملف المضغوط لا يحتوي على ملف استعادة مباشر."))
            }

            // Generic .zip archive: prefer .json -> .xlsx -> .pdf -> .xml -> .csv/.tsv
            val sortedEntries = entries.entries.sortedBy { (name, _) ->
                when (name.substringAfterLast('.', "").lowercase()) {
                    "json" -> 0
                    "xlsx" -> 1
                    "pdf" -> 2
                    "xml" -> 3
                    "csv", "tsv", "txt" -> 4
                    else -> 5
                }
            }
            // Also aggregate multiple CSV files inside one ZIP if no full JSON/XLSX/PDF exists
            val csvSheets = linkedMapOf<String, List<List<String>>>()
            var lastFailure: Throwable? = null
            for ((entryName, entryBytes) in sortedEntries) {
                if (entryBytes.isEmpty()) continue
                val ext = entryName.substringAfterLast('.', "").lowercase()
                if (ext in setOf("json", "xlsx", "pdf", "xml")) {
                    val res = parseInternal(entryBytes, entryName, depth + 1)
                    if (res.isSuccess) return res
                    lastFailure = res.exceptionOrNull()
                } else if (ext in setOf("csv", "tsv", "txt")) {
                    val text = decodeTextBytes(entryBytes)
                    val rows = parseDelimitedTable(text)
                    val detected = detectSheetName(rows, entryName)
                    if (detected != null && rows.size >= 2) {
                        csvSheets[detected] = rows
                    }
                }
            }
            if (csvSheets.isNotEmpty()) {
                return runCatching {
                    ExcelExportManager.buildBackupJsonFromSheets(csvSheets, "استعادة من ملف ZIP / CSV")
                }
            }
            return Result.failure(
                lastFailure ?: IllegalArgumentException("الأرشيف المضغوط (ZIP) لا يحتوي على ملف نسخة احتياطية مدعوم.")
            )
        }

        // 3. Legacy binary .xls (OLE2 compound document)
        if (bytes.size >= 4 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()
        ) {
            return Result.failure(
                IllegalArgumentException("صيغة .xls الثنائية القديمة غير مدعومة. احفظ الملف بصيغة .xlsx أو .csv أو استخدم ملف JSON / PDF.")
            )
        }

        // 4. Text-based formats: JSON, XML (SpreadsheetML / cashierBackup), CSV / TSV
        val decoded = decodeTextBytes(bytes).trim()
        if (decoded.isBlank()) {
            return Result.failure(IllegalArgumentException("الملف النصي فارغ."))
        }

        // 4a. JSON object
        if (decoded.startsWith("{")) {
            return runCatching {
                JSONObject(decoded) // validate JSON syntax
                decoded
            }.recoverCatching { err ->
                throw IllegalArgumentException("ملف JSON تالف أو غير مكتمل: ${err.message}")
            }
        }

        // 4b. XML (SpreadsheetML 2003 or <cashierBackup>)
        if (decoded.startsWith("<")) {
            val xmlRes = parseXmlBackup(decoded)
            if (xmlRes.isSuccess) return xmlRes
            if (fileNameHint.endsWith(".xml", ignoreCase = true)) {
                return xmlRes
            }
        }

        // 4c. CSV / TSV / Structured text tables
        return parseCsvOrTsvBackup(decoded, fileNameHint)
    }

    private fun decodeTextBytes(bytes: ByteArray): String {
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val utf8 = String(bytes, Charsets.UTF_8)
        return if (utf8.contains('\uFFFD')) {
            runCatching { String(bytes, Charset.forName("windows-1256")) }.getOrDefault(utf8)
        } else {
            utf8
        }.trimStart('\uFEFF')
    }

    private fun parseXmlBackup(xmlText: String): Result<String> = runCatching {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlText))

        var inCashierBackup = false
        val embeddedJson = StringBuilder()

        val sheets = linkedMapOf<String, MutableList<List<String>>>()
        var currentSheetName = ""
        var currentRows: MutableList<List<String>>? = null
        var currentRow: MutableList<String>? = null
        var currentCellIdx = -1
        var inData = false
        val cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name.substringAfter(':')) {
                    "cashierBackup" -> inCashierBackup = true
                    "Worksheet" -> {
                        val name = parser.getAttributeValue(null, "ss:Name")
                            ?: parser.getAttributeValue(null, "Name")
                            ?: "Sheet${sheets.size + 1}"
                        currentSheetName = name.trim()
                        currentRows = sheets.getOrPut(currentSheetName) { mutableListOf() }
                    }
                    "Row" -> if (currentRows != null) {
                        currentRow = mutableListOf()
                        currentCellIdx = 0
                    }
                    "Cell" -> if (currentRow != null) {
                        val explicitIdx = (parser.getAttributeValue(null, "ss:Index")
                            ?: parser.getAttributeValue(null, "Index"))?.toIntOrNull()
                        if (explicitIdx != null && explicitIdx >= 1) {
                            currentCellIdx = explicitIdx - 1
                        }
                        cellText.setLength(0)
                    }
                    "Data" -> if (currentRow != null) {
                        inData = true
                        cellText.setLength(0)
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
                    if (inCashierBackup) embeddedJson.append(parser.text.orEmpty())
                    if (inData) cellText.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> when (parser.name.substringAfter(':')) {
                    "cashierBackup" -> inCashierBackup = false
                    "Data" -> inData = false
                    "Cell" -> {
                        val row = currentRow
                        if (row != null && currentCellIdx >= 0) {
                            while (row.size <= currentCellIdx) row.add("")
                            row[currentCellIdx] = cellText.toString().trim()
                            currentCellIdx++
                        }
                    }
                    "Row" -> {
                        currentRow?.let { row ->
                            if (row.any { it.isNotBlank() }) currentRows?.add(row)
                        }
                        currentRow = null
                    }
                    "Worksheet" -> {
                        currentRows = null
                        currentSheetName = ""
                    }
                }
            }
            event = parser.next()
        }

        val rawEmbedded = embeddedJson.toString().trim()
        if (rawEmbedded.startsWith("{")) {
            JSONObject(rawEmbedded)
            return@runCatching rawEmbedded
        }

        if (sheets.isEmpty()) {
            throw IllegalArgumentException("ملف XML لا يحتوي على بيانات نسخة احتياطية صالحة.")
        }
        ExcelExportManager.buildBackupJsonFromSheets(sheets, "استعادة من ملف XML")
    }

    private fun parseCsvOrTsvBackup(text: String, fileNameHint: String): Result<String> = runCatching {
        val allRows = parseDelimitedTable(text)
        if (allRows.size < 2) {
            throw IllegalArgumentException(
                "صيغة الملف غير مدعومة أو فارغة. الصيغ المدعومة: Excel (.xlsx) • PDF • JSON • CSV • XML • ZIP."
            )
        }

        // Support both multi-section CSV files (where a row starts with a sheet title) and single-table CSVs
        val sheets = linkedMapOf<String, MutableList<List<String>>>()
        var currentSectionName: String? = null
        var currentBucket = mutableListOf<List<String>>()

        fun flushBucket() {
            if (currentBucket.size >= 2) {
                val targetName = currentSectionName ?: detectSheetName(currentBucket, fileNameHint)
                if (targetName != null) {
                    val existing = sheets.getOrPut(targetName) { mutableListOf() }
                    if (existing.isEmpty()) {
                        existing.addAll(currentBucket)
                    } else {
                        existing.addAll(currentBucket.drop(1))
                    }
                }
            }
            currentBucket = mutableListOf()
        }

        for (row in allRows) {
            val nonEmpty = row.filter { it.isNotBlank() }
            if (nonEmpty.isEmpty()) {
                if (currentSectionName != null) {
                    flushBucket()
                    currentSectionName = null
                }
                continue
            }
            val single = if (nonEmpty.size == 1) matchKnownSheetTitle(nonEmpty.first()) else null
            if (single != null) {
                flushBucket()
                currentSectionName = single
                continue
            }
            val detectedHeader = detectSheetNameByHeaderRow(row)
            if (detectedHeader != null && currentBucket.isNotEmpty() && detectedHeader != currentSectionName) {
                flushBucket()
                currentSectionName = detectedHeader
            }
            currentBucket.add(row)
        }
        flushBucket()

        if (sheets.isEmpty()) {
            throw IllegalArgumentException(
                "تعذر التعرّف على أعمدة البيانات في الملف. الصيغ المدعومة: Excel (.xlsx) • PDF • JSON • CSV • XML • ZIP."
            )
        }
        ExcelExportManager.buildBackupJsonFromSheets(sheets, "استعادة من ملف CSV")
    }

    private fun parseDelimitedTable(text: String): List<List<String>> {
        val delimiter = detectDelimiter(text)
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == delimiter -> {
                    currentRow.add(cell.toString().trim())
                    cell.setLength(0)
                }
                ch == '\r' -> {
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(cell.toString().trim())
                    cell.setLength(0)
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                ch == '\n' -> {
                    currentRow.add(cell.toString().trim())
                    cell.setLength(0)
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString().trim())
            rows.add(currentRow.toList())
        }
        return rows
    }

    private fun detectDelimiter(text: String): Char {
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        val tabs = firstLine.count { it == '\t' }
        val semis = firstLine.count { it == ';' }
        val commas = firstLine.count { it == ',' }
        return when {
            tabs >= commas && tabs >= semis && tabs > 0 -> '\t'
            semis > commas -> ';'
            else -> ','
        }
    }

    private fun matchKnownSheetTitle(raw: String): String? {
        val clean = raw.trim()
        return when {
            clean.contains("ملخص النسخة") -> "ملخص النسخة"
            clean.contains("الأصناف والمخزون") -> "الأصناف والمخزون"
            clean.contains("العملاء والموردون") -> "العملاء والموردون"
            clean.contains("تفاصيل الفواتير") -> "تفاصيل الفواتير"
            clean.contains("الفواتير") -> "الفواتير"
            clean.contains("السندات والتحصيلات") -> "السندات والتحصيلات"
            clean.contains("المصروفات والنافق") -> "المصروفات والنافق"
            else -> null
        }
    }

    private fun detectSheetNameByHeaderRow(row: List<String>): String? {
        val joined = row.joinToString("|") { it.trim() }
        return when {
            joined.contains("الصنف") && (joined.contains("سعر القطاعي") || joined.contains("سعر الجملة") || joined.contains("عدد الطيور")) ->
                "الأصناف والمخزون"
            joined.contains("الاسم") && joined.contains("الهاتف") && joined.contains("التصنيف") && joined.contains("الرصيد") ->
                "العملاء والموردون"
            joined.contains("رقم الفاتورة") && joined.contains("الصنف") && joined.contains("سعر الكيلو") ->
                "تفاصيل الفواتير"
            joined.contains("رقم الفاتورة") && (joined.contains("العملية") || joined.contains("العميل")) ->
                "الفواتير"
            joined.contains("النوع") && joined.contains("طريقة الدفع") && joined.contains("المبلغ") ->
                "السندات والتحصيلات"
            joined.contains("البيان") && joined.contains("طيور نافقة") ->
                "المصروفات والنافق"
            joined.contains("البيان") && joined.contains("القيمة") ->
                "ملخص النسخة"
            else -> null
        }
    }

    private fun detectSheetName(rows: List<List<String>>, fileNameHint: String): String? {
        val header = rows.firstOrNull() ?: return null
        return detectSheetNameByHeaderRow(header) ?: matchKnownSheetTitle(fileNameHint)
    }

    private fun parseSqliteDatabaseToJson(bytes: ByteArray): Result<String> = runCatching {
        val tmpFile = File.createTempFile("import_db_", ".db")
        try {
            tmpFile.writeBytes(bytes)
            val db = SQLiteDatabase.openDatabase(
                tmpFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            val root = JSONObject().apply {
                put("schemaVersion", 1)
                put("app", "كاشير بلس للدواجن")
                put("triggerEvent", "SQLite Import")
                put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date()))
            }

            val tables = mutableListOf<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table';", null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    tables.add(cursor.getString(0).orEmpty())
                }
            }

            fun queryTableToJSONArray(possibleNames: List<String>): JSONArray {
                val tableName = tables.firstOrNull { t -> possibleNames.any { it.equals(t, ignoreCase = true) } }
                    ?: return JSONArray()
                val arr = JSONArray()
                db.rawQuery("SELECT * FROM $tableName", null)?.use { cursor ->
                    val colNames = cursor.columnNames
                    while (cursor.moveToNext()) {
                        val obj = JSONObject()
                        for (i in colNames.indices) {
                            val col = colNames[i]
                            val valObj = when (cursor.getType(i)) {
                                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(i)
                                Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(i)
                                Cursor.FIELD_TYPE_STRING -> cursor.getString(i)
                                Cursor.FIELD_TYPE_BLOB -> runCatching { String(cursor.getBlob(i)) }.getOrNull() ?: ""
                                else -> cursor.getString(i) ?: ""
                            }
                            obj.put(col, valObj)
                        }
                        arr.put(obj)
                    }
                }
                return arr
            }

            root.put("products", queryTableToJSONArray(listOf("products", "items", "poultry_products", "product", "goods")))
            root.put("customers", queryTableToJSONArray(listOf("customers", "clients", "customer", "client")))
            root.put("invoices", queryTableToJSONArray(listOf("invoices", "bills", "invoice", "sales")))
            root.put("expenses", queryTableToJSONArray(listOf("expenses", "expense", "mortality", "losses")))
            root.put("payments", queryTableToJSONArray(listOf("payments", "customer_payments", "receipts", "transactions")))

            db.close()
            tmpFile.delete()
            root.toString(2)
        } catch (e: Exception) {
            tmpFile.delete()
            throw IllegalArgumentException("تعذر قراءة قاعدة بيانات SQLite: ${e.message}", e)
        }
    }
}

