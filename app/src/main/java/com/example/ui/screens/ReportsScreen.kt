package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Customer
import com.example.data.CustomerPayment
import com.example.data.CustomerType
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceStatus
import com.example.data.PaymentKind
import com.example.data.PaymentMethod
import com.example.data.PoultryProduct
import com.example.data.SaleType
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.data.formatBalanceStatus
import com.example.data.formatDateTime
import com.example.data.matchesSearch
import com.example.data.parseNumberInput
import com.example.ui.components.AppSearchField
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.formatWeight
import com.example.ui.components.MetricPillCard
import com.example.ui.components.StatusChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import java.util.Calendar

private enum class ReportPeriod(val label: String) {
    TODAY("اليوم"),
    WEEK("الأسبوع"),
    MONTH("الشهر"),
    YEAR("السنة"),
    ALL("الكل")
}

private enum class ActiveReportType(val title: String) {
    CUSTOMER_DEBTS("ذمم العملاء (من عليه رصيد)"),
    CUSTOMER_PAYMENTS("دفعات وتحصيلات العملاء"),
    RECEIPT_VOUCHERS("سندات قبض"),
    PAYMENT_VOUCHERS("سندات صرف (المصروفات والنافق)"),
    ALL_INVOICES("تقرير جميع الفواتير"),
    CREDIT_INVOICES("تقرير الفواتير الآجلة"),
    CASH_INVOICES("تقرير فواتير الكاش"),
    TRANSFER_INVOICES("تقرير فواتير التحويل"),
    DISCOUNT_INVOICES("تقرير فواتير الخصم"),
    WHOLESALE_INVOICES("تقرير فواتير الجملة"),
    RETAIL_INVOICES("تقرير فواتير القطاعي"),
    PURCHASE_INVOICES("تقرير فواتير الشراء والموردين"),
    VOIDED_INVOICES("تقرير الفواتير الملغاة"),
    TOP_CUSTOMERS("أكثر العملاء حركة وشراءً"),
    LEAST_CUSTOMERS("أقل العملاء حركة"),
    INACTIVE_DEBT_CUSTOMERS("عملاء لم يدفعوا خلال الفترة"),
    TOP_PRODUCTS("الأصناف الأكثر مبيعاً"),
    LOW_STOCK_MORTALITY("المخزون المنخفض وتقرير النافق")
}

private data class ReportMenuRow(
    val title: String,
    val subtitle: String? = null,
    val badge: String? = null,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun ReportsScreen(
    store: StoreSettings,
    reportResetEpochMs: Long,
    invoicesState: UiState<List<Invoice>>,
    expensesState: UiState<List<Expense>>,
    customers: List<Customer>,
    payments: List<CustomerPayment>,
    products: List<PoultryProduct>,
    onOpenInvoice: (Invoice) -> Unit,
    onEditInvoice: (Invoice) -> Unit = {},
    onOpenPayment: (CustomerPayment) -> Unit = {},
    onEditPayment: (CustomerPayment) -> Unit = {},
    onOpenExpense: (Expense) -> Unit = {},
    onEditExpense: (Expense) -> Unit = {},
    onAddExpense: (String, ExpenseCategory, Double, String, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onPrintReportPdf: (String, List<Invoice>, List<Expense>) -> Unit,
    onShareCustomerPdf: (Customer) -> Unit,
    onPrintCustomerPdf: (Customer) -> Unit,
    onSendCustomerTelegram: (Customer) -> Unit,
    onExportExcel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var period by remember { mutableStateOf(ReportPeriod.MONTH) }
    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var activeReport by remember { mutableStateOf<ActiveReportType?>(null) }
    var showCustomerPicker by remember { mutableStateOf(false) }

    val allInvoices = (invoicesState as? UiState.Success)?.data ?: emptyList()
    val allExpenses = (expensesState as? UiState.Success)?.data ?: emptyList()

    val startTimeMs = remember(period, reportResetEpochMs) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val base = when (period) {
            ReportPeriod.TODAY -> cal.timeInMillis
            ReportPeriod.WEEK -> cal.apply { add(Calendar.DAY_OF_YEAR, -6) }.timeInMillis
            ReportPeriod.MONTH -> cal.apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
            ReportPeriod.YEAR -> cal.apply { set(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
            ReportPeriod.ALL -> 0L
        }
        maxOf(base, reportResetEpochMs)
    }

    val filteredInvoices = remember(allInvoices, startTimeMs) {
        allInvoices.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= startTimeMs }
    }
    val completedInvoices = remember(filteredInvoices) {
        filteredInvoices.filter { it.statusEnum() == InvoiceStatus.COMPLETED }
    }
    val completedSales = remember(completedInvoices) {
        completedInvoices.filter { it.invoiceKindEnum() == InvoiceKind.SALE }
    }
    val completedPurchases = remember(completedInvoices) {
        completedInvoices.filter { it.invoiceKindEnum() == InvoiceKind.PURCHASE }
    }
    val filteredExpenses = remember(allExpenses, startTimeMs) {
        allExpenses.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= startTimeMs }
    }
    val filteredPayments = remember(payments, startTimeMs) {
        payments.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= startTimeMs }
    }

    val reportMetrics = remember(completedSales, completedPurchases, filteredInvoices, filteredExpenses, customers, products) {
        var totalRevenue = 0.0
        var wholesaleRevenue = 0.0
        var retailRevenue = 0.0
        var cashRevenue = 0.0
        var transferRevenue = 0.0
        var creditRevenue = 0.0
        var totalWeight = 0.0
        var grossProfit = 0.0
        var creditCount = 0
        var cashCount = 0
        var transferCount = 0
        var discountCount = 0
        var wholesaleCount = 0
        var retailCount = 0
        for (inv in completedSales) {
            totalRevenue += inv.totalAmount
            totalWeight += inv.totalNetKg
            grossProfit += inv.estimatedProfit()
            when (inv.saleTypeEnum()) {
                SaleType.WHOLESALE -> {
                    wholesaleRevenue += inv.totalAmount
                    wholesaleCount++
                }
                SaleType.RETAIL -> {
                    retailRevenue += inv.totalAmount
                    retailCount++
                }
            }
            when (inv.paymentEnum()) {
                PaymentMethod.CASH -> {
                    cashRevenue += inv.totalAmount
                    cashCount++
                }
                PaymentMethod.TRANSFER -> {
                    transferRevenue += inv.totalAmount
                    transferCount++
                }
                else -> Unit
            }
            if (inv.remainingAmount > 0.0) {
                creditRevenue += inv.remainingAmount
                creditCount++
            }
            if (inv.discount > 0.0) discountCount++
        }
        val totalExpenses = filteredExpenses.sumOf { it.amount }
        val voidedCount = filteredInvoices.count { it.statusEnum() == InvoiceStatus.VOIDED }
        val debtCustomersCount = customers.count { kotlin.math.abs(it.debtBalance) > 0.01 }
        val lowStockCount = products.count { it.stockBirds <= it.lowStockBirds }
        object {
            val totalRevenue = totalRevenue
            val wholesaleRevenue = wholesaleRevenue
            val retailRevenue = retailRevenue
            val cashRevenue = cashRevenue
            val transferRevenue = transferRevenue
            val creditRevenue = creditRevenue
            val totalWeight = totalWeight
            val grossProfit = grossProfit
            val totalExpenses = totalExpenses
            val netProfit = grossProfit - totalExpenses
            val debtCustomersCount = debtCustomersCount
            val creditCount = creditCount
            val cashCount = cashCount
            val transferCount = transferCount
            val discountCount = discountCount
            val wholesaleCount = wholesaleCount
            val retailCount = retailCount
            val purchasesCount = completedPurchases.size
            val voidedCount = voidedCount
            val lowStockCount = lowStockCount
        }
    }
    val totalRevenue = reportMetrics.totalRevenue
    val wholesaleRevenue = reportMetrics.wholesaleRevenue
    val retailRevenue = reportMetrics.retailRevenue
    val cashRevenue = reportMetrics.cashRevenue
    val transferRevenue = reportMetrics.transferRevenue
    val creditRevenue = reportMetrics.creditRevenue
    val totalWeight = reportMetrics.totalWeight
    val grossProfit = reportMetrics.grossProfit
    val totalExpenses = reportMetrics.totalExpenses
    val netProfit = reportMetrics.netProfit

    val debtCustomersCount = reportMetrics.debtCustomersCount
    val creditCount = reportMetrics.creditCount
    val cashCount = reportMetrics.cashCount
    val transferCount = reportMetrics.transferCount
    val discountCount = reportMetrics.discountCount
    val wholesaleCount = reportMetrics.wholesaleCount
    val retailCount = reportMetrics.retailCount
    val purchasesCount = reportMetrics.purchasesCount
    val voidedCount = reportMetrics.voidedCount
    val lowStockCount = reportMetrics.lowStockCount

    val primaryColor = MaterialTheme.colorScheme.primary
    var reportSearchQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
    ) {
        // Header
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("مركز التقارير والتحليلات", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "تقارير شاملة لكل شيء مع طباعة PDF وتصدير Excel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onPrintReportPdf(period.label, filteredInvoices, filteredExpenses) },
                    modifier = Modifier.testTag("reports_print_pdf_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = "طباعة التقرير PDF", tint = primaryColor)
                }
                Button(
                    onClick = { showAddExpenseSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("مصروف")
                }
            }
        }

        // Period Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                    )
                }
            }
        }

        // KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPillCard(
                        label = "إجمالي المبيعات (${completedSales.size})",
                        value = formatMoney(totalRevenue, store.currency),
                        icon = Icons.Rounded.Payments,
                        tint = primaryColor,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        onClick = { activeReport = ActiveReportType.ALL_INVOICES },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_kpi_sales")
                    )
                    MetricPillCard(
                        label = "صافي الربح التقديري",
                        value = formatMoney(netProfit, store.currency),
                        icon = Icons.Rounded.TrendingUp,
                        tint = if (netProfit >= 0) EmeraldDeep else MaterialTheme.colorScheme.error,
                        containerColor = if (netProfit >= 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                        onClick = { activeReport = ActiveReportType.ALL_INVOICES },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_kpi_profit")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPillCard(
                        label = "الوزن الصافي المباع",
                        value = formatWeight(totalWeight),
                        icon = Icons.Rounded.Scale,
                        tint = AmberWholesale,
                        containerColor = AmberContainer,
                        onClick = { activeReport = ActiveReportType.TOP_PRODUCTS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_kpi_weight")
                    )
                    MetricPillCard(
                        label = "المصروفات والنافق",
                        value = formatMoney(totalExpenses, store.currency),
                        icon = Icons.Rounded.MoneyOff,
                        tint = MaterialTheme.colorScheme.error,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        onClick = { activeReport = ActiveReportType.PAYMENT_VOUCHERS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reports_kpi_expenses")
                    )
                }
            }
        }

        // Interactive Split Charts Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("تحليل المبيعات وطرق الدفع", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))

                    // Bar 1: Retail vs Wholesale
                    val totalSplit = (wholesaleRevenue + retailRevenue).coerceAtLeast(1.0)
                    val wholesaleRatio = (wholesaleRevenue / totalSplit).toFloat()
                    val retailRatio = (retailRevenue / totalSplit).toFloat()
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                    ) {
                        drawRoundRect(color = Color(0xFFE5EAE4), cornerRadius = CornerRadius(7.dp.toPx()))
                        if (wholesaleRevenue + retailRevenue > 0.0) {
                            val rw = size.width * retailRatio
                            drawRect(color = primaryColor, size = Size(rw, size.height))
                            drawRect(color = AmberWholesale, topLeft = Offset(rw, 0f), size = Size(size.width * wholesaleRatio, size.height))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        LegendDot("قطاعي: ${formatMoney(retailRevenue, store.currency)}", primaryColor)
                        LegendDot("جملة: ${formatMoney(wholesaleRevenue, store.currency)}", AmberWholesale)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Bar 2: Cash vs Transfer vs Credit
                    val payTotal = (cashRevenue + transferRevenue + creditRevenue).coerceAtLeast(1.0)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                    ) {
                        drawRoundRect(color = Color(0xFFE5EAE4), cornerRadius = CornerRadius(7.dp.toPx()))
                        if (cashRevenue + transferRevenue + creditRevenue > 0.0) {
                            val cw = size.width * (cashRevenue / payTotal).toFloat()
                            val tw = size.width * (transferRevenue / payTotal).toFloat()
                            val crw = size.width * (creditRevenue / payTotal).toFloat()
                            drawRect(color = WhatsAppGreen, size = Size(cw, size.height))
                            drawRect(color = TelegramBlue, topLeft = Offset(cw, 0f), size = Size(tw, size.height))
                            drawRect(color = Color(0xFFDC2626), topLeft = Offset(cw + tw, 0f), size = Size(crw, size.height))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        LegendDot("كاش: ${formatNumber(cashRevenue)}", WhatsAppGreen)
                        LegendDot("تحويل: ${formatNumber(transferRevenue)}", TelegramBlue)
                        LegendDot("آجل: ${formatNumber(creditRevenue)}", Color(0xFFDC2626))
                    }
                }
            }
        }

        item {
            AppSearchField(
                value = reportSearchQuery,
                onValueChange = { reportSearchQuery = it },
                placeholder = "ابحث عن تقرير (ذمم، كاش، آجل، جملة، سندات...)",
                testTag = "reports_hub_search_input"
            )
        }

        // Group 1: Balances & Accounts (matches Screenshot 4)
        item {
            GroupedReportCard(
                header = "الأرصدة والحسابات",
                filterQuery = reportSearchQuery,
                rows = listOf(
                    ReportMenuRow(
                        title = "ذمم العملاء",
                        subtitle = "من عليه ومن له رصيد مستحق",
                        badge = debtCustomersCount.toString(),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        tint = TelegramBlue
                    ) { activeReport = ActiveReportType.CUSTOMER_DEBTS },
                    ReportMenuRow(
                        title = "كشف حساب عميل تفصيلي PDF",
                        subtitle = "كل الفواتير والسندات والأوزان مع الرصيد",
                        icon = Icons.Rounded.PictureAsPdf,
                        tint = WhatsAppGreen
                    ) { showCustomerPicker = true },
                    ReportMenuRow(
                        title = "دفعات العملاء",
                        subtitle = "كل ما دفعه العملاء من فواتير وتحصيلات",
                        badge = filteredPayments.size.toString(),
                        icon = Icons.Rounded.Paid,
                        tint = primaryColor
                    ) { activeReport = ActiveReportType.CUSTOMER_PAYMENTS }
                )
            )
        }

        // Group 2: Vouchers (matches Screenshot 4)
        item {
            GroupedReportCard(
                header = "السندات",
                filterQuery = reportSearchQuery,
                rows = listOf(
                    ReportMenuRow(
                        title = "سندات قبض",
                        subtitle = "إجمالي التحصيلات المستلمة خلال الفترة",
                        badge = filteredPayments.size.toString(),
                        icon = Icons.Rounded.CallReceived,
                        tint = WhatsAppGreen
                    ) { activeReport = ActiveReportType.RECEIPT_VOUCHERS },
                    ReportMenuRow(
                        title = "سندات صرف",
                        subtitle = "المصروفات التشغيلية وخسائر النافق",
                        badge = filteredExpenses.size.toString(),
                        icon = Icons.Rounded.CallMade,
                        tint = Color(0xFFDC2626)
                    ) { activeReport = ActiveReportType.PAYMENT_VOUCHERS }
                )
            )
        }

        // Group 3: Invoice Reports (matches Screenshots 1 & 4)
        item {
            GroupedReportCard(
                header = "تقارير الفواتير والمبيعات",
                filterQuery = reportSearchQuery,
                rows = listOf(
                    ReportMenuRow("جميع الفواتير", badge = filteredInvoices.size.toString(), icon = Icons.Rounded.Description, tint = TelegramBlue) {
                        activeReport = ActiveReportType.ALL_INVOICES
                    },
                    ReportMenuRow("تقرير فواتير الآجل", badge = creditCount.toString(), icon = Icons.Rounded.Schedule, tint = AmberWholesale) {
                        activeReport = ActiveReportType.CREDIT_INVOICES
                    },
                    ReportMenuRow("تقرير فواتير الكاش", badge = cashCount.toString(), icon = Icons.Rounded.Payments, tint = WhatsAppGreen) {
                        activeReport = ActiveReportType.CASH_INVOICES
                    },
                    ReportMenuRow("تقرير فواتير التحويل والمحفظة", badge = transferCount.toString(), icon = Icons.Rounded.Paid, tint = TelegramBlue) {
                        activeReport = ActiveReportType.TRANSFER_INVOICES
                    },
                    ReportMenuRow("تقرير فواتير الخصم", badge = discountCount.toString(), icon = Icons.Rounded.LocalOffer, tint = Color(0xFF7C3AED)) {
                        activeReport = ActiveReportType.DISCOUNT_INVOICES
                    },
                    ReportMenuRow("تقرير مبيعات الجملة", badge = wholesaleCount.toString(), icon = Icons.Rounded.Storefront, tint = AmberWholesale) {
                        activeReport = ActiveReportType.WHOLESALE_INVOICES
                    },
                    ReportMenuRow("تقرير مبيعات القطاعي", badge = retailCount.toString(), icon = Icons.Rounded.ReceiptLong, tint = primaryColor) {
                        activeReport = ActiveReportType.RETAIL_INVOICES
                    },
                    ReportMenuRow("تقرير فواتير الشراء والموردين", badge = purchasesCount.toString(), icon = Icons.Rounded.Storefront, tint = Color(0xFF0D9488)) {
                        activeReport = ActiveReportType.PURCHASE_INVOICES
                    },
                    ReportMenuRow("تقرير الفواتير الملغاة", badge = voidedCount.toString(), icon = Icons.Rounded.ReportProblem, tint = Color(0xFFDC2626)) {
                        activeReport = ActiveReportType.VOIDED_INVOICES
                    }
                )
            )
        }

        // Group 4: Analytics (matches Screenshot 1)
        item {
            GroupedReportCard(
                header = "تحليل العملاء والأصناف والمخزون",
                filterQuery = reportSearchQuery,
                rows = listOf(
                    ReportMenuRow("أكثر عميل حركة وشراءً", icon = Icons.Rounded.TrendingUp, tint = WhatsAppGreen) {
                        activeReport = ActiveReportType.TOP_CUSTOMERS
                    },
                    ReportMenuRow("أقل عميل حركة", icon = Icons.AutoMirrored.Rounded.TrendingDown, tint = AmberWholesale) {
                        activeReport = ActiveReportType.LEAST_CUSTOMERS
                    },
                    ReportMenuRow(
                        title = "عملاء لم يقوموا بأي دفعة خلال الفترة",
                        subtitle = "عملاء عليهم مديونية دون تحصيل في ${period.label}",
                        icon = Icons.Rounded.MoneyOff,
                        tint = Color(0xFFDC2626)
                    ) { activeReport = ActiveReportType.INACTIVE_DEBT_CUSTOMERS },
                    ReportMenuRow(
                        title = "الأصناف الأكثر مبيعاً",
                        subtitle = "ترتيب حسب الوزن الصافي وإجمالي المبيعات",
                        icon = Icons.Rounded.Assessment,
                        tint = Color(0xFF7C3AED)
                    ) { activeReport = ActiveReportType.TOP_PRODUCTS },
                    ReportMenuRow(
                        title = "المخزون المنخفض وتقرير النافق",
                        badge = lowStockCount.toString(),
                        icon = Icons.Rounded.WarningAmber,
                        tint = Color(0xFFDC2626)
                    ) { activeReport = ActiveReportType.LOW_STOCK_MORTALITY }
                )
            )
        }

        // Group 5: Export Tools
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onPrintReportPdf(period.label, filteredInvoices, filteredExpenses) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("طباعة PDF")
                }
                OutlinedButton(
                    onClick = onExportExcel,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مشاركة Excel")
                }
            }
        }
    }

    // Active Report Viewer Sheet
    activeReport?.let { type ->
        ReportDetailSheet(
            type = type,
            periodLabel = period.label,
            store = store,
            invoices = filteredInvoices,
            completedInvoices = completedInvoices,
            allInvoices = allInvoices,
            expenses = filteredExpenses,
            payments = filteredPayments,
            allPayments = payments,
            customers = customers,
            products = products,
            onOpenInvoice = {
                activeReport = null
                onOpenInvoice(it)
            },
            onEditInvoice = {
                activeReport = null
                onEditInvoice(it)
            },
            onOpenPayment = {
                activeReport = null
                onOpenPayment(it)
            },
            onEditPayment = {
                activeReport = null
                onEditPayment(it)
            },
            onOpenExpense = {
                activeReport = null
                onOpenExpense(it)
            },
            onEditExpense = {
                activeReport = null
                onEditExpense(it)
            },
            onShareCustomerPdf = onShareCustomerPdf,
            onPrintCustomerPdf = onPrintCustomerPdf,
            onSendCustomerTelegram = onSendCustomerTelegram,
            onDeleteExpense = onDeleteExpense,
            onPrintPdf = { subsetInv, subsetExp ->
                onPrintReportPdf("${type.title} (${period.label})", subsetInv, subsetExp)
            },
            onDismiss = { activeReport = null }
        )
    }

    if (showCustomerPicker) {
        ReportCustomerPickerSheet(
            customers = customers,
            currency = store.currency,
            onSelect = { c ->
                showCustomerPicker = false
                onShareCustomerPdf(c)
            },
            onDismiss = { showCustomerPicker = false }
        )
    }

    if (showAddExpenseSheet) {
        AddExpenseSheet(
            currency = store.currency,
            onSave = { title, cat, amount, notes ->
                onAddExpense(title, cat, amount, notes) { showAddExpenseSheet = false }
            },
            onDismiss = { showAddExpenseSheet = false }
        )
    }
}

@Composable
private fun LegendDot(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(color, RoundedCornerShape(3.dp)))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun GroupedReportCard(
    header: String,
    rows: List<ReportMenuRow>,
    filterQuery: String = ""
) {
    val visibleRows = remember(rows, filterQuery) {
        if (filterQuery.isBlank()) rows
        else rows.filter { matchesSearch(filterQuery, header, it.title, it.subtitle.orEmpty()) }
    }
    if (visibleRows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                visibleRows.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable(onClick = row.onClick)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(row.tint.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(row.icon, contentDescription = null, tint = row.tint, modifier = Modifier.size(21.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!row.subtitle.isNullOrBlank()) {
                                Text(
                                    text = row.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (!row.badge.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = row.tint.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = row.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = row.tint,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (idx < visibleRows.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportDetailSheet(
    type: ActiveReportType,
    periodLabel: String,
    store: StoreSettings,
    invoices: List<Invoice>,
    completedInvoices: List<Invoice>,
    allInvoices: List<Invoice>,
    expenses: List<Expense>,
    payments: List<CustomerPayment>,
    allPayments: List<CustomerPayment>,
    customers: List<Customer>,
    products: List<PoultryProduct>,
    onOpenInvoice: (Invoice) -> Unit,
    onEditInvoice: (Invoice) -> Unit,
    onOpenPayment: (CustomerPayment) -> Unit,
    onEditPayment: (CustomerPayment) -> Unit,
    onOpenExpense: (Expense) -> Unit,
    onEditExpense: (Expense) -> Unit,
    onShareCustomerPdf: (Customer) -> Unit,
    onPrintCustomerPdf: (Customer) -> Unit,
    onSendCustomerTelegram: (Customer) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onPrintPdf: (List<Invoice>, List<Expense>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var inspectingCustomer by remember { mutableStateOf<Customer?>(null) }
    var inspectingExpense by remember { mutableStateOf<Expense?>(null) }
    val completedSales = remember(completedInvoices) {
        completedInvoices.filter { it.invoiceKindEnum() == InvoiceKind.SALE }
    }
    val invoiceSubset = remember(type, invoices, completedInvoices, completedSales) {
        when (type) {
            ActiveReportType.ALL_INVOICES -> invoices
            ActiveReportType.CREDIT_INVOICES -> completedSales.filter { it.remainingAmount > 0.0 }
            ActiveReportType.CASH_INVOICES -> completedSales.filter { it.paymentEnum() == PaymentMethod.CASH }
            ActiveReportType.TRANSFER_INVOICES -> completedSales.filter { it.paymentEnum() == PaymentMethod.TRANSFER }
            ActiveReportType.DISCOUNT_INVOICES -> completedSales.filter { it.discount > 0.0 }
            ActiveReportType.WHOLESALE_INVOICES -> completedSales.filter { it.saleTypeEnum() == SaleType.WHOLESALE }
            ActiveReportType.RETAIL_INVOICES -> completedSales.filter { it.saleTypeEnum() == SaleType.RETAIL }
            ActiveReportType.PURCHASE_INVOICES -> completedInvoices.filter { it.invoiceKindEnum() == InvoiceKind.PURCHASE }
            ActiveReportType.VOIDED_INVOICES -> invoices.filter { it.statusEnum() == InvoiceStatus.VOIDED }
            else -> completedSales
        }
    }
    val expSubset = if (type == ActiveReportType.LOW_STOCK_MORTALITY) {
        expenses.filter { it.categoryEnum() == ExpenseCategory.MORTALITY }
    } else expenses

    val filteredInvoiceSubset = remember(invoiceSubset, searchQuery) {
        if (searchQuery.isBlank()) invoiceSubset
        else invoiceSubset.filter {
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
    val filteredPayments = remember(payments, searchQuery) {
        if (searchQuery.isBlank()) payments
        else payments.filter {
            matchesSearch(searchQuery, it.customerName, it.paymentKindEnum().labelAr, it.paymentEnum().labelAr, it.sellerName, it.notes, it.amount.toString())
        }
    }
    val filteredExpenses = remember(expenses, searchQuery) {
        if (searchQuery.isBlank()) expenses
        else expenses.filter {
            matchesSearch(searchQuery, it.title, it.categoryEnum().labelAr, it.notes, it.amount.toString())
        }
    }
    val filteredExpSubset = remember(expSubset, searchQuery) {
        if (searchQuery.isBlank()) expSubset
        else expSubset.filter {
            matchesSearch(searchQuery, it.title, it.categoryEnum().labelAr, it.notes, it.amount.toString())
        }
    }
    val filteredCustomers = remember(customers, searchQuery) {
        if (searchQuery.isBlank()) customers
        else customers.filter {
            matchesSearch(searchQuery, it.name, it.phone, it.typeEnum().badgeAr, it.notes)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(type.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("الفترة: $periodLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onPrintPdf(filteredInvoiceSubset, filteredExpSubset) }) {
                    Icon(Icons.Rounded.Print, contentDescription = "طباعة هذا التقرير PDF", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
            }

            AppSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "ابحث داخل التقرير (اسم، رقم، ملاحظة، مبلغ)...",
                testTag = "report_detail_search_input"
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (type) {
                    ActiveReportType.CUSTOMER_DEBTS -> {
                        val list = filteredCustomers
                            .filter { kotlin.math.abs(it.debtBalance) > 0.01 }
                            .sortedByDescending { kotlin.math.abs(it.debtBalance) }
                        if (list.isEmpty()) item { SimpleEmptyText("لا توجد أرصدة مستحقة للعملاء أو الموردين حالياً.") }
                        items(list, key = { it.id }) { c ->
                            val isCredit = c.debtBalance < -0.01
                            CustomerAnalyticsRow(
                                customer = c,
                                currency = store.currency,
                                valueText = "${c.typeEnum().badgeAr} • ${formatBalanceStatus(c.debtBalance, store.currency)}",
                                valueColor = if (isCredit) Color(0xFF0D9488) else MaterialTheme.colorScheme.error
                            ) {
                                onShareCustomerPdf(c)
                            }
                        }
                    }

                    ActiveReportType.TOP_CUSTOMERS -> {
                        val list = filteredCustomers.sortedByDescending { it.totalPurchases }
                        if (list.isEmpty()) item { SimpleEmptyText("لا يوجد عملاء مطابقون للبحث.") }
                        items(list, key = { it.id }) { c ->
                            CustomerAnalyticsRow(c, store.currency, "مشتريات: ${formatMoney(c.totalPurchases, store.currency)}", MaterialTheme.colorScheme.primary) {
                                onShareCustomerPdf(c)
                            }
                        }
                    }

                    ActiveReportType.LEAST_CUSTOMERS -> {
                        val list = filteredCustomers.sortedBy { it.totalPurchases }
                        if (list.isEmpty()) item { SimpleEmptyText("لا يوجد عملاء مطابقون للبحث.") }
                        items(list, key = { it.id }) { c ->
                            CustomerAnalyticsRow(c, store.currency, "مشتريات: ${formatMoney(c.totalPurchases, store.currency)}", AmberWholesale) {
                                onShareCustomerPdf(c)
                            }
                        }
                    }

                    ActiveReportType.INACTIVE_DEBT_CUSTOMERS -> {
                        val paidIds = payments.map { it.customerId }.toSet()
                        val list = filteredCustomers.filter { it.debtBalance > 0.0 && it.id !in paidIds }.sortedByDescending { it.debtBalance }
                        if (list.isEmpty()) item { SimpleEmptyText("لا توجد نتائج مطابقة حالياً.") }
                        items(list, key = { it.id }) { c ->
                            CustomerAnalyticsRow(c, store.currency, "لم يسدد • ${formatMoney(c.debtBalance, store.currency)}", MaterialTheme.colorScheme.error) {
                                onShareCustomerPdf(c)
                            }
                        }
                    }

                    ActiveReportType.CUSTOMER_PAYMENTS, ActiveReportType.RECEIPT_VOUCHERS -> {
                        if (filteredPayments.isEmpty()) item { SimpleEmptyText("لا توجد تحصيلات أو سندات قبض مطابقة.") }
                        items(filteredPayments, key = { it.id }) { p ->
                            val resolvedCustomer = customers.firstOrNull { it.id == p.customerId }
                                ?: customers.firstOrNull { it.name.trim() == p.customerName.trim() }
                                ?: Customer(id = p.customerId, name = p.customerName)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenPayment(p) }
                                    .testTag("report_voucher_${p.id}")
                            ) {
                                Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        val isPayout = p.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT
                                        Text(p.customerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            text = buildString {
                                                append(p.paymentKindEnum().labelAr)
                                                append(" • ")
                                                append(p.paymentEnum().labelAr)
                                                append(" • ")
                                                append(formatDateTime(p.createdAt))
                                                if (p.sellerName.isNotBlank()) append(" • ${p.sellerName}")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (p.notes.isNotBlank()) Text(p.notes, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = "اضغط لعرض التفاصيل والتعديل ◀",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = formatMoney(p.amount, store.currency),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (p.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT) Color(0xFF0D9488) else WhatsAppGreen
                                    )
                                    IconButton(onClick = { onEditPayment(p) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "تعديل السند",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ActiveReportType.PAYMENT_VOUCHERS -> {
                        if (filteredExpenses.isEmpty()) item { SimpleEmptyText("لا توجد مصروفات أو سندات صرف مطابقة.") }
                        items(filteredExpenses, key = { it.id }) { exp ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenExpense(exp) }
                                    .testTag("report_payment_voucher_${exp.id}")
                            ) {
                                Row(Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 2.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${exp.title} (${exp.categoryEnum().labelAr})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(formatDateTime(exp.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "اضغط لعرض التفاصيل والتعديل ◀",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(formatMoney(exp.amount, store.currency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                                    IconButton(onClick = { onEditExpense(exp) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "تعديل المصروف",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المصروف")
                                    }
                                }
                            }
                        }
                    }

                    ActiveReportType.TOP_PRODUCTS -> {
                        val stats = completedSales
                            .flatMap { it.items }
                            .groupBy { it.productName }
                            .map { (name, items) ->
                                Triple(name, items.sumOf { it.netWeightKg }, items.sumOf { it.lineTotal })
                            }
                            .sortedByDescending { it.third }
                            .filter { matchesSearch(searchQuery, it.first) }
                        if (stats.isEmpty()) item { SimpleEmptyText("لا توجد مبيعات أصناف مطابقة خلال هذه الفترة.") }
                        items(stats) { (name, kg, total) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("الوزن المباع: ${formatWeight(kg)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(formatMoney(total, store.currency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    ActiveReportType.LOW_STOCK_MORTALITY -> {
                        val low = products.filter { it.stockBirds <= it.lowStockBirds && matchesSearch(searchQuery, it.name, it.categoryEnum().labelAr) }
                        if (low.isNotEmpty()) {
                            item { Text("أصناف منخفضة المخزون (${low.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error) }
                            items(low, key = { "low_${it.id}" }) { p ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                                ) {
                                    Row(Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                                        Text("المتبقي: ${p.stockBirds} طائر (${formatWeight(p.stockKg)})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        if (filteredExpSubset.isNotEmpty()) {
                            item { Text("سجلات النافق (${filteredExpSubset.size})", style = MaterialTheme.typography.labelLarge) }
                            items(filteredExpSubset, key = { "mort_${it.id}" }) { e ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenExpense(e) }
                                ) {
                                    Row(Modifier.padding(10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text(e.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${e.mortalityBirds} طائر • ${formatWeight(e.mortalityKg)}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(formatMoney(e.amount, store.currency), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        if (low.isEmpty() && filteredExpSubset.isEmpty()) item { SimpleEmptyText("المخزون جيد ولا توجد حالات نافق مطابقة.") }
                    }

                    else -> {
                        if (filteredInvoiceSubset.isEmpty()) item { SimpleEmptyText("لا توجد فواتير مطابقة لهذا التقرير في الفترة المحددة.") }
                        items(filteredInvoiceSubset, key = { it.id }) { inv ->
                            val isVoid = inv.statusEnum() == InvoiceStatus.VOIDED
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenInvoice(inv) }
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val isPurchase = inv.invoiceKindEnum() == InvoiceKind.PURCHASE
                                    val chipTint = when {
                                        isVoid -> MaterialTheme.colorScheme.error
                                        isPurchase -> Color(0xFF0D9488)
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    val chipBg = when {
                                        isVoid -> MaterialTheme.colorScheme.errorContainer
                                        isPurchase -> Color(0xFF0D9488).copy(alpha = 0.14f)
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(inv.invoiceNumber, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            StatusChip(
                                                text = if (isVoid) "ملغاة" else "${inv.invoiceKindEnum().badgeAr} • ${inv.saleTypeEnum().labelAr}",
                                                tint = chipTint,
                                                containerColor = chipBg
                                            )
                                        }
                                        Text(
                                            text = buildString {
                                                append(inv.customerName)
                                                append(" • ")
                                                append(formatWeight(inv.totalNetKg))
                                                append(" • ")
                                                append(inv.paymentEnum().labelAr)
                                                if (inv.sellerName.isNotBlank()) append(" • ${inv.sellerName}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(formatDateTime(inv.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatMoney(inv.totalAmount, store.currency), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = chipTint)
                                        if (inv.remainingAmount > 0 && !isVoid) {
                                            Text("آجل: ${formatNumber(inv.remainingAmount)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    IconButton(onClick = { onEditInvoice(inv) }) {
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
                    }
                }
            }
        }
    }

    inspectingCustomer?.let { rawCust ->
        val latestCust = customers.firstOrNull { it.id == rawCust.id }
            ?: customers.firstOrNull { it.name.trim() == rawCust.name.trim() }
            ?: rawCust
        val custInvoices = allInvoices.filter {
            (latestCust.id.isNotBlank() && it.customerId == latestCust.id) ||
                it.customerName.trim() == latestCust.name.trim()
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        val custPayments = allPayments.filter {
            (latestCust.id.isNotBlank() && it.customerId == latestCust.id) ||
                it.customerName.trim() == latestCust.name.trim()
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        CustomerAccountDetailSheet(
            customer = latestCust,
            store = store,
            invoices = custInvoices,
            payments = custPayments,
            onPrintPdf = { onPrintCustomerPdf(latestCust) },
            onSendWhatsappPdf = { onShareCustomerPdf(latestCust) },
            onSendTelegramPdf = { onSendCustomerTelegram(latestCust) },
            onOpenInvoice = { inv ->
                inspectingCustomer = null
                onOpenInvoice(inv)
            },
            onEditInvoice = { inv ->
                inspectingCustomer = null
                onEditInvoice(inv)
            },
            onOpenPayment = { p ->
                inspectingCustomer = null
                onOpenPayment(p)
            },
            backToInvoiceLabel = "رجوع للتقرير",
            onDismiss = { inspectingCustomer = null }
        )
    }

    inspectingExpense?.let { exp ->
        val matchedCust = customers.firstOrNull { cust ->
            val q = exp.title.trim()
            q.isNotBlank() && (cust.name.trim() == q || q.contains(cust.name.trim()))
        }
        PaymentVoucherDetailSheet(
            expense = exp,
            currency = store.currency,
            matchedCustomer = matchedCust,
            onOpenCustomerAccount = { cust ->
                inspectingExpense = null
                inspectingCustomer = cust
            },
            onEdit = {
                inspectingExpense = null
                onEditExpense(exp)
            },
            onDelete = {
                inspectingExpense = null
                onDeleteExpense(exp.id)
            },
            onDismiss = { inspectingExpense = null }
        )
    }
}

@Composable
private fun CustomerAnalyticsRow(
    customer: Customer,
    currency: String,
    valueText: String,
    valueColor: Color,
    onSendPdf: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(customer.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(valueText, style = MaterialTheme.typography.labelMedium, color = valueColor)
            }
            OutlinedButton(
                onClick = onSendPdf,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.heightIn(min = 42.dp)
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("PDF", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SimpleEmptyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 20.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportCustomerPickerSheet(
    customers: List<Customer>,
    currency: String,
    onSelect: (Customer) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val filteredCustomers = remember(customers, searchQuery) {
        if (searchQuery.isBlank()) customers
        else customers.filter { matchesSearch(searchQuery, it.name, it.phone, it.typeEnum().badgeAr, it.notes) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("اختر العميل لإرسال كشف حساب PDF", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
            }
            if (customers.isNotEmpty()) {
                AppSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "ابحث بالاسم أو رقم الهاتف...",
                    testTag = "report_customer_picker_search"
                )
            }
            if (filteredCustomers.isEmpty()) {
                SimpleEmptyText(if (customers.isEmpty()) "لا يوجد عملاء مسجلون بعد." else "لا توجد نتائج مطابقة للبحث.")
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filteredCustomers, key = { it.id }) { cust ->
                        CustomerAnalyticsRow(
                            customer = cust,
                            currency = currency,
                            valueText = "${cust.typeEnum().badgeAr} • ${formatBalanceStatus(cust.debtBalance, currency)}",
                            valueColor = when {
                                cust.debtBalance > 0.01 -> MaterialTheme.colorScheme.error
                                cust.debtBalance < -0.01 -> Color(0xFF0D9488)
                                else -> MaterialTheme.colorScheme.primary
                            }
                        ) { onSelect(cust) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExpenseSheet(
    currency: String,
    onSave: (String, ExpenseCategory, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.FEED) }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("تسجيل مصروف يومي", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("البيان (مثال: علف، كهرباء، يومية عامل)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExpenseCategory.entries.filter { it != ExpenseCategory.MORTALITY }.chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItems.forEach { cat ->
                            val sel = category == cat
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                border = if (sel) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clickable { category = cat }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Text(cat.labelAr, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("المبلغ ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSave(title, category, parseNumberInput(amount) ?: 0.0, notes) },
                enabled = title.isNotBlank() && (parseNumberInput(amount) ?: 0.0) > 0.0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("حفظ المصروف", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
