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

fun startOfDayMs(timeMs: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = timeMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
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
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMs))

fun formatDueDateDisplay(timeMs: Long): String =
    SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(timeMs))

fun formatDueDateArabic(timeMs: Long): String =
    SimpleDateFormat("EEEE dd/MM/yyyy", Locale("ar")).format(Date(timeMs))

fun extractDueDateMs(notes: String): Long? {
    val match = DUE_DATE_REGEX.find(notes) ?: return null
    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = (match.groupValues[2].toIntOrNull() ?: return null) - 1
    val day = match.groupValues[3].toIntOrNull() ?: return null
    return runCatching {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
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
    val todayStart = startOfDayMs(nowMs)
    val safeGraceDays = graceDays.coerceIn(1, 365)

    val completedUnpaidByCust = invoices
        .filter {
            it.statusEnum() == InvoiceStatus.COMPLETED &&
                it.invoiceKindEnum() == InvoiceKind.SALE &&
                it.remainingAmount > 0.0 &&
                it.customerId.isNotBlank()
        }
        .groupBy { it.customerId }

    val lastPaymentByCust = payments
        .filter { it.customerId.isNotBlank() }
        .groupBy { it.customerId }
        .mapValues { (_, list) -> list.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L }

    return customers
        .filter { it.debtBalance > 0.0 }
        .map { cust ->
            val unpaidInvs = completedUnpaidByCust[cust.id].orEmpty()
            val explicitDates = unpaidInvs.mapNotNull { extractDueDateMs(it.notes) }
            val lastPayMs = lastPaymentByCust[cust.id] ?: 0L

            val (dueMs, hasExplicit) = when {
                explicitDates.isNotEmpty() -> explicitDates.min() to true
                unpaidInvs.isNotEmpty() -> {
                    val oldestInvMs = unpaidInvs.minOf { it.createdAt?.toDate()?.time ?: todayStart }
                    val baseMs = if (lastPayMs > oldestInvMs) lastPayMs else oldestInvMs
                    (startOfDayMs(baseMs) + TimeUnit.DAYS.toMillis(safeGraceDays.toLong())) to false
                }
                else -> {
                    val refMs = when {
                        lastPayMs > 0L -> lastPayMs
                        cust.createdAt != null -> cust.createdAt.toDate().time
                        else -> todayStart
                    }
                    (startOfDayMs(refMs) + TimeUnit.DAYS.toMillis(safeGraceDays.toLong())) to false
                }
            }

            val diffDays = TimeUnit.MILLISECONDS.toDays(startOfDayMs(dueMs) - todayStart).toInt()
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
