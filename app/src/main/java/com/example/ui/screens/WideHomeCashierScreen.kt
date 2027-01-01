package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Customer
import com.example.data.CustomerPayment
import com.example.data.Expense
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceStatus
import com.example.data.PaymentKind
import com.example.data.PoultryProduct
import com.example.data.StoreSettings
import com.example.data.SyncStatusUi
import com.example.data.formatDateTime
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.formatWeight
import com.example.data.localizeNumber
import com.example.ui.LocalIsTvDevice
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.tvFocusRing
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val wideClockFormat = ThreadLocal.withInitial { SimpleDateFormat("EEEE d MMM • h:mm a", Locale("ar")) }

private enum class WideVoucherFilter(val label: String) {
    ALL("الكل"),
    RECEIPT("قبض"),
    PAYMENT("صرف")
}

private sealed interface WideVoucherEntry {
    val sortMs: Long
    val key: String

    data class Receipt(val payment: CustomerPayment) : WideVoucherEntry {
        override val sortMs: Long = payment.createdAt?.toDate()?.time ?: 0L
        override val key: String = "rec_${payment.id}"
    }

    data class Payment(val expense: Expense) : WideVoucherEntry {
        override val sortMs: Long = expense.createdAt?.toDate()?.time ?: 0L
        override val key: String = "pay_${expense.id}"
    }
}

private data class WideCashierTile(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun WideHomeCashierDashboard(
    store: StoreSettings,
    isLocalMode: Boolean,
    syncStatus: SyncStatusUi,
    isDark: Boolean,
    period: HomePeriod,
    onPeriodChange: (HomePeriod) -> Unit,
    products: List<PoultryProduct>,
    customers: List<Customer>,
    filteredInvoices: List<Invoice>,
    completedSales: List<Invoice>,
    filteredPayments: List<CustomerPayment>,
    filteredExpenses: List<Expense>,
    totalSales: Double,
    totalReceipts: Double,
    totalExpenses: Double,
    netProfit: Double,
    marginPct: Int,
    totalReceivables: Double,
    totalSupplierOwed: Double,
    totalBirds: Long,
    lowStockCount: Int,
    overdueCount: Int,
    overdueTotalAmount: Double,
    dueSoonCount: Int,
    onOpenGlobalSearch: () -> Unit,
    onOpenPos: () -> Unit,
    onOpenInvoicesList: () -> Unit,
    onOpenReceiptVoucher: () -> Unit,
    onOpenPaymentVoucher: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenBulkPrices: () -> Unit,
    onOpenCustomerPdfPicker: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenOverdue: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenTeamSync: () -> Unit,
    onOpenSettings: () -> Unit,
    onPrintPeriodPdf: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenInvoice: (Invoice) -> Unit,
    onOpenPayment: (CustomerPayment) -> Unit,
    onOpenExpense: (Expense) -> Unit,
    onOpenSummaryCategory: (HomeSummaryCategory) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isTv = LocalIsTvDevice.current
    var voucherFilter by remember { mutableStateOf(WideVoucherFilter.ALL) }

    // Live clock for Smart TV / counter tablet display
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }
    val clockText = remember(nowMs) {
        localizeNumber(wideClockFormat.get()!!.format(Date(nowMs)))
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryDark = remember(primaryColor) {
        Color(
            red = (primaryColor.red * 0.68f).coerceIn(0f, 1f),
            green = (primaryColor.green * 0.68f).coerceIn(0f, 1f),
            blue = (primaryColor.blue * 0.68f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    val recentInvoices = remember(filteredInvoices) {
        filteredInvoices
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(6)
    }

    val recentVouchers = remember(filteredPayments, filteredExpenses, voucherFilter) {
        val receipts = if (voucherFilter == WideVoucherFilter.PAYMENT) emptyList() else {
            filteredPayments.map { WideVoucherEntry.Receipt(it) }
        }
        val expenses = if (voucherFilter == WideVoucherFilter.RECEIPT) emptyList() else {
            filteredExpenses.map { WideVoucherEntry.Payment(it) }
        }
        (receipts + expenses).sortedByDescending { it.sortMs }.take(6)
    }

    val soldBirdsInPeriod = remember(completedSales) {
        completedSales.sumOf { it.totalBirds }
    }

    val quickTiles = remember(
        onOpenPos, onOpenReceiptVoucher, onOpenPaymentVoucher, onOpenInvoicesList,
        onOpenCustomers, onOpenInventory, onOpenReports, onOpenBulkPrices,
        onOpenCustomerPdfPicker, onOpenNotes, onOpenBackup, onOpenSettings
    ) {
        listOf(
            WideCashierTile("pos", "فاتورة بيع جديدة", Icons.Rounded.PointOfSale, Color(0xFF0F5132), onOpenPos),
            WideCashierTile("receipt", "سند قبض", Icons.Rounded.CallReceived, Color(0xFF15803D), onOpenReceiptVoucher),
            WideCashierTile("payment", "سند صرف / مصروف", Icons.Rounded.CallMade, Color(0xFFDC2626), onOpenPaymentVoucher),
            WideCashierTile("invoices", "كل الفواتير", Icons.Rounded.ReceiptLong, Color(0xFF0F766E), onOpenInvoicesList),
            WideCashierTile("customers", "العملاء والموردون", Icons.Rounded.Groups, Color(0xFF0284C7), onOpenCustomers),
            WideCashierTile("inventory", "المخزون والأصناف", Icons.Rounded.Inventory2, Color(0xFFB45309), onOpenInventory),
            WideCashierTile("reports", "التقارير والأرباح", Icons.Rounded.Assessment, Color(0xFF7C3AED), onOpenReports),
            WideCashierTile("prices", "تحديث الأسعار", Icons.Rounded.PriceChange, Color(0xFF0D9488), onOpenBulkPrices),
            WideCashierTile("pdf", "كشف حساب PDF", Icons.Rounded.PictureAsPdf, Color(0xFF16A34A), onOpenCustomerPdfPicker),
            WideCashierTile("notes", "مذكراتي", Icons.Rounded.EditNote, Color(0xFF4F46E5), onOpenNotes),
            WideCashierTile("backup", "النسخ الاحتياطي", Icons.Rounded.Backup, Color(0xFFD97706), onOpenBackup),
            WideCashierTile("settings", "الإعدادات", Icons.Rounded.Settings, Color(0xFF475569), onOpenSettings)
        )
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = if (isTv) 16.dp else 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. TOP COMMAND BAR
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Brand + live clock
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(primaryColor, primaryDark))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PointOfSale,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = store.storeName,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (isTv) 24.sp else 20.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            SyncStatusPill(
                                syncStatus = syncStatus,
                                isLocalMode = isLocalMode,
                                onClick = onOpenTeamSync
                            )
                        }
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                // Global unified search bar
                Surface(
                    onClick = onOpenGlobalSearch,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .tvFocusRing(RoundedCornerShape(14.dp))
                        .testTag("home_global_search_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "بحث شامل",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "ابحث عن عميل، فاتورة، صنف، أو سند...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .tvFocusRing(CircleShape)
                        .testTag("wide_home_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "تبديل المظهر"
                    )
                }

                // Primary CTA: New Sale
                Button(
                    onClick = onOpenPos,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .tvFocusRing(RoundedCornerShape(14.dp), MaterialTheme.colorScheme.onPrimary)
                        .testTag("wide_home_new_sale_button")
                ) {
                    Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "فاتورة جديدة",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }

        // 2. PERIOD BAR + PRINT
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomePeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { onPeriodChange(p) },
                        label = {
                            Text(
                                text = p.label,
                                fontWeight = if (period == p) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tvFocusRing(RoundedCornerShape(10.dp))
                            .testTag("wide_home_period_${p.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
            OutlinedButton(
                onClick = onPrintPeriodPdf,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .tvFocusRing(RoundedCornerShape(12.dp))
                    .testTag("wide_home_print_pdf")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("طباعة تقرير ${period.label}")
            }
        }

        // 3. FOUR HERO KPI CARDS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Primary gradient hero card: Net Sales
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 112.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(primaryColor, primaryDark)))
                    .tvFocusRing(RoundedCornerShape(20.dp), Color.White)
                    .clickable { onOpenSummaryCategory(HomeSummaryCategory.SALES) }
                    .padding(16.dp)
                    .testTag("wide_kpi_sales")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مبيعات ${period.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = formatMoney(totalSales, store.currency),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isTv) 28.sp else 23.sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${localizeNumber(completedSales.size)} فاتورة • ${localizeNumber(soldBirdsInPeriod)} طائر مباع",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }

            WideKpiCard(
                title = "التحصيل / السندات",
                value = formatMoney(totalReceipts, store.currency),
                subtitle = "المصروفات: ${formatMoney(totalExpenses, store.currency)}",
                icon = Icons.Rounded.CallReceived,
                accent = WhatsAppGreen,
                onClick = { onOpenSummaryCategory(HomeSummaryCategory.COLLECTIONS) },
                isTv = isTv,
                modifier = Modifier.weight(1f)
            )

            WideKpiCard(
                title = "ذمم السوق (لك)",
                value = formatMoney(totalReceivables, store.currency),
                subtitle = "للموردين: ${formatMoney(totalSupplierOwed, store.currency)}",
                icon = Icons.Rounded.AccountBalanceWallet,
                accent = if (totalReceivables > 0.0) MaterialTheme.colorScheme.error else primaryColor,
                onClick = onOpenCustomers,
                isTv = isTv,
                modifier = Modifier.weight(1f)
            )

            WideKpiCard(
                title = "صافي الربح التقديري",
                value = formatMoney(netProfit, store.currency),
                subtitle = "هامش الربح: ${localizeNumber(marginPct)}%",
                icon = Icons.Rounded.TrendingUp,
                accent = if (netProfit >= 0.0) primaryColor else MaterialTheme.colorScheme.error,
                onClick = { onOpenSummaryCategory(HomeSummaryCategory.SALES) },
                isTv = isTv,
                modifier = Modifier.weight(1f)
            )
        }

        // 4. TWO-PANE CASHIER COMMAND GRID
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // PRIMARY PANE: Live Price Board + Quick Cashier Actions
            Column(
                modifier = Modifier.weight(1.35f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Price Board
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "لوحة أسعار اليوم والمخزون",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${localizeNumber(products.size)} صنف • إجمالي المتاح: ${localizeNumber(totalBirds)} طائر" +
                                        if (lowStockCount > 0) " • ${localizeNumber(lowStockCount)} منخفض" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (lowStockCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onOpenBulkPrices,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusRing(RoundedCornerShape(10.dp))
                                ) {
                                    Icon(Icons.Rounded.PriceChange, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تعديل الأسعار", maxLines = 1)
                                }
                                Button(
                                    onClick = onOpenInventory,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tvFocusRing(RoundedCornerShape(10.dp))
                                ) {
                                    Text("المخزون", maxLines = 1)
                                }
                            }
                        }

                        if (products.isEmpty()) {
                            Text(
                                text = "لا توجد أصناف مسجلة بعد — أضف أصناف الدواجن لتظهر أسعارها هنا.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val cols = if (maxWidth >= 560.dp) 3 else 2
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    products.chunked(cols).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEach { prod ->
                                                val isLow = prod.stockBirds <= prod.lowStockBirds
                                                Surface(
                                                    onClick = onOpenPos,
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isLow) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                                        else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 104.dp)
                                                        .tvFocusRing(RoundedCornerShape(14.dp))
                                                        .testTag("wide_price_card_${prod.id}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = prod.name,
                                                            style = MaterialTheme.typography.titleSmall.copy(
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = if (isTv) 16.sp else 14.sp
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.Bottom
                                                        ) {
                                                            Column {
                                                                Text(
                                                                    text = "قطاعي",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                                Text(
                                                                    text = formatMoney(prod.retailPricePerKg, store.currency),
                                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                                        fontWeight = FontWeight.ExtraBold
                                                                    ),
                                                                    color = primaryColor,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                            Column(horizontalAlignment = Alignment.End) {
                                                                Text(
                                                                    text = "جملة",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                                Text(
                                                                    text = formatMoney(prod.wholesalePricePerKg, store.currency),
                                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                                        fontWeight = FontWeight.Bold
                                                                    ),
                                                                    color = AmberWholesale,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = "متاح: ${localizeNumber(prod.stockBirds)} طائر • ${formatWeight(prod.stockKg)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(cols - rowItems.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Cashier Actions Grid
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "أدوات الكاشير السريعة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val cols = if (maxWidth >= 560.dp) 4 else 3
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                quickTiles.chunked(cols).forEach { rowTiles ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowTiles.forEach { tile ->
                                            Surface(
                                                onClick = tile.onClick,
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 76.dp)
                                                    .tvFocusRing(RoundedCornerShape(14.dp))
                                                    .testTag("wide_tile_${tile.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .clip(RoundedCornerShape(11.dp))
                                                            .background(tile.tint.copy(alpha = 0.14f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = tile.icon,
                                                            contentDescription = tile.label,
                                                            tint = tile.tint,
                                                            modifier = Modifier.size(21.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = tile.label,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        repeat(cols - rowTiles.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // SECONDARY PANE: Overdue Alert + Recent Invoices + Recent Vouchers
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (overdueCount > 0 || dueSoonCount > 0) {
                    Surface(
                        onClick = onOpenOverdue,
                        shape = RoundedCornerShape(18.dp),
                        color = if (overdueCount > 0) MaterialTheme.colorScheme.errorContainer else AmberContainer,
                        border = BorderStroke(
                            1.dp,
                            if (overdueCount > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            else AmberWholesale.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusRing(RoundedCornerShape(18.dp))
                            .testTag("wide_overdue_alert_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (overdueCount > 0) Icons.Rounded.WarningAmber else Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (overdueCount > 0) MaterialTheme.colorScheme.error else AmberWholesale,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (overdueCount > 0) {
                                        "${localizeNumber(overdueCount)} عميل متأخر عن السداد"
                                    } else {
                                        "${localizeNumber(dueSoonCount)} عميل موعد سداده قريب"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (overdueCount > 0) MaterialTheme.colorScheme.onErrorContainer else AmberWholesale
                                )
                                Text(
                                    text = if (overdueCount > 0) {
                                        "إجمالي المتأخر: ${formatMoney(overdueTotalAmount, store.currency)} — اضغط للتذكير"
                                    } else {
                                        "اضغط لعرض المواعيد وإرسال تذكير"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (overdueCount > 0) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f) else AmberWholesale
                                )
                            }
                        }
                    }
                }

                // Recent Invoices Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "آخر الفواتير (${localizeNumber(filteredInvoices.size)})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            TextButton(
                                onClick = onOpenInvoicesList,
                                modifier = Modifier.tvFocusRing(RoundedCornerShape(10.dp))
                            ) {
                                Text("عرض الكل")
                            }
                        }
                        if (recentInvoices.isEmpty()) {
                            Text(
                                text = "لا توجد فواتير مسجلة خلال فترة ${period.label}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        } else {
                            recentInvoices.forEachIndexed { idx, inv ->
                                val isVoid = inv.statusEnum() == InvoiceStatus.VOIDED
                                val isPurchase = inv.invoiceKindEnum() == InvoiceKind.PURCHASE
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .tvFocusRing(RoundedCornerShape(12.dp))
                                        .clickable { onOpenInvoice(inv) }
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                        .testTag("wide_invoice_row_${inv.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isVoid -> MaterialTheme.colorScheme.errorContainer
                                                    isPurchase -> Color(0xFF0D9488).copy(alpha = 0.14f)
                                                    else -> primaryColor.copy(alpha = 0.12f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ReceiptLong,
                                            contentDescription = null,
                                            tint = when {
                                                isVoid -> MaterialTheme.colorScheme.error
                                                isPurchase -> Color(0xFF0D9488)
                                                else -> primaryColor
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${inv.customerName} • ${localizeNumber(inv.invoiceNumber)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = (if (isVoid) "ملغاة" else "${inv.invoiceKindEnum().badgeAr} • ${inv.saleTypeEnum().labelAr}") +
                                                " • ${formatDateTime(inv.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isVoid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatMoney(inv.totalAmount, store.currency),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (isVoid) MaterialTheme.colorScheme.error else primaryColor
                                        )
                                        if (inv.remainingAmount > 0.01 && !isVoid) {
                                            Text(
                                                text = "آجل ${formatNumber(inv.remainingAmount)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                if (idx < recentInvoices.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                // Recent Vouchers Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "آخر السندات",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WideVoucherFilter.entries.forEach { vf ->
                                    FilterChip(
                                        selected = voucherFilter == vf,
                                        onClick = { voucherFilter = vf },
                                        label = { Text(vf.label, maxLines = 1) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .tvFocusRing(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }

                        if (recentVouchers.isEmpty()) {
                            Text(
                                text = "لا توجد سندات مطابقة خلال فترة ${period.label}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            recentVouchers.forEachIndexed { idx, entry ->
                                when (entry) {
                                    is WideVoucherEntry.Receipt -> {
                                        val item = entry.payment
                                        val isPayout = item.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT
                                        val tint = if (isPayout) Color(0xFF0D9488) else WhatsAppGreen
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .tvFocusRing(RoundedCornerShape(12.dp))
                                                .clickable { onOpenPayment(item) }
                                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                                .testTag("wide_voucher_${entry.key}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPayout) Icons.Rounded.CallMade else Icons.Rounded.CallReceived,
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${if (isPayout) "صرف" else "قبض"}: ${item.customerName}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.paymentEnum().labelAr} • ${formatDateTime(item.createdAt)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = formatMoney(item.amount, store.currency),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = tint
                                            )
                                        }
                                    }

                                    is WideVoucherEntry.Payment -> {
                                        val item = entry.expense
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .tvFocusRing(RoundedCornerShape(12.dp))
                                                .clickable { onOpenExpense(item) }
                                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                                .testTag("wide_voucher_${entry.key}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CallMade,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "صرف: ${item.title}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.categoryEnum().labelAr} • ${formatDateTime(item.createdAt)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = "-${formatMoney(item.amount, store.currency)}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                if (idx < recentVouchers.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun WideKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    isTv: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .heightIn(min = 112.dp)
            .tvFocusRing(RoundedCornerShape(20.dp), accent)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isTv) 24.sp else 20.sp
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
