package com.example.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfExportManager(private val context: Context) {

    private val pageWidth = 595 // A4 pt
    private val pageHeight = 842 // A4 pt
    private val marginH = 28f
    private val contentWidth = pageWidth - marginH * 2
    private val topMargin = 28f
    private val bottomLimit = pageHeight - 44f

    private val colorPrimary = Color.rgb(15, 81, 50)      // #0F5132 Emerald Deep
    private val colorPrimaryLight = Color.rgb(232, 244, 238)
    private val colorAmber = Color.rgb(180, 83, 9)        // #B45309
    private val colorAmberBg = Color.rgb(254, 243, 199)
    private val colorError = Color.rgb(185, 28, 28)       // #B91C1C
    private val colorErrorBg = Color.rgb(254, 226, 226)
    private val colorText = Color.rgb(24, 32, 28)
    private val colorMuted = Color.rgb(92, 107, 98)
    private val colorBorder = Color.rgb(209, 220, 213)
    private val colorZebra = Color.rgb(245, 248, 246)
    private val colorHeaderBg = Color.rgb(23, 96, 61)

    private val arabicTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    private fun makePaint(
        size: Float,
        color: Int = colorText,
        bold: Boolean = false
    ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = size
        this.typeface = if (bold) Typeface.create(arabicTypeface, Typeface.BOLD) else arabicTypeface
    }

    private fun buildRtlLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        val safeWidth = width.coerceAtLeast(10)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(align)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(2f, 1.05f)
            .setIncludePad(false)
            .build()
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        paint: TextPaint,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        val layout = buildRtlLayout(text, paint, width.toInt(), align)
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun measureRtlHeight(
        text: String,
        paint: TextPaint,
        width: Float,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float = buildRtlLayout(text, paint, width.toInt(), align).height.toFloat()

    private class PageBuilder(
        val pdf: PdfDocument,
        private val pageWidth: Int,
        private val pageHeight: Int,
        private val topMargin: Float,
        private val bottomLimit: Float,
        private val drawHeader: (Canvas, Int) -> Float
    ) {
        val pages = mutableListOf<PdfDocument.Page>()
        var pageNumber = 0
        lateinit var canvas: Canvas
        var y: Float = topMargin

        init {
            newPage()
        }

        fun newPage() {
            if (pages.isNotEmpty()) {
                pdf.finishPage(pages.last())
            }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = pdf.startPage(info)
            pages.add(page)
            canvas = page.canvas
            y = drawHeader(canvas, pageNumber)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > bottomLimit) {
                newPage()
            }
        }

        fun finishCurrent() {
            if (pages.isNotEmpty()) {
                pdf.finishPage(pages.last())
            }
        }
    }

    private suspend fun loadPrefs(): BackupPreferences =
        runCatching { BackupSettingsStore(context).getCurrent() }.getOrDefault(BackupPreferences())

    private fun drawTopBanner(
        canvas: Canvas,
        store: StoreSettings,
        title: String,
        subtitle: String,
        pageNumber: Int,
        prefs: BackupPreferences = BackupPreferences()
    ): Float {
        val bannerHeight = if (pageNumber == 1) 74f else 42f
        val rect = RectF(marginH, topMargin, pageWidth - marginH, topMargin + bannerHeight)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimary }
        canvas.drawRoundRect(rect, 10f, 10f, bgPaint)

        if (pageNumber == 1) {
            val titlePaint = makePaint(15f, Color.WHITE, bold = true)
            val subPaint = makePaint(9.5f, Color.rgb(218, 240, 228))
            val storePaint = makePaint(11.5f, Color.rgb(254, 243, 199), bold = true)

            drawRtlText(canvas, title, marginH + 14f, topMargin + 12f, contentWidth - 28f, titlePaint)
            drawRtlText(canvas, subtitle, marginH + 14f, topMargin + 38f, contentWidth - 28f, subPaint)

            val storeLabel = buildString {
                append(store.storeName)
                if (prefs.pdfShowPhoneAddress) {
                    if (store.phone.isNotBlank()) append("  •  ${store.phone}")
                    if (prefs.storeAddress.isNotBlank()) append("  •  ${prefs.storeAddress}")
                }
            }
            drawRtlText(
                canvas,
                storeLabel,
                marginH + 14f,
                topMargin + 53f,
                contentWidth - 28f,
                storePaint
            )
        } else {
            val paint = makePaint(10.5f, Color.WHITE, bold = true)
            drawRtlText(
                canvas,
                "$title — ${store.storeName} (صفحة $pageNumber)",
                marginH + 14f,
                topMargin + 13f,
                contentWidth - 28f,
                paint
            )
        }

        // Page footer
        val footerLinePaint = Paint().apply {
            color = colorBorder
            strokeWidth = 0.8f
        }
        canvas.drawLine(marginH, pageHeight - 32f, pageWidth - marginH, pageHeight - 32f, footerLinePaint)
        val footPaint = makePaint(8f, colorMuted)
        val nowStr = SimpleDateFormat("yyyy/MM/dd  hh:mm a", Locale("ar")).format(Date())
        drawRtlText(
            canvas,
            "تطبيق كاشير بلس للدواجن  •  تم الإصدار: $nowStr  •  صفحة $pageNumber",
            marginH,
            pageHeight - 25f,
            contentWidth,
            footPaint,
            Layout.Alignment.ALIGN_CENTER
        )

        return topMargin + bannerHeight + 12f
    }

    private fun drawSectionHeader(pb: PageBuilder, title: String) {
        pb.ensureSpace(28f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimaryLight }
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorPrimary }
        val rect = RectF(marginH, pb.y, pageWidth - marginH, pb.y + 22f)
        pb.canvas.drawRoundRect(rect, 5f, 5f, bg)
        pb.canvas.drawRoundRect(RectF(pageWidth - marginH - 5f, pb.y, pageWidth - marginH, pb.y + 22f), 2f, 2f, bar)
        val paint = makePaint(10f, colorPrimary, bold = true)
        drawRtlText(pb.canvas, title, marginH + 10f, pb.y + 4f, contentWidth - 22f, paint)
        pb.y += 28f
    }

    private fun drawKpiRow(pb: PageBuilder, cards: List<Triple<String, String, Int>>) {
        if (cards.isEmpty()) return
        pb.ensureSpace(50f)
        val gap = 8f
        val cardW = (contentWidth - gap * (cards.size - 1)) / cards.size
        val cardH = 44f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorBorder
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        // RTL ordering: first item on the right
        cards.forEachIndexed { idx, (label, value, accentColor) ->
            val left = (pageWidth - marginH) - (idx + 1) * cardW - idx * gap
            val rect = RectF(left, pb.y, left + cardW, pb.y + cardH)
            pb.canvas.drawRoundRect(rect, 6f, 6f, bgPaint)
            pb.canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
            val topBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            pb.canvas.drawRoundRect(RectF(left, pb.y, left + cardW, pb.y + 3.5f), 2f, 2f, topBar)

            drawRtlText(
                pb.canvas,
                label,
                left + 6f,
                pb.y + 8f,
                cardW - 12f,
                makePaint(7.8f, colorMuted),
                Layout.Alignment.ALIGN_CENTER
            )
            drawRtlText(
                pb.canvas,
                value,
                left + 6f,
                pb.y + 22f,
                cardW - 12f,
                makePaint(9.8f, accentColor, bold = true),
                Layout.Alignment.ALIGN_CENTER
            )
        }
        pb.y += cardH + 10f
    }

    /**
     * Draw an RTL table where column index 0 is on the RIGHT side.
     * weights should sum to ~1f.
     */
    private fun drawRtlTable(
        pb: PageBuilder,
        headers: List<String>,
        weights: List<Float>,
        rows: List<List<String>>,
        rowTextColor: ((Int, List<String>) -> Int)? = null,
        fontSize: Float = 8.0f
    ) {
        if (rows.isEmpty()) {
            pb.ensureSpace(22f)
            drawRtlText(
                pb.canvas,
                "لا توجد سجلات لعرضها.",
                marginH + 6f,
                pb.y + 4f,
                contentWidth - 12f,
                makePaint(8.5f, colorMuted),
                Layout.Alignment.ALIGN_CENTER
            )
            pb.y += 22f
            return
        }

        val totalW = weights.sum()
        val colWidths = weights.map { (it / totalW) * contentWidth }

        fun drawHeaderRow() {
            val hPaint = makePaint(fontSize, Color.WHITE, bold = true)
            val maxH = headers.mapIndexed { i, h ->
                measureRtlHeight(h, hPaint, colWidths[i] - 8f, Layout.Alignment.ALIGN_CENTER)
            }.maxOrNull() ?: 14f
            val rowH = (maxH + 10f).coerceAtLeast(22f)
            pb.ensureSpace(rowH + 6f)

            val bg = Paint().apply { color = colorHeaderBg }
            pb.canvas.drawRect(marginH, pb.y, pageWidth - marginH, pb.y + rowH, bg)
            var rightEdge = pageWidth - marginH
            headers.forEachIndexed { i, h ->
                val w = colWidths[i]
                val left = rightEdge - w
                drawRtlText(pb.canvas, h, left + 4f, pb.y + 5f, w - 8f, hPaint, Layout.Alignment.ALIGN_CENTER)
                rightEdge = left
            }
            pb.y += rowH
        }

        drawHeaderRow()

        val borderPaint = Paint().apply {
            color = colorBorder
            strokeWidth = 0.6f
            style = Paint.Style.STROKE
        }

        rows.forEachIndexed { rIdx, row ->
            val color = rowTextColor?.invoke(rIdx, row) ?: colorText
            val cPaint = makePaint(fontSize, color)
            val maxH = row.mapIndexed { i, cell ->
                measureRtlHeight(cell, cPaint, colWidths.getOrElse(i) { 40f } - 8f, Layout.Alignment.ALIGN_CENTER)
            }.maxOrNull() ?: 12f
            val rowH = (maxH + 9f).coerceAtLeast(20f)

            if (pb.y + rowH > bottomLimit) {
                pb.newPage()
                drawHeaderRow()
            }

            if (rIdx % 2 == 1) {
                pb.canvas.drawRect(marginH, pb.y, pageWidth - marginH, pb.y + rowH, Paint().apply { this.color = colorZebra })
            }
            pb.canvas.drawRect(marginH, pb.y, pageWidth - marginH, pb.y + rowH, borderPaint)

            var rightEdge = pageWidth - marginH
            row.forEachIndexed { i, cell ->
                val w = colWidths.getOrElse(i) { 40f }
                val left = rightEdge - w
                drawRtlText(pb.canvas, cell, left + 4f, pb.y + 4.5f, w - 8f, cPaint, Layout.Alignment.ALIGN_CENTER)
                if (i < row.lastIndex) {
                    pb.canvas.drawLine(left, pb.y, left, pb.y + rowH, borderPaint)
                }
                rightEdge = left
            }
            pb.y += rowH
        }
        pb.y += 10f
    }

    private fun drawKeyValueGrid(pb: PageBuilder, pairs: List<Pair<String, String>>) {
        pb.ensureSpace(22f * ((pairs.size + 1) / 2) + 8f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorZebra }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorBorder
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val rowsCount = (pairs.size + 1) / 2
        val boxH = rowsCount * 22f + 10f
        val rect = RectF(marginH, pb.y, pageWidth - marginH, pb.y + boxH)
        pb.canvas.drawRoundRect(rect, 6f, 6f, bg)
        pb.canvas.drawRoundRect(rect, 6f, 6f, border)

        val colW = contentWidth / 2f
        val labelPaint = makePaint(8.5f, colorMuted, bold = true)
        val valPaint = makePaint(8.8f, colorText)

        pairs.forEachIndexed { idx, (k, v) ->
            val r = idx / 2
            val c = idx % 2 // 0 = right col, 1 = left col
            val cellLeft = if (c == 0) marginH + colW else marginH
            val rowY = pb.y + 6f + r * 22f
            drawRtlText(pb.canvas, "$k:", cellLeft + colW * 0.56f, rowY, colW * 0.40f, labelPaint)
            drawRtlText(pb.canvas, v, cellLeft + 8f, rowY, colW * 0.54f, valPaint)
        }
        pb.y += boxH + 10f
    }

    private fun savePdf(
        pdf: PdfDocument,
        fileName: String,
        embeddedBackupJson: String? = null
    ): File {
        val dir = File(context.cacheDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        // Keep cache tidy (max 25 files)
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(24)?.forEach { it.delete() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, safeName)
        if (embeddedBackupJson.isNullOrBlank()) {
            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
            pdf.close()
        } else {
            val rawOut = ByteArrayOutputStream()
            pdf.writeTo(rawOut)
            pdf.close()
            val finalBytes = appendIncrementalBackupObject(rawOut.toByteArray(), embeddedBackupJson)
            file.writeBytes(finalBytes)
        }
        return file
    }

    /** 1) Single Invoice Receipt PDF */
    suspend fun generateInvoicePdf(invoice: Invoice, store: StoreSettings): File =
        withContext(Dispatchers.IO) {
            val prefs = loadPrefs()
            val pdf = PdfDocument()
            val kind = invoice.invoiceKindEnum()
            val isPurchase = kind == InvoiceKind.PURCHASE
            val title = if (invoice.statusEnum() == InvoiceStatus.VOIDED) {
                "${kind.labelAr} ملغاة — ${invoice.invoiceNumber}"
            } else {
                "${kind.labelAr} — ${invoice.invoiceNumber}"
            }
            val pb = PageBuilder(pdf, pageWidth, pageHeight, topMargin, bottomLimit) { c, pNo ->
                drawTopBanner(
                    c,
                    store,
                    title,
                    "العملية: ${kind.labelAr} (${invoice.saleTypeEnum().labelAr})  •  طريقة الدفع: ${invoice.paymentEnum().labelAr}",
                    pNo,
                    prefs
                )
            }

            val partyLabel = if (isPurchase) "اسم المورد / المزرعة" else "اسم العميل / التاجر"
            val metaPairs = mutableListOf(
                "رقم الفاتورة" to invoice.invoiceNumber,
                "التاريخ والوقت" to formatDateTime(invoice.createdAt),
                partyLabel to invoice.customerName,
                "نوع العملية" to "${kind.labelAr} (${invoice.saleTypeEnum().labelAr})",
                "طريقة الدفع" to invoice.paymentEnum().labelAr,
                "الحالة" to invoice.statusEnum().labelAr
            )
            if (invoice.sellerName.isNotBlank()) {
                metaPairs.add("البائع / المسجل" to invoice.sellerName)
            }
            drawKeyValueGrid(pb, metaPairs)

            drawSectionHeader(pb, "تفاصيل الأصناف والأوزان")
            val headers: List<String>
            val weights: List<Float>
            val rows: List<List<String>>
            if (prefs.pdfShowCrateDetails) {
                headers = listOf("الصنف", "العدد", "أقفاص", "قائم (كجم)", "فارغ (كجم)", "صافي (كجم)", "سعر الكيلو", "الإجمالي")
                weights = listOf(1.9f, 0.7f, 0.65f, 0.9f, 0.85f, 0.95f, 0.95f, 1.15f)
                rows = invoice.items.map { item ->
                    listOf(
                        item.productName,
                        item.birdCount.toString(),
                        item.crateCount.toString(),
                        formatNumber(item.grossWeightKg),
                        formatNumber(item.tareWeightKg),
                        formatNumber(item.netWeightKg),
                        formatNumber(item.pricePerKg),
                        formatMoney(item.lineTotal, store.currency)
                    )
                }
            } else {
                headers = listOf("الصنف", "العدد", "صافي (كجم)", "سعر الكيلو", "الإجمالي")
                weights = listOf(2.4f, 0.9f, 1.2f, 1.2f, 1.4f)
                rows = invoice.items.map { item ->
                    listOf(
                        item.productName,
                        item.birdCount.toString(),
                        formatNumber(item.netWeightKg),
                        formatNumber(item.pricePerKg),
                        formatMoney(item.lineTotal, store.currency)
                    )
                }
            }
            drawRtlTable(pb, headers, weights, rows, fontSize = 8.2f)

            drawKpiRow(
                pb,
                listOf(
                    Triple("إجمالي الطيور", "${invoice.totalBirds} طائر", colorPrimary),
                    Triple("الوزن الصافي", formatWeight(invoice.totalNetKg), colorAmber),
                    Triple("الإجمالي النهائي", formatMoney(invoice.totalAmount, store.currency), colorPrimary),
                    Triple("المدفوع", formatMoney(invoice.paidAmount, store.currency), colorPrimary),
                    Triple(
                        "المتبقي (آجل)",
                        formatMoney(invoice.remainingAmount, store.currency),
                        if (invoice.remainingAmount > 0.0) colorError else colorPrimary
                    )
                )
            )

            if (invoice.customerId.isNotBlank() || invoice.previousDebt != 0.0 || invoice.oldDebtPaid > 0.0) {
                val totalAfter = invoice.totalDebtAfter()
                drawSectionHeader(pb, "ملخص الحساب (الرصيد السابق والحالي)")
                val accountCards = mutableListOf(
                    Triple(
                        "الرصيد السابق",
                        formatBalanceStatus(invoice.previousDebt, store.currency),
                        if (invoice.previousDebt > 0.0) colorError else colorPrimary
                    )
                )
                if (invoice.oldDebtPaid > 0.0) {
                    accountCards.add(
                        Triple(
                            "المسدد من السابق",
                            formatMoney(invoice.oldDebtPaid, store.currency),
                            colorPrimary
                        )
                    )
                    accountCards.add(
                        Triple(
                            "إجمالي المدفوع الآن",
                            formatMoney(invoice.totalCollected(), store.currency),
                            colorPrimary
                        )
                    )
                } else {
                    accountCards.add(
                        Triple(
                            "متبقي الفاتورة الحالية",
                            formatMoney(invoice.remainingAmount, store.currency),
                            if (invoice.remainingAmount > 0.0) colorError else colorPrimary
                        )
                    )
                }
                accountCards.add(
                    Triple(
                        "صافي الحساب بعد الفاتورة",
                        formatBalanceStatus(totalAfter, store.currency),
                        if (totalAfter > 0.0) colorError else colorPrimary
                    )
                )
                drawKpiRow(pb, accountCards)
            }

            if (invoice.discount > 0.0 || (prefs.pdfShowCrateDetails && invoice.totalTareKg > 0.0) || invoice.notes.isNotBlank()) {
                val extra = buildList {
                    if (invoice.discount > 0.0) add("قيمة الخصم" to formatMoney(invoice.discount, store.currency))
                    if (prefs.pdfShowCrateDetails && invoice.totalTareKg > 0.0) add("إجمالي فارغ الأقفاص" to formatWeight(invoice.totalTareKg))
                    if (invoice.notes.isNotBlank()) add("ملاحظات" to invoice.notes)
                }
                drawKeyValueGrid(pb, extra)
            }

            pb.ensureSpace(46f)
            val footerText = buildString {
                append(prefs.invoiceFooter.ifBlank { "شكراً لتعاملكم مع ${store.storeName}." })
                if (prefs.pdfShowSignature) {
                    append("   |   توقيع المستلم: ...........................")
                }
            }
            drawRtlText(
                pb.canvas,
                footerText,
                marginH,
                pb.y + 12f,
                contentWidth,
                makePaint(9f, colorMuted),
                Layout.Alignment.ALIGN_CENTER
            )
            pb.finishCurrent()
            savePdf(pdf, "invoice_${invoice.invoiceNumber}.pdf")
        }

    /** 2) Comprehensive Customer Account Statement PDF (every invoice, every item, every payment) */
    suspend fun generateCustomerStatementPdf(
        customer: Customer,
        allInvoices: List<Invoice>,
        allPayments: List<CustomerPayment>,
        store: StoreSettings
    ): File = withContext(Dispatchers.IO) {
        val custInvoices = allInvoices
            .filter { it.customerId == customer.id }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        val completedInvoices = custInvoices.filter { it.statusEnum() == InvoiceStatus.COMPLETED }
        val custPayments = allPayments
            .filter { it.customerId == customer.id }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }

        val totalInvoiced = completedInvoices.sumOf { it.totalAmount }
        val totalPaidOnInvoices = completedInvoices.sumOf { it.paidAmount }
        val totalPaymentsRecorded = custPayments.sumOf { it.amount }
        val totalPaidAll = totalPaidOnInvoices + totalPaymentsRecorded
        val totalDebtFromInvoices = completedInvoices.sumOf { it.remainingAmount } - totalPaymentsRecorded
        val openingOrAdjustment = roundMoney(customer.debtBalance - totalDebtFromInvoices)
        val totalBirdsBought = completedInvoices.sumOf { it.totalBirds }
        val totalNetKgBought = completedInvoices.sumOf { it.totalNetKg }

        val prefs = loadPrefs()
        val pdf = PdfDocument()
        val pb = PageBuilder(pdf, pageWidth, pageHeight, topMargin, bottomLimit) { c, pNo ->
            drawTopBanner(
                c,
                store,
                "كشف حساب تفصيلي — ${customer.name}",
                "التصنيف: ${customer.typeEnum().labelAr}  •  شامل جميع الفواتير والأصناف والدفعات والتحصيلات",
                pNo,
                prefs
            )
        }

        drawKeyValueGrid(
            pb,
            listOf(
                "اسم صاحب الحساب" to customer.name,
                "رقم الهاتف / واتساب" to customer.phone.ifBlank { "غير مسجل" },
                "نوع الحساب" to customer.typeEnum().labelAr,
                "عدد الفواتير المكتملة" to "${completedInvoices.size} فاتورة",
                "إجمالي الطيور المشتراة" to "$totalBirdsBought طائر",
                "إجمالي الوزن الصافي" to formatWeight(totalNetKgBought),
                "ملاحظات الحساب" to customer.notes.ifBlank { "—" },
                "حالة الرصيد" to formatBalanceStatus(customer.debtBalance, store.currency)
            )
        )

        drawKpiRow(
            pb,
            listOf(
                Triple("إجمالي الفواتير", formatMoney(totalInvoiced, store.currency), colorPrimary),
                Triple("مدفوع مع الفواتير", formatMoney(totalPaidOnInvoices, store.currency), colorPrimary),
                Triple("سندات التحصيل/الصرف", formatMoney(totalPaymentsRecorded, store.currency), colorAmber),
                Triple(
                    "صافي الرصيد الحالي",
                    formatBalanceStatus(customer.debtBalance, store.currency),
                    if (customer.debtBalance > 0.0) colorError else colorPrimary
                )
            )
        )

        if (kotlin.math.abs(openingOrAdjustment) >= 0.5) {
            drawKeyValueGrid(
                pb,
                listOf(
                    "رصيد افتتاحي / تسوية سابقة" to formatMoney(openingOrAdjustment, store.currency),
                    "إجمالي المدفوع (شامل الدفعات)" to formatMoney(totalPaidAll, store.currency)
                )
            )
        }

        // Section 1: Summary of all customer invoices
        drawSectionHeader(pb, "أولاً: سجل الفواتير الكامل (${custInvoices.size} فاتورة)")
        val invHeaders = listOf("رقم الفاتورة", "التاريخ", "الحالة", "الطيور", "الصافي (كجم)", "الخصم", "الإجمالي", "المدفوع", "المتبقي")
        val invWeights = listOf(1.35f, 1.35f, 0.8f, 0.65f, 0.85f, 0.7f, 1.0f, 0.95f, 0.95f)
        val invRows = custInvoices.map { inv ->
            listOf(
                inv.invoiceNumber,
                formatDateTime(inv.createdAt),
                inv.statusEnum().labelAr,
                inv.totalBirds.toString(),
                formatNumber(inv.totalNetKg),
                if (inv.discount > 0) formatNumber(inv.discount) else "0",
                formatMoney(inv.totalAmount, store.currency),
                formatMoney(inv.paidAmount, store.currency),
                formatMoney(inv.remainingAmount, store.currency)
            )
        }
        drawRtlTable(
            pb,
            invHeaders,
            invWeights,
            invRows,
            rowTextColor = { idx, _ ->
                if (custInvoices[idx].statusEnum() == InvoiceStatus.VOIDED) colorMuted
                else if (custInvoices[idx].remainingAmount > 0.0) colorError
                else colorText
            },
            fontSize = 7.1f
        )

        // Section 2: Detailed line items inside every invoice
        if (custInvoices.isNotEmpty()) {
            drawSectionHeader(pb, "ثانياً: تفاصيل كل صنف ووزن داخل كل فاتورة")
            custInvoices.forEach { inv ->
                pb.ensureSpace(44f)
                val statusTag = if (inv.statusEnum() == InvoiceStatus.VOIDED) " [ملغاة]" else ""
                val headerText = "فاتورة ${inv.invoiceNumber}$statusTag — ${formatDateTime(inv.createdAt)} — الإجمالي: ${formatMoney(inv.totalAmount, store.currency)} | المدفوع: ${formatMoney(inv.paidAmount, store.currency)} | المتبقي: ${formatMoney(inv.remainingAmount, store.currency)}"
                val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (inv.statusEnum() == InvoiceStatus.VOIDED) colorErrorBg else colorAmberBg
                }
                val hPaint = makePaint(7.8f, if (inv.statusEnum() == InvoiceStatus.VOIDED) colorError else colorAmber, bold = true)
                val th = measureRtlHeight(headerText, hPaint, contentWidth - 14f) + 10f
                pb.canvas.drawRoundRect(RectF(marginH, pb.y, pageWidth - marginH, pb.y + th), 4f, 4f, boxPaint)
                drawRtlText(pb.canvas, headerText, marginH + 7f, pb.y + 5f, contentWidth - 14f, hPaint)
                pb.y += th + 2f

                val itemHeaders = listOf("الصنف", "العدد", "أقفاص", "قائم", "فارغ", "صافي (كجم)", "السعر/كجم", "المبلغ")
                val itemWeights = listOf(1.9f, 0.7f, 0.65f, 0.8f, 0.8f, 0.9f, 0.9f, 1.15f)
                val itemRows = inv.items.map { item ->
                    listOf(
                        item.productName,
                        item.birdCount.toString(),
                        item.crateCount.toString(),
                        formatNumber(item.grossWeightKg),
                        formatNumber(item.tareWeightKg),
                        formatNumber(item.netWeightKg),
                        formatNumber(item.pricePerKg),
                        formatMoney(item.lineTotal, store.currency)
                    )
                }
                drawRtlTable(pb, itemHeaders, itemWeights, itemRows, fontSize = 7.3f)
            }
        }

        // Section 3: Recorded Payments / Collections
        drawSectionHeader(pb, "ثالثاً: سجل الدفعات والتحصيلات (${custPayments.size} دفعة)")
        val payHeaders = listOf("التاريخ", "طريقة الدفع", "المبلغ المحصل", "ملاحظات")
        val payWeights = listOf(1.5f, 1.0f, 1.2f, 2.2f)
        val payRows = custPayments.map { p ->
            listOf(
                formatDateTime(p.createdAt),
                p.paymentEnum().labelAr,
                formatMoney(p.amount, store.currency),
                p.notes.ifBlank { "—" }
            )
        }
        drawRtlTable(pb, payHeaders, payWeights, payRows, fontSize = 7.8f)

        // Closing balance box
        pb.ensureSpace(58f)
        val finalBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (customer.debtBalance > 0.0) colorErrorBg else colorPrimaryLight
        }
        val finalBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (customer.debtBalance > 0.0) colorError else colorPrimary
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val finalRect = RectF(marginH, pb.y, pageWidth - marginH, pb.y + 42f)
        pb.canvas.drawRoundRect(finalRect, 8f, 8f, finalBg)
        pb.canvas.drawRoundRect(finalRect, 8f, 8f, finalBorder)
        val finalText = when {
            customer.debtBalance > 0.01 ->
                "صافي الرصيد المستحق على الحساب (عليه لنا): ${formatMoney(customer.debtBalance, store.currency)}"
            customer.debtBalance < -0.01 ->
                "صافي الرصيد المستحق للمورد (له عندنا): ${formatMoney(kotlin.math.abs(customer.debtBalance), store.currency)}"
            else ->
                "الحساب خالص بالكامل — لا توجد أي مديونية مستحقة."
        }
        drawRtlText(
            pb.canvas,
            finalText,
            marginH + 12f,
            pb.y + 13f,
            contentWidth - 24f,
            makePaint(11f, if (customer.debtBalance > 0.0) colorError else colorPrimary, bold = true),
            Layout.Alignment.ALIGN_CENTER
        )
        pb.y += 50f

        if (prefs.pdfShowSignature) {
            pb.ensureSpace(32f)
            drawRtlText(
                pb.canvas,
                "توقيع المحاسب / البائع: ......................     توقيع العميل بالمطابقة: ......................",
                marginH,
                pb.y + 6f,
                contentWidth,
                makePaint(8.8f, colorMuted),
                Layout.Alignment.ALIGN_CENTER
            )
        }

        pb.finishCurrent()
        val stamp = formatFileStamp()
        val safeCust = customer.name.replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(20).ifBlank { "customer" }
        savePdf(pdf, "statement_${safeCust}_$stamp.pdf")
    }

    /** 3) Filtered Sales/Expenses Report PDF */
    suspend fun generateReportPdf(
        store: StoreSettings,
        periodLabel: String,
        invoices: List<Invoice>,
        expenses: List<Expense>
    ): File = withContext(Dispatchers.IO) {
        val completedSales = invoices.filter {
            it.statusEnum() == InvoiceStatus.COMPLETED && it.invoiceKindEnum() == InvoiceKind.SALE
        }
        val completedPurchases = invoices.filter {
            it.statusEnum() == InvoiceStatus.COMPLETED && it.invoiceKindEnum() == InvoiceKind.PURCHASE
        }
        val totalRev = completedSales.sumOf { it.totalAmount }
        val totalPurchasesVal = completedPurchases.sumOf { it.totalAmount }
        val wholesaleRev = completedSales.filter { it.saleTypeEnum() == SaleType.WHOLESALE }.sumOf { it.totalAmount }
        val retailRev = completedSales.filter { it.saleTypeEnum() == SaleType.RETAIL }.sumOf { it.totalAmount }
        val totalKg = completedSales.sumOf { it.totalNetKg }
        val grossProfit = completedSales.sumOf { it.estimatedProfit() }
        val totalExp = expenses.sumOf { it.amount }
        val netProfit = grossProfit - totalExp

        val pdf = PdfDocument()
        val pb = PageBuilder(pdf, pageWidth, pageHeight, topMargin, bottomLimit) { c, pNo ->
            drawTopBanner(c, store, "تقرير المبيعات والمشتريات والأرباح — $periodLabel", "تحليل فواتير البيع والشراء والمصروفات والنافق", pNo)
        }

        drawKpiRow(
            pb,
            listOf(
                Triple("إجمالي المبيعات", formatMoney(totalRev, store.currency), colorPrimary),
                Triple("إجمالي المشتريات", formatMoney(totalPurchasesVal, store.currency), colorAmber),
                Triple("صافي الربح", formatMoney(netProfit, store.currency), if (netProfit >= 0) colorPrimary else colorError),
                Triple("المصروفات والنافق", formatMoney(totalExp, store.currency), colorError)
            )
        )
        drawKeyValueGrid(
            pb,
            listOf(
                "مبيعات الجملة" to formatMoney(wholesaleRev, store.currency),
                "مبيعات القطاعي" to formatMoney(retailRev, store.currency),
                "الوزن الصافي المباع" to formatWeight(totalKg),
                "فواتير البيع / الشراء" to "${completedSales.size} بيع • ${completedPurchases.size} شراء"
            )
        )

        drawSectionHeader(pb, "قائمة الفواتير (${invoices.size})")
        drawRtlTable(
            pb,
            listOf("رقم الفاتورة", "التاريخ", "الطرف", "العملية", "الطيور", "صافي كجم", "الإجمالي", "المدفوع", "الآجل", "البائع/الحالة"),
            listOf(1.2f, 1.2f, 1.25f, 0.8f, 0.55f, 0.75f, 0.9f, 0.85f, 0.8f, 0.95f),
            invoices.map { inv ->
                val sellerOrStatus = if (inv.statusEnum() == InvoiceStatus.VOIDED) "ملغاة"
                else inv.sellerName.ifBlank { inv.statusEnum().labelAr }
                listOf(
                    inv.invoiceNumber,
                    formatDateTime(inv.createdAt),
                    inv.customerName,
                    "${inv.invoiceKindEnum().badgeAr} (${inv.saleTypeEnum().labelAr})",
                    inv.totalBirds.toString(),
                    formatNumber(inv.totalNetKg),
                    formatNumber(inv.totalAmount),
                    formatNumber(inv.paidAmount),
                    formatNumber(inv.remainingAmount),
                    sellerOrStatus
                )
            },
            fontSize = 6.8f
        )

        drawSectionHeader(pb, "المصروفات والنافق (${expenses.size})")
        drawRtlTable(
            pb,
            listOf("التاريخ", "البيان", "التصنيف", "الطيور/الوزن", "المبلغ", "ملاحظات"),
            listOf(1.3f, 1.5f, 0.95f, 1.0f, 1.0f, 1.3f),
            expenses.map { e ->
                listOf(
                    formatDateTime(e.createdAt),
                    e.title,
                    e.categoryEnum().labelAr,
                    if (e.mortalityBirds > 0) "${e.mortalityBirds} / ${formatNumber(e.mortalityKg)} كجم" else "—",
                    formatMoney(e.amount, store.currency),
                    e.notes.ifBlank { "—" }
                )
            },
            fontSize = 7.4f
        )

        pb.finishCurrent()
        savePdf(pdf, "report_${formatFileStamp()}.pdf")
    }

    /** 4) Inventory & Price Sheet PDF */
    suspend fun generateInventoryPdf(
        store: StoreSettings,
        products: List<PoultryProduct>
    ): File = withContext(Dispatchers.IO) {
        val totalBirds = products.sumOf { it.stockBirds }
        val totalKg = products.sumOf { it.stockKg }
        val lowCount = products.count { it.stockBirds <= it.lowStockBirds }

        val pdf = PdfDocument()
        val pb = PageBuilder(pdf, pageWidth, pageHeight, topMargin, bottomLimit) { c, pNo ->
            drawTopBanner(c, store, "جرد المخزون وقائمة أسعار اليوم", "تفاصيل الأصناف والكميات وأسعار الجملة والقطاعي والتكلفة", pNo)
        }

        drawKpiRow(
            pb,
            listOf(
                Triple("عدد الأصناف", "${products.size} صنف", colorPrimary),
                Triple("إجمالي الطيور", "$totalBirds طائر", colorPrimary),
                Triple("الوزن التقديري", formatWeight(totalKg), colorAmber),
                Triple("أصناف منخفضة", "$lowCount صنف", if (lowCount > 0) colorError else colorPrimary)
            )
        )

        drawSectionHeader(pb, "جدول الأصناف والأسعار والمخزون")
        drawRtlTable(
            pb,
            listOf("الصنف", "التصنيف", "قطاعي", "جملة", "التكلفة", "عدد الطيور", "الوزن (كجم)", "الحالة"),
            listOf(1.6f, 0.9f, 0.85f, 0.85f, 0.85f, 0.8f, 0.9f, 0.95f),
            products.map { p ->
                listOf(
                    p.name,
                    p.categoryEnum().labelAr,
                    formatMoney(p.retailPricePerKg, store.currency),
                    formatMoney(p.wholesalePricePerKg, store.currency),
                    formatMoney(p.costPerKg, store.currency),
                    p.stockBirds.toString(),
                    formatNumber(p.stockKg),
                    if (p.stockBirds <= p.lowStockBirds) "منخفض" else "متوفر"
                )
            },
            rowTextColor = { idx, _ ->
                if (products[idx].stockBirds <= products[idx].lowStockBirds) colorError else colorText
            },
            fontSize = 7.7f
        )

        pb.finishCurrent()
        savePdf(pdf, "inventory_${formatFileStamp()}.pdf")
    }

    /** 5) Complete System Backup PDF (everything in one PDF file) */
    suspend fun generateFullBackupPdf(
        store: StoreSettings,
        products: List<PoultryProduct>,
        customers: List<Customer>,
        invoices: List<Invoice>,
        expenses: List<Expense>,
        payments: List<CustomerPayment>,
        triggerEvent: String,
        fileName: String = "cashier_backup_${formatFileStamp()}.pdf",
        embeddedBackupJson: String? = null
    ): File = withContext(Dispatchers.IO) {
        val completedSales = invoices.filter {
            it.statusEnum() == InvoiceStatus.COMPLETED && it.invoiceKindEnum() == InvoiceKind.SALE
        }
        val totalSales = completedSales.sumOf { it.totalAmount }
        val totalDebt = customers.filter { it.debtBalance > 0.0 }.sumOf { it.debtBalance }
        val totalExp = expenses.sumOf { it.amount }
        val totalProfit = completedSales.sumOf { it.estimatedProfit() } - totalExp

        val pdf = PdfDocument()
        val pb = PageBuilder(pdf, pageWidth, pageHeight, topMargin, bottomLimit) { c, pNo ->
            drawTopBanner(c, store, "نسخة احتياطية شاملة PDF", "الحدث: $triggerEvent  •  شاملة الأصناف والحسابات والفواتير والتحصيلات والمصروفات", pNo)
        }

        drawKpiRow(
            pb,
            listOf(
                Triple("إجمالي المبيعات", formatMoney(totalSales, store.currency), colorPrimary),
                Triple("صافي الربح التقديري", formatMoney(totalProfit, store.currency), if (totalProfit >= 0) colorPrimary else colorError),
                Triple("آجل عند العملاء", formatMoney(totalDebt, store.currency), if (totalDebt > 0) colorError else colorPrimary),
                Triple("المصروفات والنافق", formatMoney(totalExp, store.currency), colorAmber)
            )
        )

        // Products
        drawSectionHeader(pb, "1) الأصناف والمخزون (${products.size})")
        drawRtlTable(
            pb,
            listOf("الصنف", "التصنيف", "قطاعي", "جملة", "التكلفة", "العدد", "الوزن (كجم)"),
            listOf(1.7f, 0.95f, 0.9f, 0.9f, 0.85f, 0.75f, 0.9f),
            products.map { p ->
                listOf(
                    p.name,
                    p.categoryEnum().labelAr,
                    formatNumber(p.retailPricePerKg),
                    formatNumber(p.wholesalePricePerKg),
                    formatNumber(p.costPerKg),
                    p.stockBirds.toString(),
                    formatNumber(p.stockKg)
                )
            },
            fontSize = 7.4f
        )

        // Customers & Suppliers
        drawSectionHeader(pb, "2) حسابات العملاء والموردين (${customers.size})")
        drawRtlTable(
            pb,
            listOf("الاسم", "الهاتف", "التصنيف", "إجمالي التعاملات", "الرصيد الحالي", "ملاحظات"),
            listOf(1.5f, 1.15f, 0.85f, 1.1f, 1.25f, 1.25f),
            customers.map { c ->
                listOf(
                    c.name,
                    c.phone.ifBlank { "—" },
                    c.typeEnum().labelAr,
                    formatMoney(c.totalPurchases, store.currency),
                    formatBalanceStatus(c.debtBalance, store.currency),
                    c.notes.ifBlank { "—" }
                )
            },
            rowTextColor = { idx, _ -> if (customers[idx].debtBalance > 0.0) colorError else colorText },
            fontSize = 7.4f
        )

        // Invoices
        drawSectionHeader(pb, "3) الفواتير (${invoices.size})")
        drawRtlTable(
            pb,
            listOf("رقم الفاتورة", "التاريخ", "الطرف", "العملية", "الطيور", "صافي كجم", "الإجمالي", "المدفوع", "المتبقي", "الحالة"),
            listOf(1.25f, 1.2f, 1.2f, 0.8f, 0.55f, 0.75f, 0.9f, 0.85f, 0.8f, 0.75f),
            invoices.map { inv ->
                listOf(
                    inv.invoiceNumber,
                    formatDateTime(inv.createdAt),
                    inv.customerName,
                    "${inv.invoiceKindEnum().badgeAr}/${inv.saleTypeEnum().labelAr}",
                    inv.totalBirds.toString(),
                    formatNumber(inv.totalNetKg),
                    formatNumber(inv.totalAmount),
                    formatNumber(inv.paidAmount),
                    formatNumber(inv.remainingAmount),
                    inv.statusEnum().labelAr
                )
            },
            fontSize = 6.8f
        )

        // Payments
        drawSectionHeader(pb, "4) الدفعات والتحصيلات (${payments.size})")
        drawRtlTable(
            pb,
            listOf("التاريخ", "العميل", "طريقة الدفع", "المبلغ المحصل", "ملاحظات"),
            listOf(1.4f, 1.4f, 0.95f, 1.15f, 1.8f),
            payments.map { p ->
                listOf(
                    formatDateTime(p.createdAt),
                    p.customerName,
                    p.paymentEnum().labelAr,
                    formatMoney(p.amount, store.currency),
                    p.notes.ifBlank { "—" }
                )
            },
            fontSize = 7.3f
        )

        // Expenses
        drawSectionHeader(pb, "5) المصروفات والنافق (${expenses.size})")
        drawRtlTable(
            pb,
            listOf("التاريخ", "البيان", "التصنيف", "النافق", "المبلغ", "ملاحظات"),
            listOf(1.35f, 1.5f, 0.95f, 0.95f, 1.0f, 1.35f),
            expenses.map { e ->
                listOf(
                    formatDateTime(e.createdAt),
                    e.title,
                    e.categoryEnum().labelAr,
                    if (e.mortalityBirds > 0) "${e.mortalityBirds} / ${formatNumber(e.mortalityKg)}ك" else "—",
                    formatMoney(e.amount, store.currency),
                    e.notes.ifBlank { "—" }
                )
            },
            fontSize = 7.3f
        )

        pb.finishCurrent()
        savePdf(pdf, fileName, embeddedBackupJson)
    }

    /** Send any generated PDF file straight to Android's native Print / Save-as-PDF dialog */
    fun printPdfFile(activityContext: Context, pdfFile: File, jobName: String): Boolean {
        return try {
            val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return false
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(pdfFile.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    try {
                        FileInputStream(pdfFile).use { input ->
                            FileOutputStream(destination.fileDescriptor).use { output ->
                                val buf = ByteArray(8192)
                                var len: Int
                                while (input.read(buf).also { len = it } > 0) {
                                    if (cancellationSignal?.isCanceled == true) {
                                        callback.onWriteCancelled()
                                        return
                                    }
                                    output.write(buf, 0, len)
                                }
                            }
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    }
                }
            }
            printManager.print(
                jobName,
                adapter,
                PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                    .build()
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val PDF_BACKUP_MARKER = "CASHIER_BACKUP_V1:"

        internal fun appendIncrementalBackupObject(pdfBytes: ByteArray, backupJson: String): ByteArray {
            val tailLen = minOf(pdfBytes.size, 4096)
            val tailText = String(pdfBytes, pdfBytes.size - tailLen, tailLen, Charsets.ISO_8859_1)

            val startXrefMatch = Regex("startxref\\s+(\\d+)\\s+%%EOF").findAll(tailText).lastOrNull()
                ?: return pdfBytes
            val prevXrefOffset = startXrefMatch.groupValues[1].toLongOrNull() ?: return pdfBytes

            val sizeMatch = Regex("/Size\\s+(\\d+)").findAll(tailText).lastOrNull()
                ?: return pdfBytes
            val prevSize = sizeMatch.groupValues[1].toIntOrNull()?.takeIf { it > 1 } ?: return pdfBytes

            val rootMatch = Regex("/Root\\s+(\\d+\\s+\\d+\\s+R)").findAll(tailText).lastOrNull()
                ?: return pdfBytes
            val rootRef = rootMatch.groupValues[1]

            val payloadBytes = (PDF_BACKUP_MARKER + backupJson).toByteArray(Charsets.UTF_8)
            val objOffset = pdfBytes.size

            val out = ByteArrayOutputStream(pdfBytes.size + payloadBytes.size + 256)
            out.write(pdfBytes)
            if (pdfBytes.isNotEmpty() && pdfBytes.last() != '\n'.code.toByte()) {
                out.write('\n'.code)
            }

            val objStart = out.size()
            val objHeader = "$prevSize 0 obj\n<< /Type /EmbeddedFile /Subtype /application#2Fjson /Length ${payloadBytes.size} >>\nstream\n"
            out.write(objHeader.toByteArray(Charsets.ISO_8859_1))
            out.write(payloadBytes)
            out.write("\nendstream\nendobj\n".toByteArray(Charsets.ISO_8859_1))

            val xrefOffset = out.size()
            val offsetPadded = objStart.toString().padStart(10, '0')
            val trailer = buildString {
                append("xref\n")
                append("0 1\n")
                append("0000000000 65535 f \n")
                append("$prevSize 1\n")
                append("$offsetPadded 00000 n \n")
                append("trailer\n")
                append("<< /Size ${prevSize + 1} /Root $rootRef /Prev $prevXrefOffset >>\n")
                append("startxref\n")
                append("$xrefOffset\n")
                append("%%EOF\n")
            }
            out.write(trailer.toByteArray(Charsets.ISO_8859_1))
            val result = out.toByteArray()
            return if (objOffset >= 0) result else pdfBytes
        }

        fun isPdfHeader(bytes: ByteArray): Boolean =
            bytes.size >= 4 &&
                bytes[0] == '%'.code.toByte() &&
                bytes[1] == 'P'.code.toByte() &&
                bytes[2] == 'D'.code.toByte() &&
                bytes[3] == 'F'.code.toByte()

        fun parseBackupPdfToJson(bytes: ByteArray): Result<String> = runCatching {
            if (!isPdfHeader(bytes)) {
                throw IllegalArgumentException("الملف المحدد ليس ملف PDF صالحاً.")
            }
            val markerBytes = PDF_BACKUP_MARKER.toByteArray(Charsets.UTF_8)
            val markerIdx = indexOfSubarray(bytes, markerBytes)
            if (markerIdx < 0) {
                throw IllegalArgumentException(
                    "ملف PDF هذا للطباعة والعرض فقط ولا يحتوي على بيانات استعادة. صدّر نسخة PDF جديدة من التطبيق أو اختر ملف Excel / JSON."
                )
            }
            val jsonStart = markerIdx + markerBytes.size
            val endStreamMarkers = listOf(
                "\nendstream".toByteArray(Charsets.ISO_8859_1),
                "\r\nendstream".toByteArray(Charsets.ISO_8859_1),
                "endstream".toByteArray(Charsets.ISO_8859_1)
            )
            var jsonEnd = -1
            for (endMarker in endStreamMarkers) {
                val found = indexOfSubarray(bytes, endMarker, jsonStart)
                if (found > jsonStart) {
                    jsonEnd = found
                    break
                }
            }
            if (jsonEnd <= jsonStart) {
                throw IllegalArgumentException("تعذر قراءة بيانات النسخة الاحتياطية من ملف PDF.")
            }
            val jsonText = String(bytes, jsonStart, jsonEnd - jsonStart, Charsets.UTF_8).trim()
            JSONObject(jsonText) // validate JSON structure
            jsonText
        }

        private fun indexOfSubarray(haystack: ByteArray, needle: ByteArray, fromIndex: Int = 0): Int {
            if (needle.isEmpty() || haystack.size < needle.size) return -1
            val limit = haystack.size - needle.size
            var i = fromIndex.coerceAtLeast(0)
            while (i <= limit) {
                var matched = true
                for (j in needle.indices) {
                    if (haystack[i + j] != needle[j]) {
                        matched = false
                        break
                    }
                }
                if (matched) return i
                i++
            }
            return -1
        }
    }
}
