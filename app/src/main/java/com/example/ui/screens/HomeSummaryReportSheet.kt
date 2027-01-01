package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomerPayment
import com.example.data.Expense
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceStatus
import com.example.data.PaymentKind
import com.example.data.PaymentMethod
import com.example.data.StoreSettings
import com.example.data.formatDateTime
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.formatWeight
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.ui.components.AppSearchField
import com.example.ui.components.StatusChip
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.WhatsAppGreen

enum class HomeSummaryCategory(val label: String, val title: String) {
    SALES("المبيعات", "تقرير المبيعات التفصيلي"),
    INVOICES("الفواتير", "تقرير جميع الفواتير"),
    EXPENSES("المصروفات", "تقرير المصروفات والنافق"),
    COLLECTIONS("التحصيل", "تقرير التحصيل وسندات القبض")
}

private enum class SummaryInvoiceFilter(val label: String) {
    ALL("الكل"),
    SALE("بيع"),
    PURCHASE("شراء"),
    CREDIT("آجل"),
    CASH("كاش"),
    VOIDED("ملغاة")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeSummaryReportSheet(
    initialCategory: HomeSummaryCategory,
    periodLabel: String,
    store: StoreSettings,
    isLocalMode: Boolean,
    filteredInvoices: List<Invoice>,
    completedSales: List<Invoice>,
    filteredExpenses: List<Expense>,
    filteredPayments: List<CustomerPayment>,
    onPrintPdf: (String, List<Invoice>, List<Expense>) -> Unit,
    onAddSale: () -> Unit,
    onAddExpense: () -> Unit,
    onAddCollection: () -> Unit,
    onOpenInvoice: (Invoice) -> Unit,
    onEditInvoice: (Invoice) -> Unit,
    onOpenExpense: (Expense) -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onOpenPayment: (CustomerPayment) -> Unit,
    onEditPayment: (CustomerPayment) -> Unit,
    onDeleteLocalPayment: (CustomerPayment) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }
    var invoiceFilter by remember { mutableStateOf(SummaryInvoiceFilter.ALL) }

    val sortedSales = remember(completedSales) {
        completedSales.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val sortedInvoices = remember(filteredInvoices, invoiceFilter) {
        val base = when (invoiceFilter) {
            SummaryInvoiceFilter.ALL -> filteredInvoices
            SummaryInvoiceFilter.SALE -> filteredInvoices.filter {
                it.statusEnum() == InvoiceStatus.COMPLETED && it.invoiceKindEnum() == InvoiceKind.SALE
            }
            SummaryInvoiceFilter.PURCHASE -> filteredInvoices.filter {
                it.statusEnum() == InvoiceStatus.COMPLETED && it.invoiceKindEnum() == InvoiceKind.PURCHASE
            }
            SummaryInvoiceFilter.CREDIT -> filteredInvoices.filter {
                it.statusEnum() == InvoiceStatus.COMPLETED && it.remainingAmount > 0.0
            }
            SummaryInvoiceFilter.CASH -> filteredInvoices.filter {
                it.statusEnum() == InvoiceStatus.COMPLETED && it.paymentEnum() == PaymentMethod.CASH
            }
            SummaryInvoiceFilter.VOIDED -> filteredInvoices.filter {
                it.statusEnum() == InvoiceStatus.VOIDED
            }
        }
        base.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val sortedExpenses = remember(filteredExpenses) {
        filteredExpenses.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val sortedPayments = remember(filteredPayments) {
        filteredPayments.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }

    val visibleSales = remember(sortedSales, searchQuery) {
        if (searchQuery.isBlank()) sortedSales
        else sortedSales.filter {
            matchesSearch(
                searchQuery,
                it.invoiceNumber,
                it.customerName,
                it.sellerName,
                it.paymentEnum().labelAr,
                it.notes,
                it.totalAmount.toString()
            )
        }
    }
    val visibleInvoices = remember(sortedInvoices, searchQuery) {
        if (searchQuery.isBlank()) sortedInvoices
        else sortedInvoices.filter {
            matchesSearch(
                searchQuery,
                it.invoiceNumber,
                it.customerName,
                it.sellerName,
                it.paymentEnum().labelAr,
                it.invoiceKindEnum().labelAr,
                it.notes,
                it.totalAmount.toString()
            )
        }
    }
    val visibleExpenses = remember(sortedExpenses, searchQuery) {
        if (searchQuery.isBlank()) sortedExpenses
        else sortedExpenses.filter {
            matchesSearch(
                searchQuery,
                it.title,
                it.categoryEnum().labelAr,
                it.notes,
                it.amount.toString()
            )
        }
    }
    val visiblePayments = remember(sortedPayments, searchQuery) {
        if (searchQuery.isBlank()) sortedPayments
        else sortedPayments.filter {
            matchesSearch(
                searchQuery,
                it.customerName,
                it.paymentKindEnum().labelAr,
                it.paymentEnum().labelAr,
                it.sellerName,
                it.notes,
                it.amount.toString()
            )
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "الفترة: $periodLabel • اضغط على أي سجل للعرض أو التعديل",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        when (category) {
                            HomeSummaryCategory.SALES -> onAddSale()
                            HomeSummaryCategory.INVOICES -> onAddSale()
                            HomeSummaryCategory.EXPENSES -> onAddExpense()
                            HomeSummaryCategory.COLLECTIONS -> onAddCollection()
                        }
                    },
                    modifier = Modifier.testTag("home_summary_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "إضافة سجل جديد",
                        tint = primaryColor
                    )
                }
                IconButton(
                    onClick = {
                        when (category) {
                            HomeSummaryCategory.SALES -> onPrintPdf("${category.title} ($periodLabel)", visibleSales, emptyList())
                            HomeSummaryCategory.INVOICES -> onPrintPdf("${category.title} ($periodLabel)", visibleInvoices, emptyList())
                            HomeSummaryCategory.EXPENSES -> onPrintPdf("${category.title} ($periodLabel)", emptyList(), visibleExpenses)
                            HomeSummaryCategory.COLLECTIONS -> onPrintPdf("${category.title} ($periodLabel)", emptyList(), emptyList())
                        }
                    },
                    modifier = Modifier.testTag("home_summary_print_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = "طباعة PDF", tint = primaryColor)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("home_summary_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Category Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HomeSummaryCategory.entries.forEach { cat ->
                    val count = when (cat) {
                        HomeSummaryCategory.SALES -> completedSales.size
                        HomeSummaryCategory.INVOICES -> filteredInvoices.size
                        HomeSummaryCategory.EXPENSES -> filteredExpenses.size
                        HomeSummaryCategory.COLLECTIONS -> filteredPayments.size
                    }
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = {
                            Text(
                                text = "${cat.label} (${localizeNumber(count)})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_summary_tab_${cat.name.lowercase()}")
                    )
                }
            }

            // KPI Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    when (category) {
                        HomeSummaryCategory.SALES -> {
                            SummaryMiniKpi("إجمالي المبيعات", formatMoney(visibleSales.sumOf { it.totalAmount }, store.currency), primaryColor)
                            SummaryMiniKpi("صافي الربح", formatMoney(visibleSales.sumOf { it.estimatedProfit() }, store.currency), WhatsAppGreen)
                            SummaryMiniKpi("الوزن", formatWeight(visibleSales.sumOf { it.totalNetKg }), AmberWholesale)
                        }
                        HomeSummaryCategory.INVOICES -> {
                            val active = visibleInvoices.filter { it.statusEnum() == InvoiceStatus.COMPLETED }
                            SummaryMiniKpi("الإجمالي", formatMoney(active.sumOf { it.totalAmount }, store.currency), primaryColor)
                            SummaryMiniKpi("المدفوع", formatMoney(active.sumOf { it.paidAmount }, store.currency), WhatsAppGreen)
                            SummaryMiniKpi("المتبقي", formatMoney(active.sumOf { it.remainingAmount }, store.currency), MaterialTheme.colorScheme.error)
                        }
                        HomeSummaryCategory.EXPENSES -> {
                            val mortCount = visibleExpenses.sumOf { it.mortalityBirds }
                            SummaryMiniKpi("إجمالي المصروف", formatMoney(visibleExpenses.sumOf { it.amount }, store.currency), MaterialTheme.colorScheme.error)
                            SummaryMiniKpi("عدد السندات", localizeNumber(visibleExpenses.size), primaryColor)
                            SummaryMiniKpi("النافق", "${localizeNumber(mortCount)} طائر", AmberWholesale)
                        }
                        HomeSummaryCategory.COLLECTIONS -> {
                            val collected = visiblePayments.filter { it.paymentKindEnum() == PaymentKind.COLLECTION }.sumOf { it.amount }
                            val payouts = visiblePayments.filter { it.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT }.sumOf { it.amount }
                            SummaryMiniKpi("التحصيل (قبض)", formatMoney(collected, store.currency), WhatsAppGreen)
                            SummaryMiniKpi("صرف موردين", formatMoney(payouts, store.currency), Color(0xFF0D9488))
                            SummaryMiniKpi("عدد السندات", localizeNumber(visiblePayments.size), primaryColor)
                        }
                    }
                }
            }

            if (category == HomeSummaryCategory.INVOICES) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SummaryInvoiceFilter.entries.forEach { f ->
                        FilterChip(
                            selected = invoiceFilter == f,
                            onClick = { invoiceFilter = f },
                            label = { Text(f.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            AppSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "ابحث بالاسم، الرقم، الملاحظة أو المبلغ...",
                compact = true,
                testTag = "home_summary_search_input"
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (category) {
                    HomeSummaryCategory.SALES -> {
                        if (visibleSales.isEmpty()) {
                            item { SummaryEmptyBox("لا توجد مبيعات في هذه الفترة.") }
                        } else {
                            items(visibleSales, key = { "sale_${it.id}" }) { inv ->
                                SummaryInvoiceRow(
                                    invoice = inv,
                                    currency = store.currency,
                                    onView = {
                                        onDismiss()
                                        onOpenInvoice(inv)
                                    },
                                    onEdit = {
                                        onDismiss()
                                        onEditInvoice(inv)
                                    }
                                )
                            }
                        }
                    }

                    HomeSummaryCategory.INVOICES -> {
                        if (visibleInvoices.isEmpty()) {
                            item { SummaryEmptyBox("لا توجد فواتير مطابقة للفلتر.") }
                        } else {
                            items(visibleInvoices, key = { "inv_${it.id}" }) { inv ->
                                SummaryInvoiceRow(
                                    invoice = inv,
                                    currency = store.currency,
                                    onView = {
                                        onDismiss()
                                        onOpenInvoice(inv)
                                    },
                                    onEdit = {
                                        onDismiss()
                                        onEditInvoice(inv)
                                    }
                                )
                            }
                        }
                    }

                    HomeSummaryCategory.EXPENSES -> {
                        if (visibleExpenses.isEmpty()) {
                            item { SummaryEmptyBox("لا توجد مصروفات أو نافق في هذه الفترة.") }
                        } else {
                            items(visibleExpenses, key = { "exp_${it.id}" }) { exp ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onDismiss()
                                            onOpenExpense(exp)
                                        }
                                        .testTag("home_summary_expense_${exp.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CallMade,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = exp.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(exp.categoryEnum().labelAr)
                                                    append(" • ")
                                                    append(formatDateTime(exp.createdAt))
                                                    if (exp.mortalityBirds > 0) append(" • ${localizeNumber(exp.mortalityBirds)} طائر")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (exp.notes.isNotBlank()) {
                                                Text(
                                                    text = exp.notes,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            text = formatMoney(exp.amount, store.currency),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        IconButton(
                                            onClick = {
                                                onDismiss()
                                                onEditExpense(exp)
                                            },
                                            modifier = Modifier.testTag("home_summary_edit_expense_${exp.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "تعديل المصروف",
                                                tint = primaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteExpense(exp) },
                                            modifier = Modifier.testTag("home_summary_delete_expense_${exp.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف المصروف",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSummaryCategory.COLLECTIONS -> {
                        if (visiblePayments.isEmpty()) {
                            item { SummaryEmptyBox("لا توجد سندات قبض أو تحصيل في هذه الفترة.") }
                        } else {
                            items(visiblePayments, key = { "pay_${it.id}" }) { p ->
                                val isPayout = p.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT
                                val tint = if (isPayout) Color(0xFF0D9488) else WhatsAppGreen
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onDismiss()
                                            onOpenPayment(p)
                                        }
                                        .testTag("home_summary_payment_${p.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tint.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isPayout) Icons.Rounded.CallMade else Icons.Rounded.CallReceived,
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = p.customerName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(p.paymentKindEnum().labelAr)
                                                    append(" • ")
                                                    append(p.paymentEnum().labelAr)
                                                    append(" • ")
                                                    append(formatDateTime(p.createdAt))
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (p.notes.isNotBlank()) {
                                                Text(
                                                    text = p.notes,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            text = formatMoney(p.amount, store.currency),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = tint
                                        )
                                        IconButton(
                                            onClick = {
                                                onDismiss()
                                                onEditPayment(p)
                                            },
                                            modifier = Modifier.testTag("home_summary_edit_payment_${p.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "تعديل السند",
                                                tint = primaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        if (isLocalMode) {
                                            IconButton(
                                                onClick = { onDeleteLocalPayment(p) },
                                                modifier = Modifier.testTag("home_summary_delete_payment_${p.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف السند",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniKpi(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun SummaryInvoiceRow(
    invoice: Invoice,
    currency: String,
    onView: () -> Unit,
    onEdit: () -> Unit
) {
    val isVoid = invoice.statusEnum() == InvoiceStatus.VOIDED
    val isPurchase = invoice.invoiceKindEnum() == InvoiceKind.PURCHASE
    val tint = when {
        isVoid -> MaterialTheme.colorScheme.error
        isPurchase -> Color(0xFF0D9488)
        else -> MaterialTheme.colorScheme.primary
    }
    val bg = when {
        isVoid -> MaterialTheme.colorScheme.errorContainer
        isPurchase -> Color(0xFF0D9488).copy(alpha = 0.14f)
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onView)
            .testTag("home_summary_invoice_${invoice.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = invoice.invoiceNumber,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    StatusChip(
                        text = if (isVoid) "ملغاة" else "${invoice.invoiceKindEnum().badgeAr} • ${invoice.saleTypeEnum().labelAr}",
                        tint = tint,
                        containerColor = bg
                    )
                }
                Text(
                    text = buildString {
                        append(invoice.customerName)
                        append(" • ")
                        append(formatWeight(invoice.totalNetKg))
                        append(" • ")
                        append(invoice.paymentEnum().labelAr)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatDateTime(invoice.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatMoney(invoice.totalAmount, currency),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tint
                )
                if (invoice.remainingAmount > 0.0 && !isVoid) {
                    Text(
                        text = "آجل: ${formatNumber(invoice.remainingAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("home_summary_edit_invoice_${invoice.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "تعديل الفاتورة",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryEmptyBox(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
