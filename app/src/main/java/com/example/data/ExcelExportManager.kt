package com.example.data

import android.content.Context
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pure Kotlin OOXML (.xlsx) workbook generator & importer with full Arabic RTL worksheets,
 * styled headers, numeric typing, and lossless backup restore — zero heavy external dependencies.
 */
class ExcelExportManager(private val context: Context) {

    private sealed interface ExcelCell {
        data class Text(val value: String) : ExcelCell
        data class Num(val value: Double) : ExcelCell
    }

    private data class SheetData(
        val name: String,
        val headers: List<String>,
        val colWidths: List<Int>,
        val rows: List<List<ExcelCell>>
    )

    suspend fun generateFullBackupExcel(
        store: StoreSettings,
        products: List<PoultryProduct>,
        customers: List<Customer>,
        invoices: List<Invoice>,
        expenses: List<Expense>,
        payments: List<CustomerPayment>,
        triggerEvent: String,
        fileName: String = "cashier_backup_${formatFileStamp()}.xlsx",
        embeddedBackupJson: String? = null
    ): File = withContext(Dispatchers.IO) {
        val completed = invoices.filter { it.statusEnum() == InvoiceStatus.COMPLETED }
        val completedSales = completed.filter { it.invoiceKindEnum() == InvoiceKind.SALE }
        val completedPurchases = completed.filter { it.invoiceKindEnum() == InvoiceKind.PURCHASE }
        val totalSales = completedSales.sumOf { it.totalAmount }
        val totalPurchases = completedPurchases.sumOf { it.totalAmount }
        val wholesaleSales = completedSales.filter { it.saleTypeEnum() == SaleType.WHOLESALE }.sumOf { it.totalAmount }
        val retailSales = completedSales.filter { it.saleTypeEnum() == SaleType.RETAIL }.sumOf { it.totalAmount }
        val totalWeight = completedSales.sumOf { it.totalNetKg }
        val totalExpenses = expenses.sumOf { it.amount }
        val netProfit = completedSales.sumOf { it.estimatedProfit() } - totalExpenses
        val totalReceivable = customers.filter { it.debtBalance > 0.0 }.sumOf { it.debtBalance }
        val totalPayable = customers.filter { it.debtBalance < 0.0 }.sumOf { kotlin.math.abs(it.debtBalance) }
        val nowStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date())

        val sheets = listOf(
            SheetData(
                name = "ملخص النسخة",
                headers = listOf("البيان", "القيمة"),
                colWidths = listOf(32, 32),
                rows = listOf(
                    listOf(t("اسم المحل"), t(store.storeName)),
                    listOf(t("هاتف المحل"), t(store.phone.ifBlank { "-" })),
                    listOf(t("العملة"), t(store.currency)),
                    listOf(t("الحدث"), t(triggerEvent)),
                    listOf(t("تاريخ التصدير"), t(nowStr)),
                    listOf(t("عدد الأصناف"), n(products.size)),
                    listOf(t("عدد العملاء والموردين"), n(customers.size)),
                    listOf(t("فواتير البيع المكتملة"), n(completedSales.size)),
                    listOf(t("فواتير الشراء المكتملة"), n(completedPurchases.size)),
                    listOf(t("إجمالي مبيعات الجملة"), n(wholesaleSales)),
                    listOf(t("إجمالي مبيعات القطاعي"), n(retailSales)),
                    listOf(t("إجمالي المبيعات"), n(totalSales)),
                    listOf(t("إجمالي المشتريات"), n(totalPurchases)),
                    listOf(t("إجمالي الوزن المباع (كجم)"), n(totalWeight)),
                    listOf(t("إجمالي المصروفات والنافق"), n(totalExpenses)),
                    listOf(t("صافي الربح التقديري"), n(netProfit)),
                    listOf(t("لنا عند العملاء"), n(totalReceivable)),
                    listOf(t("علينا للموردين"), n(totalPayable))
                )
            ),
            SheetData(
                name = "الأصناف والمخزون",
                headers = listOf("الصنف", "التصنيف", "سعر القطاعي", "سعر الجملة", "التكلفة", "عدد الطيور", "الوزن كجم", "حد التنبيه", "ملاحظات"),
                colWidths = listOf(22, 16, 14, 14, 14, 14, 14, 12, 26),
                rows = products.map { p ->
                    listOf(
                        t(p.name),
                        t(p.categoryEnum().labelAr),
                        n(p.retailPricePerKg),
                        n(p.wholesalePricePerKg),
                        n(p.costPerKg),
                        n(p.stockBirds),
                        n(p.stockKg),
                        n(p.lowStockBirds),
                        t(p.notes)
                    )
                }
            ),
            SheetData(
                name = "العملاء والموردون",
                headers = listOf("الاسم", "الهاتف", "التصنيف", "إجمالي التعاملات", "الرصيد (موجب عليه / سالب له)", "ملاحظات"),
                colWidths = listOf(24, 18, 16, 18, 22, 28),
                rows = customers.map { c ->
                    listOf(
                        t(c.name),
                        t(c.phone),
                        t(c.typeEnum().labelAr),
                        n(c.totalPurchases),
                        n(c.debtBalance),
                        t(c.notes)
                    )
                }
            ),
            SheetData(
                name = "الفواتير",
                headers = listOf(
                    "رقم الفاتورة", "العملية", "التاريخ", "نوع السعر", "العميل / المورد", "البائع", "طريقة الدفع", "الحالة",
                    "الطيور", "قائم كجم", "فارغ كجم", "صافي كجم",
                    "المجموع", "الخصم", "الإجمالي", "المدفوع", "المتبقي آجل", "الرصيد السابق", "المسدد من السابق", "الحساب بعد الفاتورة", "الربح التقديري", "ملاحظات"
                ),
                colWidths = listOf(20, 14, 20, 12, 22, 18, 14, 12, 10, 12, 12, 12, 14, 12, 14, 14, 14, 14, 14, 18, 14, 24),
                rows = invoices.map { inv ->
                    listOf(
                        t(inv.invoiceNumber),
                        t(inv.invoiceKindEnum().labelAr),
                        t(formatDateTime(inv.createdAt)),
                        t(inv.saleTypeEnum().labelAr),
                        t(inv.customerName),
                        t(inv.sellerName.ifBlank { "-" }),
                        t(inv.paymentEnum().labelAr),
                        t(inv.statusEnum().labelAr),
                        n(inv.totalBirds),
                        n(inv.totalGrossKg),
                        n(inv.totalTareKg),
                        n(inv.totalNetKg),
                        n(inv.subtotal),
                        n(inv.discount),
                        n(inv.totalAmount),
                        n(inv.paidAmount),
                        n(inv.remainingAmount),
                        n(inv.previousDebt),
                        n(inv.oldDebtPaid),
                        n(inv.totalDebtAfter()),
                        n(inv.estimatedProfit()),
                        t(inv.notes)
                    )
                }
            ),
            SheetData(
                name = "تفاصيل الفواتير",
                headers = listOf("رقم الفاتورة", "العملية", "العميل / المورد", "التاريخ", "الصنف", "العدد", "الأقفاص", "قائم كجم", "فارغ كجم", "صافي كجم", "سعر الكيلو", "الإجمالي"),
                colWidths = listOf(20, 14, 22, 20, 22, 10, 10, 12, 12, 12, 12, 14),
                rows = invoices.flatMap { inv ->
                    inv.items.map { item ->
                        listOf(
                            t(inv.invoiceNumber),
                            t(inv.invoiceKindEnum().badgeAr),
                            t(inv.customerName),
                            t(formatDateTime(inv.createdAt)),
                            t(item.productName),
                            n(item.birdCount),
                            n(item.crateCount),
                            n(item.grossWeightKg),
                            n(item.tareWeightKg),
                            n(item.netWeightKg),
                            n(item.pricePerKg),
                            n(item.lineTotal)
                        )
                    }
                }
            ),
            SheetData(
                name = "السندات والتحصيلات",
                headers = listOf("التاريخ", "النوع", "العميل / المورد", "البائع", "طريقة الدفع", "المبلغ", "ملاحظات"),
                colWidths = listOf(20, 18, 24, 18, 16, 16, 30),
                rows = payments.map { p ->
                    listOf(
                        t(formatDateTime(p.createdAt)),
                        t(p.paymentKindEnum().labelAr),
                        t(p.customerName),
                        t(p.sellerName.ifBlank { "-" }),
                        t(p.paymentEnum().labelAr),
                        n(p.amount),
                        t(p.notes)
                    )
                }
            ),
            SheetData(
                name = "المصروفات والنافق",
                headers = listOf("التاريخ", "البيان", "التصنيف", "المبلغ", "طيور نافقة", "وزن نافق كجم", "ملاحظات"),
                colWidths = listOf(20, 24, 16, 14, 12, 14, 28),
                rows = expenses.map { e ->
                    listOf(
                        t(formatDateTime(e.createdAt)),
                        t(e.title),
                        t(e.categoryEnum().labelAr),
                        n(e.amount),
                        n(e.mortalityBirds),
                        n(e.mortalityKg),
                        t(e.notes)
                    )
                }
            )
        )

        val dir = File(context.cacheDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(24)?.forEach { it.delete() }
        val file = File(dir, fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_"))
        FileOutputStream(file).use { fos ->
            writeWorkbookZip(fos, sheets, embeddedBackupJson)
        }
        file
    }

    private fun t(value: String) = ExcelCell.Text(value)
    private fun n(value: Double) = ExcelCell.Num(value)
    private fun n(value: Int) = ExcelCell.Num(value.toDouble())
    private fun n(value: Long) = ExcelCell.Num(value.toDouble())

    private fun writeWorkbookZip(
        outputStream: java.io.OutputStream,
        sheets: List<SheetData>,
        embeddedBackupJson: String? = null
    ) {
        val hasCustomXml = !embeddedBackupJson.isNullOrBlank()
        ZipOutputStream(outputStream).use { zip ->
            fun putXml(entryName: String, xml: String) {
                zip.putNextEntry(ZipEntry(entryName))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putXml("[Content_Types].xml", buildContentTypesXml(sheets.size, hasCustomXml))
            putXml("_rels/.rels", buildRootRelsXml())
            putXml("xl/workbook.xml", buildWorkbookXml(sheets))
            putXml("xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size, hasCustomXml))
            putXml("xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { idx, sheet ->
                putXml("xl/worksheets/sheet${idx + 1}.xml", buildSheetXml(sheet, idx == 0))
            }
            if (hasCustomXml) {
                val safeCdata = embeddedBackupJson!!.replace("]]>", "]]]]><![CDATA[>")
                val customXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><cashierBackup><![CDATA[$safeCdata]]></cashierBackup>"""
                putXml("customXml/item1.xml", customXml)
            }
        }
    }

    private fun buildContentTypesXml(sheetCount: Int, hasCustomXml: Boolean): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        if (hasCustomXml) {
            append("""<Override PartName="/customXml/item1.xml" ContentType="application/xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun buildWorkbookXml(sheets: List<SheetData>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sheets.forEachIndexed { i, s ->
            val safeName = xmlEscape(s.name.take(31))
            append("""<sheet name="$safeName" sheetId="${i + 1}" r:id="rId${i + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int, hasCustomXml: Boolean): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        if (hasCustomXml) {
            append("""<Relationship Id="rId${sheetCount + 2}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/customXml" Target="../customXml/item1.xml"/>""")
        }
        append("</Relationships>")
    }

    /** Styles: 0 = default, 1 = Emerald bold white header, 2 = bordered data cell, 3 = zebra row cell */
    private fun buildStylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            """<fonts count="2">""" +
            """<font><sz val="11"/><name val="Arial"/></font>""" +
            """<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Arial"/></font>""" +
            """</fonts>""" +
            """<fills count="4">""" +
            """<fill><patternFill patternType="none"/></fill>""" +
            """<fill><patternFill patternType="gray125"/></fill>""" +
            """<fill><patternFill patternType="solid"><fgColor rgb="FF0F5132"/></patternFill></fill>""" +
            """<fill><patternFill patternType="solid"><fgColor rgb="FFF3F7F4"/></patternFill></fill>""" +
            """</fills>""" +
            """<borders count="2">""" +
            """<border><left/><right/><top/><bottom/><diagonal/></border>""" +
            """<border><left style="thin"><color rgb="FFD1DCD5"/></left><right style="thin"><color rgb="FFD1DCD5"/></right><top style="thin"><color rgb="FFD1DCD5"/></top><bottom style="thin"><color rgb="FFD1DCD5"/></bottom><diagonal/></border>""" +
            """</borders>""" +
            """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
            """<cellXfs count="4">""" +
            """<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
            """<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>""" +
            """<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>""" +
            """<xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1"/></xf>""" +
            """</cellXfs>""" +
            """</styleSheet>"""

    private fun buildSheetXml(sheet: SheetData, isSelected: Boolean): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<sheetViews><sheetView rightToLeft="1" tabSelected="${if (isSelected) 1 else 0}" workbookViewId="0"/></sheetViews>""")
        append("<cols>")
        sheet.colWidths.forEachIndexed { idx, w ->
            append("""<col min="${idx + 1}" max="${idx + 1}" width="$w" customWidth="1"/>""")
        }
        append("</cols><sheetData>")

        // Header row (style 1)
        append("""<row r="1" ht="24" customHeight="1">""")
        sheet.headers.forEachIndexed { cIdx, title ->
            val ref = "${colLetter(cIdx)}1"
            append("""<c r="$ref" t="inlineStr" s="1"><is><t>${xmlEscape(title)}</t></is></c>""")
        }
        append("</row>")

        // Data rows
        sheet.rows.forEachIndexed { rIdx, row ->
            val excelRow = rIdx + 2
            val styleId = if (rIdx % 2 == 1) 3 else 2
            append("""<row r="$excelRow" ht="20" customHeight="1">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colLetter(cIdx)}$excelRow"
                when (cell) {
                    is ExcelCell.Text -> append("""<c r="$ref" t="inlineStr" s="$styleId"><is><t>${xmlEscape(cell.value)}</t></is></c>""")
                    is ExcelCell.Num -> {
                        val safeVal = if (cell.value.isFinite()) cell.value else 0.0
                        append("""<c r="$ref" t="n" s="$styleId"><v>$safeVal</v></c>""")
                    }
                }
            }
            append("</row>")
        }

        append("</sheetData></worksheet>")
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A' + (i % 26)))
            i = i / 26 - 1
        }
        return sb.toString()
    }

    private fun xmlEscape(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                '\n', '\r', '\t' -> append(ch)
                else -> if (ch.code >= 0x20) append(ch)
            }
        }
    }

    companion object {
        private const val MAX_UNZIPPED_BYTES = 25L * 1024L * 1024L

        fun isZipHeader(bytes: ByteArray): Boolean =
            bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

        fun parseBackupExcelToJson(bytes: ByteArray): Result<String> = runCatching {
            if (!isZipHeader(bytes)) {
                throw IllegalArgumentException("الملف المحدد ليس ملف Excel (.xlsx) صالحاً.")
            }

            val entries = readZipEntries(bytes)

            // 1. Prefer embedded lossless JSON snapshot if exported by this version or newer
            entries["customXml/item1.xml"]?.let { customBytes ->
                val embedded = extractEmbeddedBackupJson(customBytes)
                if (!embedded.isNullOrBlank()) {
                    return@runCatching embedded
                }
            }

            // 2. Fallback: parse human-readable OOXML worksheets directly (supports older exports & edited Excel files)
            val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
            val relsMap = entries["xl/_rels/workbook.xml.rels"]?.let(::parseWorkbookRels).orEmpty()
            val sheetPathsByName = entries["xl/workbook.xml"]?.let { wb ->
                parseWorkbookSheets(wb, relsMap)
            }.orEmpty()

            val sheetsByName = linkedMapOf<String, List<List<String>>>()
            sheetPathsByName.forEach { (sheetName, path) ->
                val sheetBytes = entries[path] ?: return@forEach
                sheetsByName[sheetName] = parseWorksheetRows(sheetBytes, sharedStrings)
            }

            // Fallback by standard sheet index if workbook.xml naming differed
            if (sheetsByName.isEmpty()) {
                val fallbackNames = listOf(
                    "ملخص النسخة",
                    "الأصناف والمخزون",
                    "العملاء والموردون",
                    "الفواتير",
                    "تفاصيل الفواتير",
                    "السندات والتحصيلات",
                    "المصروفات والنافق"
                )
                fallbackNames.forEachIndexed { idx, name ->
                    entries["xl/worksheets/sheet${idx + 1}.xml"]?.let { sb ->
                        sheetsByName[name] = parseWorksheetRows(sb, sharedStrings)
                    }
                }
            }

            buildBackupJsonFromSheets(sheetsByName, "استعادة من ملف Excel (.xlsx)")
        }

        internal fun buildBackupJsonFromSheets(
            sheetsByName: Map<String, List<List<String>>>,
            triggerLabel: String
        ): String {
            val summaryRows = findSheet(sheetsByName, "ملخص النسخة")
            val productsRows = findSheet(sheetsByName, "الأصناف والمخزون")
            val customersRows = findSheet(sheetsByName, "العملاء والموردون")
            val invoicesRows = findSheet(sheetsByName, "الفواتير")
            val detailsRows = findSheet(sheetsByName, "تفاصيل الفواتير")
            val paymentsRows = findSheet(sheetsByName, "السندات والتحصيلات")
            val expensesRows = findSheet(sheetsByName, "المصروفات والنافق")

            if (summaryRows == null && productsRows == null && customersRows == null &&
                invoicesRows == null && paymentsRows == null && expensesRows == null
            ) {
                throw IllegalArgumentException(
                    "الملف لا يحتوي على أوراق أو أعمدة النسخة الاحتياطية الخاصة بتطبيق كاشير بلس."
                )
            }

            val root = JSONObject()
            root.put("schemaVersion", 1)
            root.put("app", "كاشير بلس للدواجن")
            root.put("triggerEvent", triggerLabel)

            // Store summary
            val storeObj = JSONObject().apply {
                put("storeName", "كاشير بلس للدواجن")
                put("phone", "")
                put("currency", "ج.م")
                put("defaultCrateWeightKg", 5.5)
            }
            summaryRows?.drop(1)?.forEach { row ->
                val label = row.getOrNull(0)?.trim().orEmpty()
                val value = row.getOrNull(1)?.trim().orEmpty()
                when (label) {
                    "اسم المحل" -> if (value.isNotBlank()) storeObj.put("storeName", value)
                    "هاتف المحل" -> storeObj.put("phone", if (value == "-") "" else value)
                    "العملة" -> if (value.isNotBlank()) storeObj.put("currency", value)
                }
            }
            root.put("store", storeObj)

            // Products
            val productsArr = JSONArray()
            productsRows?.drop(1)?.forEach { row ->
                val name = cellText(row, 0)
                if (name.isBlank()) return@forEach
                productsArr.put(JSONObject().apply {
                    put("id", "")
                    put("name", name)
                    put("category", mapPoultryCategory(cellText(row, 1)))
                    put("retailPricePerKg", cellDouble(row, 2))
                    put("wholesalePricePerKg", cellDouble(row, 3))
                    put("costPerKg", cellDouble(row, 4))
                    put("stockBirds", cellDouble(row, 5).toLong())
                    put("stockKg", cellDouble(row, 6))
                    put("lowStockBirds", cellDouble(row, 7, 10.0).toLong())
                    put("notes", cellText(row, 8))
                })
            }
            root.put("products", productsArr)

            // Customers
            val customersArr = JSONArray()
            val custHeader = customersRows?.firstOrNull().orEmpty()
            val custDebtCol = custHeader.indexOfFirst { it.contains("رصيد") || it.contains("مديونية") }
                .takeIf { it >= 0 } ?: 4
            val custTotalCol = custHeader.indexOfFirst { it.contains("إجمالي") || it.contains("مشتريات") || it.contains("تعاملات") }
                .takeIf { it >= 0 } ?: 3
            customersRows?.drop(1)?.forEach { row ->
                val name = cellText(row, 0)
                if (name.isBlank()) return@forEach
                customersArr.put(JSONObject().apply {
                    put("id", "")
                    put("name", name)
                    put("phone", cellText(row, 1))
                    put("customerType", mapCustomerType(cellText(row, 2)))
                    put("totalPurchases", cellDouble(row, custTotalCol))
                    put("debtBalance", cellDouble(row, custDebtCol))
                    put("notes", cellText(row, 5))
                })
            }
            root.put("customers", customersArr)

            // Invoice line items grouped by invoiceNumber
            val itemsByInvoiceNumber = linkedMapOf<String, MutableList<JSONObject>>()
            detailsRows?.drop(1)?.forEach { row ->
                val invNumber = cellText(row, 0)
                val productName = cellText(row, 4)
                if (invNumber.isBlank() || productName.isBlank()) return@forEach
                val itemObj = JSONObject().apply {
                    put("productId", "")
                    put("productName", productName)
                    put("birdCount", cellDouble(row, 5).toLong())
                    put("crateCount", cellDouble(row, 6).toLong())
                    put("tarePerCrateKg", 0.0)
                    put("grossWeightKg", cellDouble(row, 7))
                    put("tareWeightKg", cellDouble(row, 8))
                    put("netWeightKg", cellDouble(row, 9))
                    put("pricePerKg", cellDouble(row, 10))
                    put("costPerKg", 0.0)
                    put("lineTotal", cellDouble(row, 11))
                }
                itemsByInvoiceNumber.getOrPut(invNumber) { mutableListOf() }.add(itemObj)
            }

            // Invoices
            val invoicesArr = JSONArray()
            invoicesRows?.drop(1)?.forEach { row ->
                val invNumber = cellText(row, 0)
                val customerName = cellText(row, 4)
                if (invNumber.isBlank() && customerName.isBlank()) return@forEach
                val totalBirds = cellDouble(row, 8).toLong()
                val totalGross = cellDouble(row, 9)
                val totalTare = cellDouble(row, 10)
                val totalNet = cellDouble(row, 11)
                val subtotal = cellDouble(row, 12)
                val discount = cellDouble(row, 13)
                val totalAmount = cellDouble(row, 14)
                val paidAmount = cellDouble(row, 15)
                val remainingAmount = cellDouble(row, 16)
                val previousDebt = cellDouble(row, 17)
                val oldDebtPaid = cellDouble(row, 18)
                val estProfit = cellDouble(row, 20)
                val invKind = mapInvoiceKind(cellText(row, 1))
                val estCost = if (invKind == InvoiceKind.PURCHASE.name) 0.0 else (totalAmount - estProfit).coerceAtLeast(0.0)

                val lineItems = itemsByInvoiceNumber[invNumber].orEmpty().ifEmpty {
                    listOf(
                        JSONObject().apply {
                            put("productId", "")
                            put("productName", "أصناف الفاتورة")
                            put("birdCount", totalBirds)
                            put("crateCount", 0L)
                            put("tarePerCrateKg", 0.0)
                            put("grossWeightKg", totalGross)
                            put("tareWeightKg", totalTare)
                            put("netWeightKg", totalNet)
                            put("pricePerKg", if (totalNet > 0.0) roundMoney(subtotal / totalNet) else 0.0)
                            put("costPerKg", 0.0)
                            put("lineTotal", subtotal)
                        }
                    )
                }

                invoicesArr.put(JSONObject().apply {
                    put("id", "")
                    put("invoiceNumber", invNumber.ifBlank { "INV-${invoicesArr.length() + 1}" })
                    put("invoiceKind", invKind)
                    put("saleType", mapSaleType(cellText(row, 3)))
                    put("customerId", "")
                    put("customerName", customerName.ifBlank { "عميل نقدي" })
                    val rawSeller = cellText(row, 5)
                    put("sellerName", if (rawSeller == "-") "" else rawSeller)
                    put("sellerUid", "")
                    put("paymentMethod", mapPaymentMethod(cellText(row, 6)))
                    put("status", mapInvoiceStatus(cellText(row, 7)))
                    put("totalBirds", totalBirds)
                    put("totalGrossKg", totalGross)
                    put("totalTareKg", totalTare)
                    put("totalNetKg", totalNet)
                    put("subtotal", subtotal)
                    put("discount", discount)
                    put("totalAmount", totalAmount)
                    put("paidAmount", paidAmount)
                    put("remainingAmount", remainingAmount)
                    put("previousDebt", previousDebt)
                    put("oldDebtPaid", oldDebtPaid)
                    put("estimatedCost", estCost)
                    put("notes", cellText(row, 21))
                    put("createdAtMs", parseArabicDateTime(cellText(row, 2)))
                    put("items", JSONArray().apply { lineItems.forEach(::put) })
                })
            }
            root.put("invoices", invoicesArr)

            // Payments
            val paymentsArr = JSONArray()
            paymentsRows?.drop(1)?.forEach { row ->
                val customerName = cellText(row, 2)
                val amount = cellDouble(row, 5)
                if (customerName.isBlank() || amount <= 0.0) return@forEach
                val rawSeller = cellText(row, 3)
                paymentsArr.put(JSONObject().apply {
                    put("id", "")
                    put("createdAtMs", parseArabicDateTime(cellText(row, 0)))
                    put("paymentKind", mapPaymentKind(cellText(row, 1)))
                    put("customerId", "")
                    put("customerName", customerName)
                    put("sellerUid", "")
                    put("sellerName", if (rawSeller == "-") "" else rawSeller)
                    put("paymentMethod", mapPaymentMethod(cellText(row, 4)))
                    put("amount", amount)
                    put("notes", cellText(row, 6))
                })
            }
            root.put("payments", paymentsArr)

            // Expenses
            val expensesArr = JSONArray()
            expensesRows?.drop(1)?.forEach { row ->
                val title = cellText(row, 1)
                if (title.isBlank()) return@forEach
                expensesArr.put(JSONObject().apply {
                    put("id", "")
                    put("createdAtMs", parseArabicDateTime(cellText(row, 0)))
                    put("title", title)
                    put("category", mapExpenseCategory(cellText(row, 2)))
                    put("amount", cellDouble(row, 3))
                    put("mortalityBirds", cellDouble(row, 4).toLong())
                    put("mortalityKg", cellDouble(row, 5))
                    put("sellerUid", "")
                    put("sellerName", "")
                    put("notes", cellText(row, 6))
                })
            }
            root.put("expenses", expensesArr)

            if (productsArr.length() == 0 && customersArr.length() == 0 && invoicesArr.length() == 0 && expensesArr.length() == 0 && paymentsArr.length() == 0) {
                throw IllegalArgumentException("الملف فارغ ولا يحتوي على بيانات أصناف أو عملاء للاستعادة.")
            }

            return root.toString()
        }

        internal fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
            val entries = linkedMapOf<String, ByteArray>()
            var totalBytes = 0L
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                val buf = ByteArray(8192)
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val out = ByteArrayOutputStream()
                        while (true) {
                            val read = zip.read(buf)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > MAX_UNZIPPED_BYTES) {
                                throw IllegalArgumentException("حجم ملف Excel كبير جداً.")
                            }
                            out.write(buf, 0, read)
                        }
                        entries[entry.name.removePrefix("/")] = out.toByteArray()
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            return entries
        }

        private fun extractEmbeddedBackupJson(xmlBytes: ByteArray): String? {
            return runCatching {
                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(StringReader(String(xmlBytes, Charsets.UTF_8)))
                val sb = StringBuilder()
                var inTag = false
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> if (parser.name == "cashierBackup") inTag = true
                        XmlPullParser.TEXT, XmlPullParser.CDSECT -> if (inTag) sb.append(parser.text.orEmpty())
                        XmlPullParser.END_TAG -> if (parser.name == "cashierBackup") inTag = false
                    }
                    event = parser.next()
                }
                val raw = sb.toString().trim()
                if (raw.startsWith("{")) {
                    JSONObject(raw) // validate JSON
                    raw
                } else {
                    null
                }
            }.getOrNull()
        }

        private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
            val list = mutableListOf<String>()
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(String(xmlBytes, Charsets.UTF_8)))
            var inSi = false
            var inT = false
            val current = StringBuilder()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "si" -> {
                            inSi = true
                            current.setLength(0)
                        }
                        "t" -> if (inSi) inT = true
                    }
                    XmlPullParser.TEXT, XmlPullParser.CDSECT -> if (inSi && inT) {
                        current.append(parser.text.orEmpty())
                    }
                    XmlPullParser.END_TAG -> when (parser.name) {
                        "t" -> inT = false
                        "si" -> {
                            inSi = false
                            list.add(current.toString())
                        }
                    }
                }
                event = parser.next()
            }
            return list
        }

        private fun parseWorkbookRels(xmlBytes: ByteArray): Map<String, String> {
            val map = linkedMapOf<String, String>()
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(String(xmlBytes, Charsets.UTF_8)))
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
                    val id = parser.getAttributeValue(null, "Id").orEmpty()
                    val target = parser.getAttributeValue(null, "Target").orEmpty()
                    if (id.isNotBlank() && target.isNotBlank()) {
                        val normalized = when {
                            target.startsWith("/") -> target.removePrefix("/")
                            target.startsWith("xl/") -> target
                            else -> "xl/${target.removePrefix("./")}"
                        }
                        map[id] = normalized
                    }
                }
                event = parser.next()
            }
            return map
        }

        private fun parseWorkbookSheets(
            xmlBytes: ByteArray,
            relsMap: Map<String, String>
        ): LinkedHashMap<String, String> {
            val map = linkedMapOf<String, String>()
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(String(xmlBytes, Charsets.UTF_8)))
            var index = 1
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                    val name = parser.getAttributeValue(null, "name").orEmpty().trim()
                    val rId = parser.getAttributeValue(null, "r:id")
                        ?: parser.getAttributeValue("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                        ?: ""
                    val path = relsMap[rId] ?: "xl/worksheets/sheet$index.xml"
                    if (name.isNotBlank()) {
                        map[name] = path
                    }
                    index++
                }
                event = parser.next()
            }
            return map
        }

        private fun parseWorksheetRows(
            xmlBytes: ByteArray,
            sharedStrings: List<String>
        ): List<List<String>> {
            val rows = mutableListOf<List<String>>()
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(String(xmlBytes, Charsets.UTF_8)))

            var currentRow: MutableList<String>? = null
            var inCell = false
            var cellType = ""
            var cellColIdx = -1
            var inV = false
            var inIs = false
            var inT = false
            val vText = StringBuilder()
            val isText = StringBuilder()

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "row" -> currentRow = mutableListOf()
                        "c" -> {
                            inCell = true
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            val ref = parser.getAttributeValue(null, "r").orEmpty()
                            cellColIdx = if (ref.isNotBlank()) colRefToIndex(ref) else (currentRow?.size ?: 0)
                            vText.setLength(0)
                            isText.setLength(0)
                        }
                        "v" -> if (inCell) inV = true
                        "is" -> if (inCell) inIs = true
                        "t" -> if (inCell && inIs) inT = true
                    }
                    XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
                        if (inV) vText.append(parser.text.orEmpty())
                        else if (inT) isText.append(parser.text.orEmpty())
                    }
                    XmlPullParser.END_TAG -> when (parser.name) {
                        "v" -> inV = false
                        "t" -> inT = false
                        "is" -> inIs = false
                        "c" -> {
                            val row = currentRow
                            if (row != null && cellColIdx >= 0) {
                                val resolved = when (cellType) {
                                    "s" -> {
                                        val idx = vText.toString().trim().toIntOrNull()
                                        if (idx != null) sharedStrings.getOrNull(idx).orEmpty() else ""
                                    }
                                    "inlineStr" -> isText.toString().ifEmpty { vText.toString() }
                                    else -> vText.toString().ifEmpty { isText.toString() }
                                }
                                while (row.size <= cellColIdx) row.add("")
                                row[cellColIdx] = resolved
                            }
                            inCell = false
                        }
                        "row" -> {
                            currentRow?.let { rows.add(it) }
                            currentRow = null
                        }
                    }
                }
                event = parser.next()
            }
            return rows
        }

        private fun colRefToIndex(ref: String): Int {
            var result = 0
            var hasLetter = false
            for (ch in ref) {
                if (ch in 'A'..'Z') {
                    result = result * 26 + (ch - 'A' + 1)
                    hasLetter = true
                } else if (ch in 'a'..'z') {
                    result = result * 26 + (ch - 'a' + 1)
                    hasLetter = true
                } else {
                    break
                }
            }
            return if (hasLetter) result - 1 else -1
        }

        private fun findSheet(sheets: Map<String, List<List<String>>>, exactName: String): List<List<String>>? =
            sheets[exactName] ?: sheets.entries.firstOrNull { it.key.startsWith(exactName.take(15)) }?.value

        private fun cellText(row: List<String>, index: Int): String =
            row.getOrNull(index)?.trim().orEmpty()

        private fun cellDouble(row: List<String>, index: Int, default: Double = 0.0): Double {
            val raw = row.getOrNull(index) ?: return default
            val parsed = parseNumberInput(raw)
            return if (parsed != null && parsed.isFinite()) parsed else default
        }

        private fun mapPoultryCategory(raw: String): String {
            val clean = raw.trim()
            return PoultryCategory.entries.firstOrNull {
                it.labelAr == clean || it.name.equals(clean, ignoreCase = true)
            }?.name ?: when {
                clean.contains("بيضاء") -> PoultryCategory.WHITE.name
                clean.contains("ساسو") -> PoultryCategory.SASSO.name
                clean.contains("بلدي") -> PoultryCategory.BALADI.name
                clean.contains("بط") || clean.contains("طيور") -> PoultryCategory.DUCK.name
                clean.contains("أمهات") || clean.contains("امهات") -> PoultryCategory.MOTHERS.name
                clean.contains("كتاكيت") -> PoultryCategory.CHICKS.name
                else -> PoultryCategory.OTHER.name
            }
        }

        private fun mapCustomerType(raw: String): String {
            val clean = raw.trim()
            return CustomerType.entries.firstOrNull {
                it.labelAr == clean || it.badgeAr == clean || it.name.equals(clean, ignoreCase = true)
            }?.name ?: when {
                clean.contains("مورد") || clean.contains("مزرعة") -> CustomerType.SUPPLIER.name
                clean.contains("قطاعي") -> CustomerType.RETAIL.name
                else -> CustomerType.WHOLESALE.name
            }
        }

        private fun mapInvoiceKind(raw: String): String {
            val clean = raw.trim()
            return InvoiceKind.entries.firstOrNull {
                it.labelAr == clean || it.badgeAr == clean || it.name.equals(clean, ignoreCase = true)
            }?.name ?: if (clean.contains("شراء")) InvoiceKind.PURCHASE.name else InvoiceKind.SALE.name
        }

        private fun mapSaleType(raw: String): String {
            val clean = raw.trim()
            return SaleType.entries.firstOrNull {
                it.labelAr == clean || it.name.equals(clean, ignoreCase = true)
            }?.name ?: if (clean.contains("جملة")) SaleType.WHOLESALE.name else SaleType.RETAIL.name
        }

        private fun mapPaymentMethod(raw: String): String {
            val clean = raw.trim()
            return PaymentMethod.entries.firstOrNull {
                it.labelAr == clean || it.name.equals(clean, ignoreCase = true)
            }?.name ?: when {
                clean.contains("آجل") || clean.contains("اجل") -> PaymentMethod.CREDIT.name
                clean.contains("تحويل") || clean.contains("محفظة") -> PaymentMethod.TRANSFER.name
                else -> PaymentMethod.CASH.name
            }
        }

        private fun mapInvoiceStatus(raw: String): String {
            val clean = raw.trim()
            return InvoiceStatus.entries.firstOrNull {
                it.labelAr == clean || it.name.equals(clean, ignoreCase = true)
            }?.name ?: if (clean.contains("ملغ")) InvoiceStatus.VOIDED.name else InvoiceStatus.COMPLETED.name
        }

        private fun mapPaymentKind(raw: String): String {
            val clean = raw.trim()
            return PaymentKind.entries.firstOrNull {
                it.labelAr == clean || it.name.equals(clean, ignoreCase = true)
            }?.name ?: if (clean.contains("صرف") || clean.contains("مورد")) {
                PaymentKind.SUPPLIER_PAYOUT.name
            } else {
                PaymentKind.COLLECTION.name
            }
        }

        private fun mapExpenseCategory(raw: String): String {
            val clean = raw.trim()
            return ExpenseCategory.entries.firstOrNull {
                it.labelAr == clean || it.name.equals(clean, ignoreCase = true)
            }?.name ?: ExpenseCategory.OTHER.name
        }

        private fun parseArabicDateTime(raw: String): Long {
            val clean = normalizeDigitsToAscii(raw).trim()
            if (clean.isBlank() || clean == "الآن" || clean == "-") return 0L
            val patterns = listOf(
                "yyyy/MM/dd • hh:mm a" to Locale("ar"),
                "yyyy/MM/dd • hh:mm a" to Locale.US,
                "yyyy/MM/dd HH:mm" to Locale.US,
                "yyyy-MM-dd HH:mm" to Locale.US
            )
            for ((pattern, locale) in patterns) {
                val parsed = runCatching {
                    SimpleDateFormat(pattern, locale).parse(clean)?.time
                }.getOrNull()
                if (parsed != null && parsed > 0L) return parsed
            }
            return 0L
        }
    }
}
