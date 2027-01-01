package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppThemeMode
import com.example.data.BackupPreferences
import com.example.data.Customer
import com.example.data.CustomerPayment
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.Invoice
import com.example.data.InvoiceStatus
import com.example.data.PaymentMethod
import com.example.data.PoultryProduct
import com.example.data.StoreSettings
import com.example.data.CustomerOverdueInfo
import com.example.data.OverdueStatus
import com.example.data.computeOverdueReminders
import com.example.data.formatDateTime
import com.example.data.formatMoney
import com.example.data.formatNumber
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.data.CustomerType
import com.example.data.InvoiceKind
import com.example.data.PaymentKind
import com.example.data.SyncStatusUi
import com.example.data.formatBalanceStatus
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.ui.LocalIsWideScreen
import com.example.ui.components.AppSearchField
import com.example.ui.components.BulkPriceEditorSheet
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.DriveAmber
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import java.util.Calendar

enum class HomePeriod(val label: String) {
    TODAY("اليوم"),
    WEEK("الأسبوع"),
    MONTH("الشهر"),
    YEAR("السنة"),
    ALL("الكل")
}

private data class QuickTile(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val tag: String,
    val isCustom: Boolean,
    val actionKey: String,
    val colorHex: Long,
    val onClick: () -> Unit
)

private sealed interface HomeVoucherRow {
    val sortMs: Long
    val key: String

    data class Receipt(val payment: CustomerPayment) : HomeVoucherRow {
        override val sortMs: Long = payment.createdAt?.toDate()?.time ?: 0L
        override val key: String = "rec_${payment.id}"
    }

    data class Payment(val expense: Expense) : HomeVoucherRow {
        override val sortMs: Long = expense.createdAt?.toDate()?.time ?: 0L
        override val key: String = "pay_${expense.id}"
    }
}

@Composable
fun HomeScreen(
    store: StoreSettings,
    prefs: BackupPreferences,
    isLocalMode: Boolean,
    syncStatus: SyncStatusUi = SyncStatusUi(),
    localBackupsCount: Int = 0,
    products: List<PoultryProduct>,
    customers: List<Customer>,
    invoices: List<Invoice>,
    expenses: List<Expense>,
    payments: List<CustomerPayment>,
    overdueReminders: List<CustomerOverdueInfo>? = null,
    onOpenPos: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTeamSync: () -> Unit = {},
    onOpenLocalBackups: () -> Unit = {},
    onOpenSmartAssistant: () -> Unit = {},
    onOpenSmartAssistantVoice: () -> Unit = onOpenSmartAssistant,
    onToggleTheme: () -> Unit,
    onUpdatePrefs: ((BackupPreferences) -> BackupPreferences) -> Unit,
    onBulkUpdatePrices: (List<PoultryProduct>, () -> Unit) -> Unit,
    onAddExpense: (String, ExpenseCategory, Double, String, () -> Unit) -> Unit,
    onUpdateExpense: (Expense, String, ExpenseCategory, Double, String, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onRecordReceiptPayment: (Customer, Double, PaymentMethod, PaymentKind, String, () -> Unit) -> Unit,
    onDeleteLocalPayment: (CustomerPayment) -> Unit,
    onPrintPeriodPdf: (String, List<Invoice>, List<Expense>) -> Unit,
    onShareCustomerPdf: (Customer) -> Unit,
    onPrintCustomerPdf: (Customer) -> Unit,
    onSendCustomerTelegram: (Customer) -> Unit,
    onShareExcelWhatsapp: () -> Unit,
    onSaveQuickNotes: (String) -> Unit,
    onSendPaymentReminder: (CustomerOverdueInfo) -> Unit,
    onOpenInvoice: (Invoice) -> Unit = {},
    onEditInvoice: (Invoice) -> Unit = {},
    onOpenPayment: (CustomerPayment) -> Unit = {},
    onEditPayment: (CustomerPayment) -> Unit = {},
    onOpenExpense: (Expense) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var period by remember { mutableStateOf(HomePeriod.TODAY) }
    var editHomeMode by remember { mutableStateOf(false) }

    var showBulkPriceSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var showCustomerPdfPicker by remember { mutableStateOf(false) }
    var showInvoicesSheet by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var activeSummaryCategory by remember { mutableStateOf<HomeSummaryCategory?>(null) }

    // Voucher sheets & confirmation dialogs
    var showVoucherSheet by remember { mutableStateOf(false) }
    var voucherInitialKind by remember { mutableStateOf(VoucherKind.RECEIPT) }
    var voucherInitialCustomerId by remember { mutableStateOf<String?>(null) }
    var showOverdueSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var deletingExpense by remember { mutableStateOf<Expense?>(null) }
    var deletingPayment by remember { mutableStateOf<CustomerPayment?>(null) }
    var inspectingVoucherCustomer by remember { mutableStateOf<Customer?>(null) }
    var inspectingExpenseVoucher by remember { mutableStateOf<Expense?>(null) }

    // Home tile editor state
    var showAddTileSheet by remember { mutableStateOf(false) }
    var editingTile by remember { mutableStateOf<QuickTile?>(null) }

    val resetFloor = prefs.reportResetEpochMs
    val periodStartMs = remember(period, resetFloor) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val base = when (period) {
            HomePeriod.TODAY -> cal.timeInMillis
            HomePeriod.WEEK -> cal.apply { add(Calendar.DAY_OF_YEAR, -6) }.timeInMillis
            HomePeriod.MONTH -> cal.apply { set(Calendar.DAY_OF_MONTH, 1) }.timeInMillis
            HomePeriod.YEAR -> cal.apply { set(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
            HomePeriod.ALL -> 0L
        }
        maxOf(base, resetFloor)
    }

    val filteredInvoices = remember(invoices, periodStartMs) {
        invoices.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= periodStartMs }
    }
    val completedInvoices = remember(filteredInvoices) {
        filteredInvoices.filter { it.statusEnum() == InvoiceStatus.COMPLETED }
    }
    val completedSales = remember(completedInvoices) {
        completedInvoices.filter { it.invoiceKindEnum() == InvoiceKind.SALE }
    }
    val filteredExpenses = remember(expenses, periodStartMs) {
        expenses.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= periodStartMs }
    }
    val filteredPayments = remember(payments, periodStartMs) {
        payments.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= periodStartMs }
    }

    var voucherSearchQuery by remember { mutableStateOf("") }
    val allPeriodVouchers = remember(filteredPayments, filteredExpenses) {
        (filteredPayments.map { HomeVoucherRow.Receipt(it) } +
            filteredExpenses.map { HomeVoucherRow.Payment(it) })
            .sortedByDescending { it.sortMs }
    }
    val recentVouchers = remember(allPeriodVouchers, voucherSearchQuery) {
        val base = if (voucherSearchQuery.isBlank()) allPeriodVouchers
        else allPeriodVouchers.filter { row ->
            when (row) {
                is HomeVoucherRow.Receipt -> matchesSearch(
                    voucherSearchQuery,
                    row.payment.customerName,
                    row.payment.paymentKindEnum().labelAr,
                    row.payment.paymentEnum().labelAr,
                    row.payment.notes,
                    row.payment.amount.toString()
                )
                is HomeVoucherRow.Payment -> matchesSearch(
                    voucherSearchQuery,
                    row.expense.title,
                    row.expense.categoryEnum().labelAr,
                    row.expense.notes,
                    row.expense.amount.toString()
                )
            }
        }
        base.take(if (voucherSearchQuery.isBlank()) 8 else 30)
    }

    val totalSales = remember(completedSales) { completedSales.sumOf { it.totalAmount } }
    val grossProfit = remember(completedSales) { completedSales.sumOf { it.estimatedProfit() } }
    val totalExpenses = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }
    val totalReceipts = remember(filteredPayments) {
        filteredPayments
            .filter { it.paymentKindEnum() == PaymentKind.COLLECTION }
            .sumOf { it.amount }
    }
    val netProfit = grossProfit - totalExpenses
    val marginPct = if (totalSales > 0.0) ((netProfit / totalSales) * 100.0).toInt().coerceIn(-999, 100) else 0

    val (totalReceivables, totalSupplierOwed) = remember(customers) {
        var rec = 0.0
        var owed = 0.0
        for (c in customers) {
            if (c.debtBalance > 0.0) rec += c.debtBalance
            else if (c.debtBalance < 0.0) owed += -c.debtBalance
        }
        rec to owed
    }
    val (totalBirds, lowStockCount) = remember(products) {
        var birds = 0L
        var low = 0
        for (p in products) {
            birds += p.stockBirds
            if (p.stockBirds <= p.lowStockBirds) low++
        }
        birds to low
    }

    val resolvedOverdueReminders = overdueReminders ?: remember(customers, invoices, payments, prefs.overdueGraceDays) {
        computeOverdueReminders(customers, invoices, payments, prefs.overdueGraceDays)
    }
    val overdueOnly = remember(resolvedOverdueReminders) {
        resolvedOverdueReminders.filter { it.status == OverdueStatus.OVERDUE }
    }
    val dueSoonOnly = remember(resolvedOverdueReminders) {
        resolvedOverdueReminders.filter { it.status == OverdueStatus.DUE_SOON }
    }
    val overdueTotalAmount = remember(overdueOnly) { overdueOnly.sumOf { it.customer.debtBalance } }
    val customerById = remember(customers) { customers.associateBy { it.id } }
    val customerByName = remember(customers) { customers.associateBy { it.name.trim() } }

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryDark = remember(primaryColor) {
        Color(
            red = (primaryColor.red * 0.72f).coerceIn(0f, 1f),
            green = (primaryColor.green * 0.72f).coerceIn(0f, 1f),
            blue = (primaryColor.blue * 0.72f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val isDark = prefs.themeModeEnum() == AppThemeMode.DARK

    val hiddenIds = remember(prefs.homeHiddenTileIds) { parseHiddenTileIds(prefs.homeHiddenTileIds) }
    val customLabels = remember(prefs.homeTileLabelsJson) { parseTileLabelsMap(prefs.homeTileLabelsJson) }
    val customShortcuts = remember(prefs.homeCustomShortcutsJson) { parseCustomShortcuts(prefs.homeCustomShortcutsJson) }

    val runAction: (String) -> Unit = { actionKey ->
        when (actionKey) {
            "pos" -> onOpenPos()
            "invoices" -> showInvoicesSheet = true
            "voucher_receipt", "voucher_both" -> {
                editingExpense = null
                voucherInitialKind = VoucherKind.RECEIPT
                showVoucherSheet = true
            }
            "voucher_payment", "expense_quick" -> {
                editingExpense = null
                voucherInitialKind = VoucherKind.PAYMENT
                showVoucherSheet = true
            }
            "inventory" -> onOpenInventory()
            "customers" -> onOpenCustomers()
            "reports" -> onOpenReports()
            "prices" -> showBulkPriceSheet = true
            "statement_pdf" -> showCustomerPdfPicker = true
            "notes" -> showNotesSheet = true
            "backup" -> onOpenBackup()
            "settings" -> onOpenSettings()
            "print_pdf" -> onPrintPeriodPdf(period.label, filteredInvoices, filteredExpenses)
            "excel" -> onShareExcelWhatsapp()
            else -> onOpenPos()
        }
    }

    val currentRunAction by androidx.compose.runtime.rememberUpdatedState(runAction)

    val defaultBuiltIns = remember(primaryColor) {
        listOf(
            Triple("pos", "فاتورة جديدة", primaryColor),
            Triple("invoices", "الفواتير", Color(0xFF0F766E)),
            Triple("voucher_both", "قبض / صرف", Color(0xFF1D4ED8)),
            Triple("inventory", "المخزون", AmberWholesale),
            Triple("customers", "العملاء", TelegramBlue),
            Triple("reports", "التقارير", Color(0xFF7C3AED)),
            Triple("prices", "الأسعار", Color(0xFF0D9488)),
            Triple("statement_pdf", "كشف PDF", WhatsAppGreen),
            Triple("notes", "مذكراتي", Color(0xFF4F46E5)),
            Triple("backup", "النسخ", DriveAmber),
            Triple("settings", "الإعدادات", Color(0xFF475569)),
            Triple("print_pdf", "طباعة PDF", primaryColor),
            Triple("excel", "ملف Excel", WhatsAppGreen)
        )
    }

    val builtInTiles = remember(defaultBuiltIns, hiddenIds, customLabels) {
        defaultBuiltIns
            .filterNot { (id, _, _) -> id in hiddenIds }
            .map { (id, defaultTitle, tint) ->
                val opt = homeActionOptionFor(id)
                QuickTile(
                    id = id,
                    title = customLabels[id] ?: defaultTitle,
                    icon = opt.icon,
                    tint = tint,
                    tag = "home_tile_$id",
                    isCustom = false,
                    actionKey = id,
                    colorHex = opt.defaultColorHex,
                    onClick = { currentRunAction(id) }
                )
            }
    }

    val userCustomTiles = remember(customShortcuts) {
        customShortcuts.map { cs ->
            val opt = homeActionOptionFor(cs.actionKey)
            QuickTile(
                id = cs.id,
                title = cs.title,
                icon = opt.icon,
                tint = Color(cs.colorHex),
                tag = "home_tile_${cs.id}",
                isCustom = true,
                actionKey = cs.actionKey,
                colorHex = cs.colorHex,
                onClick = { currentRunAction(cs.actionKey) }
            )
        }
    }

    val quickTiles = remember(builtInTiles, userCustomTiles) { builtInTiles + userCustomTiles }

    val hiddenBuiltInOptions = remember(defaultBuiltIns, hiddenIds) {
        defaultBuiltIns
            .filter { (id, _, _) -> id in hiddenIds }
            .map { (id, title, _) -> homeActionOptionFor(id).copy(defaultTitle = title) }
    }

    val isWideScreen = LocalIsWideScreen.current

    if (isWideScreen) {
        WideHomeCashierDashboard(
            store = store,
            isLocalMode = isLocalMode,
            syncStatus = syncStatus,
            isDark = isDark,
            period = period,
            onPeriodChange = { period = it },
            products = products,
            customers = customers,
            filteredInvoices = filteredInvoices,
            completedSales = completedSales,
            filteredPayments = filteredPayments,
            filteredExpenses = filteredExpenses,
            totalSales = totalSales,
            totalReceipts = totalReceipts,
            totalExpenses = totalExpenses,
            netProfit = netProfit,
            marginPct = marginPct,
            totalReceivables = totalReceivables,
            totalSupplierOwed = totalSupplierOwed,
            totalBirds = totalBirds,
            lowStockCount = lowStockCount,
            overdueCount = overdueOnly.size,
            overdueTotalAmount = overdueTotalAmount,
            dueSoonCount = dueSoonOnly.size,
            onOpenGlobalSearch = { showGlobalSearch = true },
            onOpenPos = onOpenPos,
            onOpenInvoicesList = { showInvoicesSheet = true },
            onOpenReceiptVoucher = {
                editingExpense = null
                voucherInitialKind = VoucherKind.RECEIPT
                voucherInitialCustomerId = null
                showVoucherSheet = true
            },
            onOpenPaymentVoucher = {
                editingExpense = null
                voucherInitialKind = VoucherKind.PAYMENT
                showVoucherSheet = true
            },
            onOpenInventory = onOpenInventory,
            onOpenCustomers = onOpenCustomers,
            onOpenReports = onOpenReports,
            onOpenBulkPrices = { showBulkPriceSheet = true },
            onOpenCustomerPdfPicker = { showCustomerPdfPicker = true },
            onOpenNotes = { showNotesSheet = true },
            onOpenOverdue = { showOverdueSheet = true },
            onOpenBackup = onOpenBackup,
            onOpenTeamSync = onOpenTeamSync,
            onOpenSettings = onOpenSettings,
            onPrintPeriodPdf = {
                onPrintPeriodPdf("تقرير ${period.label}", completedInvoices, filteredExpenses)
            },
            onToggleTheme = onToggleTheme,
            onOpenInvoice = onOpenInvoice,
            onOpenPayment = onOpenPayment,
            onOpenExpense = onOpenExpense,
            onOpenSummaryCategory = { activeSummaryCategory = it },
            modifier = modifier
        )
    } else {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header with Quick Action Icons & Edit Home toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = store.storeName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SyncStatusPill(
                            syncStatus = syncStatus,
                            isLocalMode = isLocalMode,
                            onClick = onOpenTeamSync
                        )
                        Surface(
                            onClick = onOpenLocalBackups,
                            shape = RoundedCornerShape(50.dp),
                            color = WhatsAppGreen.copy(alpha = 0.12f),
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .testTag("home_local_backups_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneAndroid,
                                    contentDescription = "النسخ المحلي",
                                    tint = WhatsAppGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "محلي (${localizeNumber(localBackupsCount)})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = WhatsAppGreen,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { editHomeMode = !editHomeMode },
                    modifier = Modifier.testTag("home_toggle_edit_mode")
                ) {
                    Icon(
                        imageVector = if (editHomeMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                        contentDescription = if (editHomeMode) "إنهاء تعديل الرئيسية" else "تعديل الرئيسية",
                        tint = if (editHomeMode) WhatsAppGreen else MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("home_toggle_theme")
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "تبديل الوضع الليلي/النهاري",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onOpenBackup,
                    modifier = Modifier.testTag("home_header_backup")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Backup,
                        contentDescription = "النسخ الاحتياطي",
                        tint = DriveAmber
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_header_settings")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "الإعدادات",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Unified Global Search Bar (Search anything in the app)
        item {
            Surface(
                onClick = { showGlobalSearch = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("home_global_search_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "بحث شامل في التطبيق",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "ابحث عن أي شيء: عميل، فاتورة، صنف، سند، تقرير...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hero Gradient Profit Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(primaryColor, primaryDark)))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            HomePeriod.entries.forEach { p ->
                                val selected = period == p
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selected) Color.White else Color.Transparent)
                                        .clickable { period = p }
                                        .testTag("home_period_${p.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = p.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) primaryColor else Color.White.copy(alpha = 0.9f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "الربح الصافي (${period.label})",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = formatMoney(netProfit, store.currency),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${localizeNumber(marginPct)}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HeroMiniStat(
                            label = "المبيعات",
                            value = formatNumber(totalSales),
                            onClick = { activeSummaryCategory = HomeSummaryCategory.SALES },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_summary_btn_sales")
                        )
                        HeroMiniStat(
                            label = "التحصيل",
                            value = formatNumber(totalReceipts),
                            onClick = { activeSummaryCategory = HomeSummaryCategory.COLLECTIONS },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_summary_btn_collections")
                        )
                        HeroMiniStat(
                            label = "الفواتير",
                            value = localizeNumber(completedSales.size),
                            onClick = { activeSummaryCategory = HomeSummaryCategory.INVOICES },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_summary_btn_invoices")
                        )
                        HeroMiniStat(
                            label = "المصروفات",
                            value = formatNumber(totalExpenses),
                            onClick = { activeSummaryCategory = HomeSummaryCategory.EXPENSES },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_summary_btn_expenses")
                        )
                    }
                }
            }
        }

        // Smart Assistant Card (matching requested screenshot design)
        item {
            Surface(
                onClick = onOpenSmartAssistant,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_smart_assistant_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = onOpenSmartAssistantVoice,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_smart_assistant_mic_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "أمر صوتي للمساعد الذكي",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "المساعد الذكي",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "تحليل فوري للمبيعات والأرباح والمخزون والديون",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = onOpenSmartAssistant,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_smart_assistant_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "فتح المساعد الذكي",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                }
            }
        }

        // Overdue / Due-Soon Payment Reminders Alert Banner
        if (prefs.showOverdueBanner && (overdueOnly.isNotEmpty() || dueSoonOnly.isNotEmpty())) {
            item {
                val hasOverdue = overdueOnly.isNotEmpty()
                val bannerColor = if (hasOverdue) Color(0xFFDC2626) else AmberWholesale
                Surface(
                    onClick = { showOverdueSheet = true },
                    shape = RoundedCornerShape(16.dp),
                    color = bannerColor.copy(alpha = 0.11f),
                    border = BorderStroke(1.2.dp, bannerColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_overdue_reminder_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(bannerColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (hasOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.NotificationsActive,
                                contentDescription = "تذكير بالمتأخرين عن السداد",
                                tint = bannerColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hasOverdue) {
                                    "تنبيه: ${localizeNumber(overdueOnly.size)} عميل تجاوز موعد السداد"
                                } else {
                                    "تذكير: ${localizeNumber(dueSoonOnly.size)} عميل اقترب موعد سداده"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = bannerColor
                            )
                            Text(
                                text = if (hasOverdue) {
                                    "إجمالي المتأخر: ${formatMoney(overdueTotalAmount, store.currency)}" +
                                        if (dueSoonOnly.isNotEmpty()) " • ${localizeNumber(dueSoonOnly.size)} مستحق قريباً" else ""
                                } else {
                                    "اضغط لعرض المواعيد وإرسال تذكير واتساب أو التحصيل فوراً"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bannerColor
                        ) {
                            Text(
                                text = "عرض",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Prominent Action Strip: فاتورة جديدة | سند قبض/صرف | الفواتير | كشف PDF
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenPos,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_primary_pos_button")
                    ) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فاتورة جديدة", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                    Button(
                        onClick = {
                            editingExpense = null
                            voucherInitialKind = VoucherKind.RECEIPT
                            showVoucherSheet = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_primary_voucher_button")
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("سند قبض/صرف", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showInvoicesSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_primary_invoices_button")
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF0F766E))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "الفواتير (${localizeNumber(invoices.size)})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            color = Color(0xFF0F766E)
                        )
                    }
                    OutlinedButton(
                        onClick = { showCustomerPdfPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_primary_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("كشف PDF", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
            }
        }

        // Quick Action Grid Header with Add / Edit / Reset Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editHomeMode) "تخصيص أزرار الرئيسية" else "الوصول السريع",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (editHomeMode) {
                        TextButton(
                            onClick = {
                                onUpdatePrefs {
                                    it.copy(
                                        homeHiddenTileIds = "",
                                        homeTileLabelsJson = "",
                                        homeCustomShortcutsJson = ""
                                    )
                                }
                            },
                            modifier = Modifier.testTag("home_reset_tiles_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("الافتراضي", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(
                            onClick = { showAddTileSheet = true },
                            modifier = Modifier.testTag("home_add_tile_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("إضافة زر", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    } else {
                        TextButton(
                            onClick = { editHomeMode = true },
                            modifier = Modifier.testTag("home_edit_tiles_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تعديل الأزرار", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Editable Quick Action Grid
        item {
            val allEntries: List<QuickTile?> = if (editHomeMode) {
                quickTiles + listOf(null) // null represents "+ إضافة زر جديد" slot
            } else {
                quickTiles
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                allEntries.chunked(4).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            if (tile == null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 90.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { showAddTileSheet = true }
                                        .testTag("home_tile_add_new_slot")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "إضافة زر جديد",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "إضافة زر",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (editHomeMode) 1.2.dp else 1.dp,
                                        color = if (editHomeMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = if (editHomeMode) 104.dp else 84.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (editHomeMode) editingTile = tile else tile.onClick()
                                        }
                                        .testTag(tile.tag)
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(tile.tint.copy(alpha = 0.13f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = tile.icon,
                                                    contentDescription = tile.title,
                                                    tint = tile.tint,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = tile.title,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                            if (editHomeMode) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "تعديل ${tile.title}",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clickable { editingTile = tile }
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "حذف ${tile.title}",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clickable {
                                                                if (tile.isCustom) {
                                                                    val updated = customShortcuts.filterNot { it.id == tile.id }
                                                                    onUpdatePrefs {
                                                                        it.copy(homeCustomShortcutsJson = encodeCustomShortcuts(updated))
                                                                    }
                                                                } else {
                                                                    val updatedHidden = hiddenIds + tile.id
                                                                    onUpdatePrefs {
                                                                        it.copy(homeHiddenTileIds = encodeHiddenTileIds(updatedHidden))
                                                                    }
                                                                }
                                                            }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        repeat((4 - rowTiles.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Recent Vouchers Section (Direct Add / Edit / Delete on Home Screen)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "آخر السندات (قبض / صرف)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = {
                            editingExpense = null
                            voucherInitialKind = VoucherKind.RECEIPT
                            showVoucherSheet = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = WhatsAppGreen.copy(alpha = 0.14f),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("home_quick_receipt_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.CallReceived, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("+ قبض", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = WhatsAppGreen)
                        }
                    }
                    Surface(
                        onClick = {
                            editingExpense = null
                            voucherInitialKind = VoucherKind.PAYMENT
                            showVoucherSheet = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.12f),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("home_quick_payment_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.CallMade, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("+ صرف", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFDC2626))
                        }
                    }
                }
            }
        }

        item {
            if (allPeriodVouchers.isNotEmpty()) {
                AppSearchField(
                    value = voucherSearchQuery,
                    onValueChange = { voucherSearchQuery = it },
                    placeholder = "ابحث في السندات (الاسم، البيان، المبلغ)...",
                    modifier = Modifier.padding(bottom = 8.dp),
                    testTag = "home_vouchers_search_input"
                )
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (recentVouchers.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "لا توجد سندات قبض أو صرف في هذه الفترة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                editingExpense = null
                                voucherInitialKind = VoucherKind.RECEIPT
                                showVoucherSheet = true
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة أول سند الآن")
                        }
                    }
                } else {
                    Column {
                        recentVouchers.forEachIndexed { idx, row ->
                            when (row) {
                                is HomeVoucherRow.Receipt -> {
                                    val p = row.payment
                                    val resolvedCustomer = customerById[p.customerId]
                                        ?: customerByName[p.customerName.trim()]
                                        ?: Customer(id = p.customerId, name = p.customerName)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .clickable { onOpenPayment(p) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("home_voucher_receipt_${p.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val isPayout = p.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT
                                        val rowTint = if (isPayout) Color(0xFF0D9488) else WhatsAppGreen
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(rowTint.copy(alpha = 0.13f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isPayout) Icons.Rounded.CallMade else Icons.Rounded.CallReceived,
                                                contentDescription = p.paymentKindEnum().labelAr,
                                                tint = rowTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${if (isPayout) "صرف لمورد" else "قبض"}: ${p.customerName}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(p.paymentEnum().labelAr)
                                                    append(" • ")
                                                    append(formatDateTime(p.createdAt))
                                                    if (p.sellerName.isNotBlank()) append(" • ${p.sellerName}")
                                                    if (p.notes.isNotBlank()) append(" • ${p.notes}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "اضغط للتفاصيل والتعديل ◀",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${if (isPayout) "-" else "+"}${formatMoney(p.amount, store.currency)}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = rowTint
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PictureAsPdf,
                                                    contentDescription = "إرسال كشف حساب PDF",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(18.dp)
                                                        .clickable { onShareCustomerPdf(resolvedCustomer) }
                                                )
                                                if (isLocalMode) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "حذف سند القبض",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(18.dp)
                                                            .clickable { deletingPayment = p }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                is HomeVoucherRow.Payment -> {
                                    val e = row.expense
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .clickable { onOpenExpense(e) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("home_voucher_payment_${e.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(Color(0xFFDC2626).copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.CallMade, contentDescription = "سند صرف", tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "صرف: ${e.title}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(e.categoryEnum().labelAr)
                                                    append(" • ")
                                                    append(formatDateTime(e.createdAt))
                                                    if (e.sellerName.isNotBlank()) append(" • ${e.sellerName}")
                                                    if (e.notes.isNotBlank()) append(" • ${e.notes}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "اضغط للتفاصيل والتعديل ◀",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "-${formatMoney(e.amount, store.currency)}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "تعديل سند الصرف",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(18.dp)
                                                        .clickable {
                                                            editingExpense = e
                                                            voucherInitialKind = VoucherKind.PAYMENT
                                                            showVoucherSheet = true
                                                        }
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف سند الصرف",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(18.dp)
                                                        .clickable { deletingExpense = e }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < recentVouchers.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Counters Grid
        item {
            Text(
                text = "ملخص الحسابات الحي",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveCounterCard(
                        title = "العملاء والموردون",
                        count = customers.size,
                        value = if (totalSupplierOwed > 0.01) {
                            "لنا ${formatNumber(totalReceivables)} • علينا ${formatNumber(totalSupplierOwed)}"
                        } else {
                            "لنا ${formatMoney(totalReceivables, store.currency)}"
                        },
                        valueColor = if (totalReceivables > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.Groups,
                        tint = TelegramBlue,
                        onClick = onOpenCustomers,
                        modifier = Modifier.weight(1f)
                    )
                    LiveCounterCard(
                        title = "الأصناف والمخزون",
                        count = products.size,
                        value = "$totalBirds طائر" + if (lowStockCount > 0) " ($lowStockCount نقص)" else "",
                        valueColor = if (lowStockCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        icon = Icons.Rounded.Inventory2,
                        tint = AmberWholesale,
                        onClick = onOpenInventory,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveCounterCard(
                        title = "المبيعات (${period.label})",
                        count = completedSales.size,
                        value = formatMoney(totalSales, store.currency),
                        valueColor = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.ReceiptLong,
                        tint = WhatsAppGreen,
                        onClick = { activeSummaryCategory = HomeSummaryCategory.SALES },
                        modifier = Modifier.weight(1f)
                    )
                    LiveCounterCard(
                        title = "المصروفات والنافق",
                        count = filteredExpenses.size,
                        value = formatMoney(totalExpenses, store.currency),
                        valueColor = MaterialTheme.colorScheme.error,
                        icon = Icons.Rounded.AccountBalanceWallet,
                        tint = Color(0xFFDC2626),
                        onClick = { activeSummaryCategory = HomeSummaryCategory.EXPENSES },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Bottom Totals Bar
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BottomSummaryItem(
                        label = "الإيرادات",
                        value = formatMoney(totalSales, store.currency),
                        color = MaterialTheme.colorScheme.primary,
                        onClick = { activeSummaryCategory = HomeSummaryCategory.SALES }
                    )
                    BottomSummaryItem(
                        label = "المصروفات",
                        value = formatMoney(totalExpenses, store.currency),
                        color = MaterialTheme.colorScheme.error,
                        onClick = { activeSummaryCategory = HomeSummaryCategory.EXPENSES }
                    )
                    BottomSummaryItem(
                        label = "صافي الأرباح",
                        value = formatMoney(netProfit, store.currency),
                        color = if (netProfit >= 0) primaryColor else MaterialTheme.colorScheme.error,
                        onClick = { activeSummaryCategory = HomeSummaryCategory.SALES }
                    )
                }
            }
        }
    }
    }

    // ---- Modals & Dialogs ----

    if (showVoucherSheet) {
        HomeVoucherSheet(
            initialKind = voucherInitialKind,
            editingExpense = editingExpense,
            customers = customers,
            currency = store.currency,
            initialCustomerId = voucherInitialCustomerId,
            onSaveReceipt = { cust, amount, method, notes ->
                val autoKind = if (cust.typeEnum() == CustomerType.SUPPLIER || cust.debtBalance < -0.01) {
                    PaymentKind.SUPPLIER_PAYOUT
                } else {
                    PaymentKind.COLLECTION
                }
                onRecordReceiptPayment(cust, amount, method, autoKind, notes) {
                    voucherInitialCustomerId = null
                    showVoucherSheet = false
                }
            },
            onSavePayment = { title, cat, amount, notes ->
                onAddExpense(title, cat, amount, notes) {
                    showVoucherSheet = false
                }
            },
            onUpdatePayment = { existing, title, cat, amount, notes ->
                onUpdateExpense(existing, title, cat, amount, notes) {
                    editingExpense = null
                    showVoucherSheet = false
                }
            },
            onOpenCustomers = onOpenCustomers,
            onDismiss = {
                editingExpense = null
                voucherInitialCustomerId = null
                showVoucherSheet = false
            }
        )
    }

    if (showOverdueSheet) {
        OverdueRemindersSheet(
            reminders = resolvedOverdueReminders,
            currency = store.currency,
            onCollect = { cust ->
                showOverdueSheet = false
                editingExpense = null
                voucherInitialKind = VoucherKind.RECEIPT
                voucherInitialCustomerId = cust.id
                showVoucherSheet = true
            },
            onSendWhatsappReminder = onSendPaymentReminder,
            onSendStatementPdf = onShareCustomerPdf,
            onDismiss = { showOverdueSheet = false }
        )
    }

    if (showAddTileSheet) {
        HomeTileEditorSheet(
            title = "إضافة زر جديد للرئيسية",
            initialLabel = "",
            initialActionKey = "voucher_both",
            initialColorHex = 0xFF1D4ED8,
            allowActionAndColorEdit = true,
            hiddenBuiltInOptions = hiddenBuiltInOptions,
            onRestoreBuiltIn = { restoreId ->
                val updated = hiddenIds - restoreId
                onUpdatePrefs { it.copy(homeHiddenTileIds = encodeHiddenTileIds(updated)) }
            },
            onSave = { label, actionKey, colorHex ->
                val newItem = CustomHomeShortcut(
                    id = newShortcutId(),
                    title = label,
                    actionKey = actionKey,
                    colorHex = colorHex
                )
                onUpdatePrefs {
                    it.copy(homeCustomShortcutsJson = encodeCustomShortcuts(customShortcuts + newItem))
                }
                showAddTileSheet = false
            },
            onDismiss = { showAddTileSheet = false }
        )
    }

    editingTile?.let { tile ->
        HomeTileEditorSheet(
            title = "تعديل زر: ${tile.title}",
            initialLabel = tile.title,
            initialActionKey = tile.actionKey,
            initialColorHex = tile.colorHex,
            allowActionAndColorEdit = tile.isCustom,
            hiddenBuiltInOptions = emptyList(),
            onRestoreBuiltIn = {},
            onSave = { label, actionKey, colorHex ->
                if (tile.isCustom) {
                    val updated = customShortcuts.map {
                        if (it.id == tile.id) it.copy(title = label, actionKey = actionKey, colorHex = colorHex)
                        else it
                    }
                    onUpdatePrefs { it.copy(homeCustomShortcutsJson = encodeCustomShortcuts(updated)) }
                } else {
                    val updatedMap = customLabels + (tile.id to label)
                    onUpdatePrefs { it.copy(homeTileLabelsJson = encodeTileLabelsMap(updatedMap)) }
                }
                editingTile = null
            },
            onDismiss = { editingTile = null }
        )
    }

    deletingExpense?.let { exp ->
        AlertDialog(
            onDismissRequest = { deletingExpense = null },
            title = { Text("حذف سند الصرف") },
            text = { Text("هل تريد حذف سند \"${exp.title}\" بمبلغ ${formatMoney(exp.amount, store.currency)}؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(exp.id)
                        deletingExpense = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingExpense = null }) { Text("إلغاء") }
            }
        )
    }

    deletingPayment?.let { pay ->
        AlertDialog(
            onDismissRequest = { deletingPayment = null },
            title = { Text("حذف سند القبض المحلي") },
            text = { Text("سيتم حذف سند قبض \"${pay.customerName}\" بمبلغ ${formatMoney(pay.amount, store.currency)} وإرجاع المبلغ لرصيد العميل.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLocalPayment(pay)
                        deletingPayment = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingPayment = null }) { Text("إلغاء") }
            }
        )
    }

    if (showBulkPriceSheet) {
        BulkPriceEditorSheet(
            products = products,
            currency = store.currency,
            onSave = { updated ->
                onBulkUpdatePrices(updated) { showBulkPriceSheet = false }
            },
            onDismiss = { showBulkPriceSheet = false }
        )
    }

    if (showNotesSheet) {
        QuickNotesSheet(
            initialNotes = prefs.quickNotes,
            onSave = {
                onSaveQuickNotes(it)
                showNotesSheet = false
            },
            onDismiss = { showNotesSheet = false }
        )
    }

    if (showCustomerPdfPicker) {
        CustomerPickerForPdfSheet(
            customers = customers,
            currency = store.currency,
            onSelect = { cust ->
                showCustomerPdfPicker = false
                onShareCustomerPdf(cust)
            },
            onDismiss = { showCustomerPdfPicker = false }
        )
    }

    if (showInvoicesSheet) {
        HomeInvoicesSheet(
            store = store,
            invoices = invoices,
            onOpenInvoice = onOpenInvoice,
            onEditInvoice = onEditInvoice,
            onDismiss = { showInvoicesSheet = false }
        )
    }

    inspectingVoucherCustomer?.let { rawCust ->
        val latestCust = customers.firstOrNull { it.id == rawCust.id }
            ?: customers.firstOrNull { it.name.trim() == rawCust.name.trim() }
            ?: rawCust
        val custInvoices = invoices.filter {
            (latestCust.id.isNotBlank() && it.customerId == latestCust.id) ||
                it.customerName.trim() == latestCust.name.trim()
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        val custPayments = payments.filter {
            (latestCust.id.isNotBlank() && it.customerId == latestCust.id) ||
                it.customerName.trim() == latestCust.name.trim()
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        val canCollect = customers.any { it.id == latestCust.id }
        CustomerAccountDetailSheet(
            customer = latestCust,
            store = store,
            invoices = custInvoices,
            payments = custPayments,
            onPrintPdf = { onPrintCustomerPdf(latestCust) },
            onSendWhatsappPdf = { onShareCustomerPdf(latestCust) },
            onSendTelegramPdf = { onSendCustomerTelegram(latestCust) },
            onOpenInvoice = { inv ->
                inspectingVoucherCustomer = null
                onOpenInvoice(inv)
            },
            onEditInvoice = { inv ->
                inspectingVoucherCustomer = null
                onEditInvoice(inv)
            },
            onOpenPayment = { p ->
                inspectingVoucherCustomer = null
                onOpenPayment(p)
            },
            onCollectPayment = if (canCollect) {
                {
                    inspectingVoucherCustomer = null
                    editingExpense = null
                    voucherInitialKind = VoucherKind.RECEIPT
                    voucherInitialCustomerId = latestCust.id
                    showVoucherSheet = true
                }
            } else null,
            backToInvoiceLabel = "رجوع للرئيسية",
            onDismiss = { inspectingVoucherCustomer = null }
        )
    }

    inspectingExpenseVoucher?.let { exp ->
        val matchedCust = customers.firstOrNull { cust ->
            val q = exp.title.trim()
            q.isNotBlank() && (cust.name.trim() == q || q.contains(cust.name.trim()))
        }
        PaymentVoucherDetailSheet(
            expense = exp,
            currency = store.currency,
            matchedCustomer = matchedCust,
            onOpenCustomerAccount = { cust ->
                inspectingExpenseVoucher = null
                inspectingVoucherCustomer = cust
            },
            onEdit = {
                inspectingExpenseVoucher = null
                editingExpense = exp
                voucherInitialKind = VoucherKind.PAYMENT
                showVoucherSheet = true
            },
            onDelete = {
                inspectingExpenseVoucher = null
                deletingExpense = exp
            },
            onDismiss = { inspectingExpenseVoucher = null }
        )
    }

    if (showGlobalSearch) {
        HomeGlobalSearchSheet(
            store = store,
            products = products,
            customers = customers,
            invoices = invoices,
            payments = payments,
            expenses = expenses,
            onSelectCustomer = { cust -> inspectingVoucherCustomer = cust },
            onSelectInvoice = onOpenInvoice,
            onSelectProduct = onOpenInventory,
            onSelectPayment = onOpenPayment,
            onSelectExpense = onOpenExpense,
            onOpenPos = onOpenPos,
            onOpenInventory = onOpenInventory,
            onOpenCustomers = onOpenCustomers,
            onOpenReports = onOpenReports,
            onOpenInvoicesList = { showInvoicesSheet = true },
            onOpenBulkPrices = { showBulkPriceSheet = true },
            onOpenReceiptVoucher = {
                editingExpense = null
                voucherInitialKind = VoucherKind.RECEIPT
                showVoucherSheet = true
            },
            onOpenPaymentVoucher = {
                editingExpense = null
                voucherInitialKind = VoucherKind.PAYMENT
                showVoucherSheet = true
            },
            onOpenNotes = { showNotesSheet = true },
            onOpenOverdue = { showOverdueSheet = true },
            onOpenCustomerPdfPicker = { showCustomerPdfPicker = true },
            onOpenBackup = onOpenBackup,
            onOpenLocalBackups = onOpenLocalBackups,
            onOpenTeamSync = onOpenTeamSync,
            onOpenSmartAssistant = onOpenSmartAssistant,
            onOpenSettings = onOpenSettings,
            onExportExcel = onShareExcelWhatsapp,
            onDismiss = { showGlobalSearch = false }
        )
    }

    activeSummaryCategory?.let { summaryCat ->
        HomeSummaryReportSheet(
            initialCategory = summaryCat,
            periodLabel = period.label,
            store = store,
            isLocalMode = isLocalMode,
            filteredInvoices = filteredInvoices,
            completedSales = completedSales,
            filteredExpenses = filteredExpenses,
            filteredPayments = filteredPayments,
            onPrintPdf = onPrintPeriodPdf,
            onAddSale = {
                activeSummaryCategory = null
                onOpenPos()
            },
            onAddExpense = {
                activeSummaryCategory = null
                editingExpense = null
                voucherInitialKind = VoucherKind.PAYMENT
                showVoucherSheet = true
            },
            onAddCollection = {
                activeSummaryCategory = null
                editingExpense = null
                voucherInitialKind = VoucherKind.RECEIPT
                voucherInitialCustomerId = null
                showVoucherSheet = true
            },
            onOpenInvoice = onOpenInvoice,
            onEditInvoice = onEditInvoice,
            onOpenExpense = onOpenExpense,
            onEditExpense = { exp ->
                editingExpense = exp
                voucherInitialKind = VoucherKind.PAYMENT
                showVoucherSheet = true
            },
            onDeleteExpense = { exp -> deletingExpense = exp },
            onOpenPayment = onOpenPayment,
            onEditPayment = onEditPayment,
            onDeleteLocalPayment = { pay -> deletingPayment = pay },
            onDismiss = { activeSummaryCategory = null }
        )
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LiveCounterCard(
    title: String,
    count: Int,
    value: String,
    valueColor: Color,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.14f)
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = tint,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BottomSummaryItem(
    label: String,
    value: String,
    color: Color,
    onClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickNotesSheet(
    initialNotes: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var notes by remember { mutableStateOf(initialNotes) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("مذكراتي اليومية", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("اكتب ملاحظاتك أو مواعيد التوريد والتجار...") },
                minLines = 5,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSave(notes) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("حفظ المذكرة")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerPickerForPdfSheet(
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
                    testTag = "home_pdf_customer_search_input"
                )
            }
            if (filteredCustomers.isEmpty()) {
                Text(
                    if (customers.isEmpty()) "لا يوجد عملاء مسجلون بعد." else "لا توجد نتائج مطابقة للبحث.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCustomers, key = { it.id }) { cust ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(cust) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        cust.phone.ifBlank { "بدون رقم هاتف" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatBalanceStatus(cust.debtBalance, currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        cust.debtBalance > 0.01 -> MaterialTheme.colorScheme.error
                                        cust.debtBalance < -0.01 -> Color(0xFF0D9488)
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }
                        HorizontalDivider(color = Color.Transparent, modifier = Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}
