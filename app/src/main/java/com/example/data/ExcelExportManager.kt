package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure Kotlin OOXML (.xlsx) workbook generator with full Arabic RTL worksheets,
 * styled headers, and numeric typing — zero heavy external library dependencies.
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
        fileName: String = "cashier_backup_${formatFileStamp()}.xlsx"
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
            writeWorkbookZip(fos, sheets)
        }
        file
    }

    private fun t(value: String) = ExcelCell.Text(value)
    private fun n(value: Double) = ExcelCell.Num(value)
    private fun n(value: Int) = ExcelCell.Num(value.toDouble())
    private fun n(value: Long) = ExcelCell.Num(value.toDouble())

    private fun writeWorkbookZip(outputStream: java.io.OutputStream, sheets: List<SheetData>) {
        ZipOutputStream(outputStream).use { zip ->
            fun putXml(entryName: String, xml: String) {
                zip.putNextEntry(ZipEntry(entryName))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            putXml("[Content_Types].xml", buildContentTypesXml(sheets.size))
            putXml("_rels/.rels", buildRootRelsXml())
            putXml("xl/workbook.xml", buildWorkbookXml(sheets))
            putXml("xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            putXml("xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { idx, sheet ->
                putXml("xl/worksheets/sheet${idx + 1}.xml", buildSheetXml(sheet, idx == 0))
            }
        }
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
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

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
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
}
