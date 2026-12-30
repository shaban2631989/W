package com.example.data

import com.google.firebase.Timestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
private val SEARCH_SPLIT_REGEX = Regex("\\s+")
private val westernSymbols = DecimalFormatSymbols(Locale.US)
private val moneyFormat = ThreadLocal.withInitial { DecimalFormat("#,##0.##", westernSymbols) }
private val weightFormat = ThreadLocal.withInitial { DecimalFormat("#,##0.###", westernSymbols) }
private val intFormat = ThreadLocal.withInitial { DecimalFormat("#,##0", westernSymbols) }
private val inputNumberFormat = ThreadLocal.withInitial { DecimalFormat("0.###", westernSymbols) }
private val dateTimeFormat = ThreadLocal.withInitial { SimpleDateFormat("yyyy/MM/dd • hh:mm a", Locale("ar")) }
private val summaryDateTimeFormat = ThreadLocal.withInitial { SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale("ar")) }
private val timeShortFormat = ThreadLocal.withInitial { SimpleDateFormat("MM/dd hh:mm a", Locale("ar")) }
private val fileStampFormat = ThreadLocal.withInitial { SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US) }

fun normalizeDigitsToAscii(input: String): String {
    var needsNormalization = false
    for (i in 0 until input.length) {
        val ch = input[i]
        if (ch in '٠'..'٩' || ch in '۰'..'۹' || ch == '٫' || ch == '٬' || ch == ',') {
            needsNormalization = true
            break
        }
    }
    if (!needsNormalization) return input

    val sb = StringBuilder(input.length)
    for (i in 0 until input.length) {
        val ch = input[i]
        when (ch) {
            in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
            in '۰'..'۹' -> sb.append(('0' + (ch - '۰')))
            '٫' -> sb.append('.')
            '٬', ',' -> Unit
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun parseNumberInput(input: String): Double? =
    normalizeDigitsToAscii(input).trim().toDoubleOrNull()

fun parseLongInput(input: String): Long? =
    normalizeDigitsToAscii(input).trim().toLongOrNull()

fun parseIntInput(input: String): Int? =
    normalizeDigitsToAscii(input).trim().toIntOrNull()

fun formatInputNumber(value: Double): String =
    inputNumberFormat.get()!!.format(roundWeight(value))

fun matchesSearch(query: String, vararg fields: String): Boolean {
    val normalizedQuery = normalizeDigitsToAscii(query).trim()
    if (normalizedQuery.isEmpty()) return true
    if (!normalizedQuery.any { it.isWhitespace() }) {
        for (field in fields) {
            if (field.isNotEmpty() && normalizeDigitsToAscii(field).contains(normalizedQuery, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
    val tokens = normalizedQuery.split(SEARCH_SPLIT_REGEX).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return true
    val normalizedFields = Array(fields.size) { idx -> normalizeDigitsToAscii(fields[idx]) }
    return tokens.all { token ->
        normalizedFields.any { field -> field.contains(token, ignoreCase = true) }
    }
}

fun localizeNumber(input: Any?): String {
    val str = input?.toString() ?: return ""
    var firstDigitIdx = -1
    for (i in 0 until str.length) {
        if (str[i] in '0'..'9') {
            firstDigitIdx = i
            break
        }
    }
    if (firstDigitIdx < 0) return str

    val sb = StringBuilder(str.length)
    if (firstDigitIdx > 0) sb.append(str, 0, firstDigitIdx)
    for (i in firstDigitIdx until str.length) {
        val ch = str[i]
        if (ch in '0'..'9') {
            sb.append(ARABIC_DIGITS[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun roundMoney(value: Double): Double = (value * 100.0).roundToLong() / 100.0
fun roundWeight(value: Double): Double = (value * 1000.0).roundToLong() / 1000.0

fun formatMoney(value: Double, currency: String = "ج.م"): String {
    val formattedNum = localizeNumber(moneyFormat.get()!!.format(roundMoney(value)))
    return "$formattedNum $currency"
}

fun formatNumber(value: Double): String = localizeNumber(moneyFormat.get()!!.format(roundMoney(value)))

fun formatWeight(kg: Double): String {
    val formattedNum = localizeNumber(weightFormat.get()!!.format(roundWeight(kg)))
    return "$formattedNum كجم"
}

fun formatInt(value: Long): String = localizeNumber(intFormat.get()!!.format(value))

fun formatDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "الآن"
    return localizeNumber(dateTimeFormat.get()!!.format(date))
}

fun formatTimeShort(millis: Long): String {
    if (millis <= 0L) return "لم يتم بعد"
    return localizeNumber(timeShortFormat.get()!!.format(Date(millis)))
}

fun formatFileStamp(millis: Long = System.currentTimeMillis()): String {
    return fileStampFormat.get()!!.format(Date(millis))
}

fun formatBalanceStatus(debtBalance: Double, currency: String = "ج.م"): String = when {
    debtBalance > 0.01 -> "عليه: ${formatMoney(debtBalance, currency)}"
    debtBalance < -0.01 -> "له عندنا: ${formatMoney(kotlin.math.abs(debtBalance), currency)}"
    else -> "خالص ✓"
}

fun buildInvoiceReceiptText(invoice: Invoice, store: StoreSettings): String {
    val kind = invoice.invoiceKindEnum()
    val partyLabel = if (kind == InvoiceKind.PURCHASE) "المورد" else "العميل"
    val sb = StringBuilder()
    sb.appendLine("🐓 *${store.storeName}*")
    if (store.phone.isNotBlank()) sb.appendLine("📞 ${localizeNumber(store.phone)}")
    sb.appendLine("━━━━━━━━━━━━━━━━")
    sb.appendLine("🧾 *${kind.labelAr}* رقم: ${localizeNumber(invoice.invoiceNumber)}")
    sb.appendLine("📌 النوع: ${invoice.saleTypeEnum().labelAr}")
    sb.appendLine("👤 $partyLabel: ${invoice.customerName}")
    if (invoice.sellerName.isNotBlank()) {
        sb.appendLine("🧑‍💼 البائع: ${invoice.sellerName}")
    }
    sb.appendLine("💳 الدفع: ${invoice.paymentEnum().labelAr}")
    sb.appendLine("🕒 الوقت: ${formatDateTime(invoice.createdAt)}")
    if (invoice.statusEnum() == InvoiceStatus.VOIDED) {
        sb.appendLine("⚠️ *الحالة: فاتورة ملغاة*")
    }
    sb.appendLine("━━━━━━━━━━━━━━━━")
    invoice.items.forEachIndexed { idx, item ->
        sb.appendLine("${localizeNumber(idx + 1)}. *${item.productName}*")
        val details = buildList {
            if (item.birdCount > 0) add("${localizeNumber(item.birdCount)} فرخة")
            if (item.crateCount > 0) {
                add("${localizeNumber(item.crateCount)} قفص")
                add("قائم ${localizeNumber(weightFormat.get()!!.format(item.grossWeightKg))}")
                add("فارغ ${localizeNumber(weightFormat.get()!!.format(item.tareWeightKg))}")
            }
            add("صافي *${localizeNumber(weightFormat.get()!!.format(item.netWeightKg))} كجم*")
        }.joinToString(" | ")
        sb.appendLine("   $details")
        val unitPriceStr = localizeNumber(moneyFormat.get()!!.format(item.pricePerKg))
        val netWtStr = localizeNumber(weightFormat.get()!!.format(item.netWeightKg))
        sb.appendLine("   $unitPriceStr × $netWtStr = *${formatMoney(item.lineTotal, store.currency)}*")
    }
    sb.appendLine("━━━━━━━━━━━━━━━━")
    sb.appendLine("🔢 إجمالي الطيور: ${localizeNumber(invoice.totalBirds)}")
    sb.appendLine("⚖️ إجمالي الصافي: ${formatWeight(invoice.totalNetKg)}")
    if (invoice.discount > 0.0) {
        sb.appendLine("🏷️ الخصم: ${formatMoney(invoice.discount, store.currency)}")
    }
    sb.appendLine("💰 *الإجمالي: ${formatMoney(invoice.totalAmount, store.currency)}*")
    sb.appendLine("✅ المدفوع: ${formatMoney(invoice.paidAmount, store.currency)}")
    if (invoice.remainingAmount > 0.0) {
        sb.appendLine("⏳ *المتبقي (آجل): ${formatMoney(invoice.remainingAmount, store.currency)}*")
    }
    if (invoice.customerId.isNotBlank() || invoice.previousDebt != 0.0 || invoice.oldDebtPaid > 0.0) {
        sb.appendLine("📌 الرصيد السابق: ${formatBalanceStatus(invoice.previousDebt, store.currency)}")
        if (invoice.oldDebtPaid > 0.0) {
            sb.appendLine("💵 المسدد من السابق: ${formatMoney(invoice.oldDebtPaid, store.currency)}")
            sb.appendLine("💰 *إجمالي المدفوع (الفاتورة + السابق): ${formatMoney(invoice.totalCollected(), store.currency)}*")
        }
        sb.appendLine("💳 *صافي الحساب بعد الفاتورة: ${formatBalanceStatus(invoice.totalDebtAfter(), store.currency)}*")
    }
    if (invoice.notes.isNotBlank()) {
        sb.appendLine("📝 ملاحظة: ${invoice.notes}")
    }
    sb.appendLine("━━━━━━━━━━━━━━━━")
    sb.append("نسخة احتياطية تلقائية • تطبيق كاشير بلس")
    return sb.toString()
}

fun buildCustomerStatementText(customer: Customer, store: StoreSettings): String {
    return buildString {
        appendLine("🐓 *${store.storeName}*")
        appendLine("كشف حساب مختصر")
        appendLine("━━━━━━━━━━━━━━━━")
        appendLine("👤 الاسم: ${customer.name}")
        appendLine("🏷️ التصنيف: ${customer.typeEnum().labelAr}")
        appendLine("🛒 إجمالي التعاملات: ${formatMoney(customer.totalPurchases, store.currency)}")
        when {
            customer.debtBalance > 0.01 ->
                appendLine("⏳ *الرصيد المستحق عليه (لنا): ${formatMoney(customer.debtBalance, store.currency)}*")
            customer.debtBalance < -0.01 ->
                appendLine("💼 *الرصيد المستحق له (عندنا): ${formatMoney(kotlin.math.abs(customer.debtBalance), store.currency)}*")
            else ->
                appendLine("✅ الحساب خالص ولا توجد أرصدة معلقة.")
        }
        appendLine("━━━━━━━━━━━━━━━━")
        append("شكراً لتعاملكم معنا.")
    }
}

fun buildFullSummaryText(
    store: StoreSettings,
    productsCount: Int,
    customersCount: Int,
    invoices: List<Invoice>,
    expenses: List<Expense>,
    triggerEvent: String
): String {
    val activeInvoices = invoices.filter { it.statusEnum() == InvoiceStatus.COMPLETED }
    val saleInvoices = activeInvoices.filter { it.invoiceKindEnum() == InvoiceKind.SALE }
    val purchaseInvoices = activeInvoices.filter { it.invoiceKindEnum() == InvoiceKind.PURCHASE }
    val totalSales = saleInvoices.sumOf { it.totalAmount }
    val totalPurchases = purchaseInvoices.sumOf { it.totalAmount }
    val totalWeight = saleInvoices.sumOf { it.totalNetKg }
    val totalExpenses = expenses.sumOf { it.amount }
    return buildString {
        appendLine("🛡️ *نسخة احتياطية شاملة — ${store.storeName}*")
        appendLine("⚡ الحدث: $triggerEvent")
        appendLine("🕒 ${localizeNumber(summaryDateTimeFormat.get()!!.format(Date()))}")
        appendLine("━━━━━━━━━━━━━━━━")
        appendLine("📦 عدد الأصناف: ${localizeNumber(productsCount)}")
        appendLine("👥 التجار والعملاء والموردون: ${localizeNumber(customersCount)}")
        appendLine("🧾 فواتير البيع: ${localizeNumber(saleInvoices.size)} (${formatMoney(totalSales, store.currency)})")
        appendLine("📥 فواتير الشراء: ${localizeNumber(purchaseInvoices.size)} (${formatMoney(totalPurchases, store.currency)})")
        appendLine("⚖️ إجمالي الوزن المباع: ${formatWeight(totalWeight)}")
        appendLine("💸 إجمالي المصروفات/النافق: ${formatMoney(totalExpenses, store.currency)}")
    }
}
