package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private val DUE_DATE_REGEX = Regex("موعد التحصيل:\\s*(\\d{4})[-/](\\d{2})[-/](\\d{2})")
private val DUE_DATE_LINE_REGEX = Regex("\\s*\\|?\\s*موعد التحصيل:\\s*\\d{4}[-/]\\d{2}[-/]\\d{2}")

enum class OverdueStatus(val label: String) {
    OVERDUE("متأخر"),
    DUE_SOON("قريب الاستحقاق"),
    UPCOMING("غير مستحق بعد"),
    CLEAR("خالص")
}

data class CustomerOverdueInfo(
    val customer: Customer,
    val status: OverdueStatus,
    val daysOverdue: Int,
    val daysUntilDue: Int,
    val dueDateMs: Long,
    val hasExplicitDueDate: Boolean,
    val lastPaymentMs: Long
)

private val dueDateIsoFormat = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
private val dueDateDisplayFormat = ThreadLocal.withInitial { SimpleDateFormat("yyyy/MM/dd", Locale.US) }
private val dueDateArabicFormat = ThreadLocal.withInitial { SimpleDateFormat("EEEE dd/MM/yyyy", Locale("ar")) }

fun startOfDayMs(timeMs: Long, cal: Calendar = Calendar.getInstance()): Long {
    cal.timeInMillis = timeMs
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

fun addDaysFromTodayStartMs(days: Int): Long {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, days)
    }
    return cal.timeInMillis
}

fun formatDueDateIso(timeMs: Long): String =
    dueDateIsoFormat.get()!!.format(Date(timeMs))

fun formatDueDateDisplay(timeMs: Long): String =
    dueDateDisplayFormat.get()!!.format(Date(timeMs))

fun formatDueDateArabic(timeMs: Long): String =
    dueDateArabicFormat.get()!!.format(Date(timeMs))

fun extractDueDateMs(notes: String, cal: Calendar = Calendar.getInstance()): Long? {
    if (!notes.contains("موعد التحصيل")) return null
    val match = DUE_DATE_REGEX.find(notes) ?: return null
    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = (match.groupValues[2].toIntOrNull() ?: return null) - 1
    val day = match.groupValues[3].toIntOrNull() ?: return null
    return runCatching {
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month)
        cal.set(Calendar.DAY_OF_MONTH, day)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }.getOrNull()
}

fun appendDueDateNote(baseNotes: String, dueDateMs: Long?): String {
    val cleaned = baseNotes.replace(DUE_DATE_LINE_REGEX, "").trim()
    if (dueDateMs == null) return cleaned.take(300)
    val tag = "موعد التحصيل: ${formatDueDateIso(dueDateMs)}"
    val combined = if (cleaned.isBlank()) tag else "$cleaned | $tag"
    return combined.take(300)
}

fun computeOverdueReminders(
    customers: List<Customer>,
    invoices: List<Invoice>,
    payments: List<CustomerPayment>,
    graceDays: Int,
    nowMs: Long = System.currentTimeMillis()
): List<CustomerOverdueInfo> {
    val cal = Calendar.getInstance()
    val todayStart = startOfDayMs(nowMs, cal)
    val safeGraceDays = graceDays.coerceIn(1, 365)
    val graceMillis = TimeUnit.DAYS.toMillis(safeGraceDays.toLong())

    val debtors = customers.filter { it.debtBalance > 0.0 }
    if (debtors.isEmpty()) return emptyList()

    val debtorIds = HashSet<String>(debtors.size * 2)
    for (c in debtors) {
        if (c.id.isNotBlank()) debtorIds.add(c.id)
    }

    val unpaidByCust = HashMap<String, MutableList<Invoice>>(debtorIds.size)
    for (inv in invoices) {
        if (inv.customerId.isNotBlank() &&
            inv.customerId in debtorIds &&
            inv.remainingAmount > 0.0 &&
            inv.statusEnum() == InvoiceStatus.COMPLETED &&
            inv.invoiceKindEnum() == InvoiceKind.SALE
        ) {
            unpaidByCust.getOrPut(inv.customerId) { mutableListOf() }.add(inv)
        }
    }

    val lastPaymentByCust = HashMap<String, Long>(debtorIds.size)
    for (p in payments) {
        val cid = p.customerId
        if (cid.isNotBlank() && cid in debtorIds) {
            val ms = p.createdAt?.seconds?.times(1000L) ?: 0L
            val prev = lastPaymentByCust[cid] ?: 0L
            if (ms > prev) lastPaymentByCust[cid] = ms
        }
    }

    return debtors
        .map { cust ->
            val unpaidInvs = unpaidByCust[cust.id]
            val lastPayMs = lastPaymentByCust[cust.id] ?: 0L

            var minExplicitDue = Long.MAX_VALUE
            var oldestInvMs = Long.MAX_VALUE
            if (!unpaidInvs.isNullOrEmpty()) {
                for (inv in unpaidInvs) {
                    val explicit = extractDueDateMs(inv.notes, cal)
                    if (explicit != null && explicit < minExplicitDue) {
                        minExplicitDue = explicit
                    }
                    val invMs = inv.createdAt?.seconds?.times(1000L) ?: todayStart
                    if (invMs < oldestInvMs) {
                        oldestInvMs = invMs
                    }
                }
            }

            val hasExplicit = minExplicitDue != Long.MAX_VALUE
            val dueMs = when {
                hasExplicit -> minExplicitDue
                !unpaidInvs.isNullOrEmpty() -> {
                    val baseMs = if (lastPayMs > oldestInvMs) lastPayMs else oldestInvMs
                    startOfDayMs(baseMs, cal) + graceMillis
                }
                else -> {
                    val refMs = when {
                        lastPayMs > 0L -> lastPayMs
                        cust.createdAt != null -> cust.createdAt.seconds * 1000L
                        else -> todayStart
                    }
                    startOfDayMs(refMs, cal) + graceMillis
                }
            }

            val diffDays = TimeUnit.MILLISECONDS.toDays(startOfDayMs(dueMs, cal) - todayStart).toInt()
            val status = when {
                diffDays < 0 -> OverdueStatus.OVERDUE
                diffDays <= 2 -> OverdueStatus.DUE_SOON
                else -> OverdueStatus.UPCOMING
            }

            CustomerOverdueInfo(
                customer = cust,
                status = status,
                daysOverdue = if (diffDays < 0) -diffDays else 0,
                daysUntilDue = if (diffDays >= 0) diffDays else 0,
                dueDateMs = dueMs,
                hasExplicitDueDate = hasExplicit,
                lastPaymentMs = lastPayMs
            )
        }
        .sortedWith(
            compareBy<CustomerOverdueInfo> {
                when (it.status) {
                    OverdueStatus.OVERDUE -> 0
                    OverdueStatus.DUE_SOON -> 1
                    OverdueStatus.UPCOMING -> 2
                    OverdueStatus.CLEAR -> 3
                }
            }
                .thenByDescending { it.daysOverdue }
                .thenBy { it.daysUntilDue }
                .thenByDescending { it.customer.debtBalance }
        )
}

fun buildPaymentReminderWhatsappMessage(
    store: StoreSettings,
    info: CustomerOverdueInfo
): String {
    val statusLine = when (info.status) {
        OverdueStatus.OVERDUE -> "نود تذكيركم بأن موعد سداد المبلغ المتبقي (${formatDueDateDisplay(info.dueDateMs)}) قد مر عليه ${info.daysOverdue} يوم."
        OverdueStatus.DUE_SOON -> if (info.daysUntilDue == 0) {
            "نود تذكيركم بأن اليوم (${formatDueDateDisplay(info.dueDateMs)}) هو موعد تحصيل المبلغ المتبقي."
        } else {
            "نود تذكيركم بأن موعد تحصيل المبلغ المتبقي سيكون بتاريخ ${formatDueDateDisplay(info.dueDateMs)} (خلال ${info.daysUntilDue} يوم)."
        }
        else -> "نود تذكيركم بموعد تحصيل المبلغ المتبقي بتاريخ ${formatDueDateDisplay(info.dueDateMs)}."
    }

    return buildString {
        appendLine("السلام عليكم أستاذ/ ${info.customer.name}، تحية طيبة من *${store.storeName}*.")
        appendLine(statusLine)
        appendLine("💰 الرصيد المتبقي: *${formatMoney(info.customer.debtBalance, store.currency)}*")
        appendLine("شاكرين ومقدرين تعاونكم الدائم معنا.")
        if (store.phone.isNotBlank()) {
            append("📞 للاستفسار: ${store.phone}")
        }
    }
}
