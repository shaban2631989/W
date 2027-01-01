package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.CashierViewModel
import com.example.ui.CashierWindowSession
import com.example.data.BackupPreferences
import com.example.data.CartItem
import com.example.data.Customer
import com.example.data.Invoice
import com.example.data.InvoiceStatus
import com.example.data.PaymentMethod
import com.example.data.PoultryProduct
import com.example.data.SaleType
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.data.addDaysFromTodayStartMs
import com.example.data.appendDueDateNote
import com.example.data.formatDueDateArabic
import com.example.data.formatInputNumber
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.formatWeight
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.data.parseLongInput
import com.example.data.parseNumberInput
import com.example.data.roundMoney
import com.example.data.roundWeight
import com.example.ui.components.AppSearchField
import com.example.ui.components.BulkPriceEditorSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.ProductEditorSheet
import com.example.ui.components.SaleTypeToggle
import com.example.ui.components.SearchableCustomerPickerSheet
import com.example.ui.components.StatusChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVibrant
import java.util.Calendar

import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.PersonAdd
import com.example.data.CustomerPayment
import com.example.data.CustomerType
import com.example.data.InvoiceKind
import com.example.data.SyncStatusUi
import com.example.data.formatBalanceStatus
import com.example.ui.components.CustomerEditorSheet

private val SupplierTeal = Color(0xFF0D9488)

@Composable
fun PosScreen(
    store: StoreSettings,
    productsState: UiState<List<PoultryProduct>>,
    customers: List<Customer>,
    invoices: List<Invoice>,
    payments: List<CustomerPayment> = emptyList(),
    saleType: SaleType,
    invoiceKind: InvoiceKind = InvoiceKind.SALE,
    cartItems: List<CartItem>,
    windows: List<CashierWindowSession> = emptyList(),
    activeWindowIndex: Int = 0,
    activeWindow: CashierWindowSession = CashierWindowSession(index = activeWindowIndex),
    onSelectWindow: (Int) -> Unit = {},
    onUpdateActiveWindow: ((CashierWindowSession) -> CashierWindowSession) -> Unit = {},
    selectedCustomerId: String? = null,
    onSelectedCustomerIdChange: (String?) -> Unit = {},
    backupPrefs: BackupPreferences,
    syncStatus: SyncStatusUi = SyncStatusUi(),
    isLocalMode: Boolean,
    isBackingUp: Boolean,
    isBusy: Boolean,
    onSaleTypeChange: (SaleType) -> Unit,
    onInvoiceKindChange: (InvoiceKind) -> Unit = {},
    onAddCartItem: (PoultryProduct, Long, Long, Double, Double, Double, Double, Double) -> Unit,
    onUpdateCartItem: (CartItem) -> Unit,
    onRemoveCartItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onCompleteSale: (Customer?, PaymentMethod, Double, Double, String, InvoiceKind, () -> Unit) -> Unit,
    onSaveProduct: (PoultryProduct, () -> Unit) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onBulkUpdatePrices: (List<PoultryProduct>, () -> Unit) -> Unit,
    onAddStarterProducts: () -> Unit,
    onSaveCustomerAndSelect: (Customer, (String) -> Unit) -> Unit = { _, _ -> },
    onOpenBackupSettings: () -> Unit,
    onOpenTeamSync: () -> Unit = {},
    onPrintCustomerPdf: (Customer) -> Unit = {},
    onShareCustomerWhatsapp: (Customer) -> Unit = {},
    onSendCustomerTelegram: (Customer) -> Unit = {},
    onOpenInvoice: (Invoice) -> Unit = {},
    onEditInvoice: (Invoice) -> Unit = {},
    onOpenPayment: (CustomerPayment) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedProductForScale by remember(activeWindowIndex) { mutableStateOf<PoultryProduct?>(null) }
    var editingCartItem by remember(activeWindowIndex) { mutableStateOf<CartItem?>(null) }
    var editingProduct by remember { mutableStateOf<PoultryProduct?>(null) }
    var showAddProductSheet by remember { mutableStateOf(false) }
    var showBulkPriceSheet by remember { mutableStateOf(false) }
    var showAddCustomerSheet by remember { mutableStateOf(false) }
    var posCustomerExpanded by remember(activeWindowIndex) { mutableStateOf(false) }
    var posInspectingCustomer by remember { mutableStateOf<Customer?>(null) }

    val showCheckoutSheet = activeWindow.checkoutOpen
    val setShowCheckoutSheet: (Boolean) -> Unit = { open ->
        onUpdateActiveWindow { it.copy(checkoutOpen = open) }
    }
    val productSearchQuery = activeWindow.productSearchQuery
    val resolvedWindows = if (windows.isNotEmpty()) windows else listOf(activeWindow)

    val activeCustomer = remember(selectedCustomerId, customers) {
        customers.firstOrNull { it.id == selectedCustomerId }
    }
    val orderedCustomers = remember(customers, invoiceKind) {
        if (invoiceKind == InvoiceKind.PURCHASE) {
            customers.sortedByDescending { it.typeEnum() == CustomerType.SUPPLIER }
        } else {
            customers.sortedBy { it.typeEnum() == CustomerType.SUPPLIER }
        }
    }
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val filteredProducts = remember(products, productSearchQuery) {
        if (productSearchQuery.isBlank()) products
        else products.filter { matchesSearch(productSearchQuery, it.name, it.categoryEnum().labelAr, it.notes) }
    }

    // Today's summary stats (separated by active invoiceKind so Sales KPI never includes Purchases)
    val todayStats = remember(invoices, invoiceKind) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        val todayInv = invoices.filter {
            it.statusEnum() == InvoiceStatus.COMPLETED &&
                it.invoiceKindEnum() == invoiceKind &&
                (it.createdAt?.toDate()?.time ?: 0L) >= startOfDay
        }
        Triple(
            todayInv.sumOf { it.totalAmount },
            todayInv.sumOf { it.totalNetKg },
            todayInv.size
        )
    }

    val activeChannelsCount = remember(backupPrefs, isLocalMode) {
        var count = if (isLocalMode) 0 else 1 // Cloud Firestore live only when signed in
        if (backupPrefs.localAutoEnabled) count++
        if (backupPrefs.driveAutoEnabled && (backupPrefs.isDriveCloudConfigured || backupPrefs.isDriveFolderConfigured)) count++
        if (backupPrefs.telegramAutoEnabled && backupPrefs.isTelegramConfigured) count++
        if (backupPrefs.isWhatsappCloudConfigured) count++
        count
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 4 Independent Cashier Windows Bar (POS Screen ONLY)
            PosWindowsBar(
                windows = resolvedWindows,
                activeWindowIndex = activeWindowIndex,
                onSelectWindow = onSelectWindow
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            ) {
            Spacer(modifier = Modifier.height(5.dp))

            // Top Compact Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = store.storeName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SyncStatusPill(
                            syncStatus = syncStatus,
                            isLocalMode = isLocalMode,
                            onClick = onOpenTeamSync
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { onOpenBackupSettings() }
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Icon(
                                imageVector = if (isBackingUp) Icons.Rounded.Sync else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = if (isBackingUp) "جاري النسخ..." else "نسخ ($activeChannelsCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (products.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showBulkPriceSheet = true }
                            .testTag("open_bulk_prices_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text("الأسعار", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showAddProductSheet = true }
                        .testTag("pos_add_product_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "إضافة صنف",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Today KPI Row (Compact)
            val isPurchaseMode = invoiceKind == InvoiceKind.PURCHASE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MetricPillCard(
                    label = if (isPurchaseMode) "مشتريات اليوم (${todayStats.third})" else "مبيعات اليوم (${todayStats.third})",
                    value = formatMoney(todayStats.first, store.currency),
                    icon = Icons.Rounded.Payments,
                    tint = if (isPurchaseMode) SupplierTeal else MaterialTheme.colorScheme.primary,
                    containerColor = if (isPurchaseMode) SupplierTeal.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    label = if (isPurchaseMode) "وزن المشتريات" else "وزن اليوم",
                    value = formatWeight(todayStats.second),
                    icon = Icons.Rounded.Scale,
                    tint = AmberWholesale,
                    containerColor = AmberContainer,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Invoice Kind Toggle: فاتورة بيع vs فاتورة شراء (Compact)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val saleSel = invoiceKind == InvoiceKind.SALE
                Surface(
                    onClick = { onInvoiceKindChange(InvoiceKind.SALE) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (saleSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (saleSel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag("invoice_kind_sale")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = "فاتورة بيع",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (saleSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val purchaseSel = invoiceKind == InvoiceKind.PURCHASE
                Surface(
                    onClick = { onInvoiceKindChange(InvoiceKind.PURCHASE) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (purchaseSel) SupplierTeal else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (purchaseSel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag("invoice_kind_purchase")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            text = "فاتورة شراء",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (purchaseSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Retail vs Wholesale Toggle (for SALE) OR Purchase Info Strip (for PURCHASE)
            if (invoiceKind == InvoiceKind.SALE) {
                SaleTypeToggle(
                    selected = saleType,
                    onSelect = onSaleTypeChange,
                    compact = true
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SupplierTeal.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SupplierTeal.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "شراء وارد: تضاف الكمية للمخزون ويتحدث سعر التكلفة وحساب المورد",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SupplierTeal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Compact Customer/Supplier Picker + Direct Add Icon + Balance Badge
            Box(modifier = Modifier.fillMaxWidth()) {
                val custBal = activeCustomer?.debtBalance ?: 0.0
                val barBorderColor = when {
                    activeCustomer == null -> MaterialTheme.colorScheme.outlineVariant
                    custBal > 0.01 -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                    custBal < -0.01 -> SupplierTeal.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                }
                val barBgColor = when {
                    activeCustomer == null -> MaterialTheme.colorScheme.surfaceContainerLow
                    custBal > 0.01 -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    custBal < -0.01 -> SupplierTeal.copy(alpha = 0.1f)
                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = barBgColor,
                    border = BorderStroke(1.dp, barBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("pos_customer_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { posCustomerExpanded = true }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = when {
                                    isPurchaseMode -> SupplierTeal
                                    activeCustomer != null -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeCustomer?.let { "${it.name} (${it.typeEnum().badgeAr})" }
                                    ?: when {
                                        isPurchaseMode -> "مورد نقدي (اضغط للاختيار)"
                                        saleType == SaleType.WHOLESALE -> "تاجر نقدي (اضغط للاختيار)"
                                        else -> "عميل نقدي (اضغط للاختيار)"
                                    },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "اختيار العميل أو المورد",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (activeCustomer != null) {
                            val badgeTint = when {
                                custBal > 0.01 -> MaterialTheme.colorScheme.error
                                custBal < -0.01 -> SupplierTeal
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                onClick = { posInspectingCustomer = activeCustomer },
                                shape = RoundedCornerShape(8.dp),
                                color = badgeTint.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("pos_old_balance_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = formatBalanceStatus(custBal, store.currency),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = badgeTint
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                                        contentDescription = "عرض تفاصيل الحساب",
                                        tint = badgeTint,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { showAddCustomerSheet = true },
                            shape = RoundedCornerShape(8.dp),
                            color = (if (isPurchaseMode) SupplierTeal else MaterialTheme.colorScheme.primary).copy(alpha = 0.14f),
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("pos_quick_add_customer_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = if (isPurchaseMode) "إضافة مورد جديد" else "إضافة عميل جديد",
                                    tint = if (isPurchaseMode) SupplierTeal else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (posCustomerExpanded) {
                    SearchableCustomerPickerSheet(
                        title = if (isPurchaseMode) "اختيار المورد / المزرعة" else "اختيار العميل / التاجر",
                        customers = orderedCustomers,
                        currency = store.currency,
                        cashOptionLabel = if (isPurchaseMode) "مورد نقدي (بدون حساب)" else "عميل / تاجر نقدي (بدون حساب)",
                        addNewOptionLabel = if (isPurchaseMode) "إضافة مورد / عميل جديد (أو من جهات الاتصال)" else "إضافة عميل / مورد جديد (أو من جهات الاتصال)",
                        accentColor = if (isPurchaseMode) SupplierTeal else MaterialTheme.colorScheme.primary,
                        onSelect = { cust ->
                            onSelectedCustomerIdChange(cust?.id)
                            posCustomerExpanded = false
                        },
                        onAddNew = {
                            posCustomerExpanded = false
                            showAddCustomerSheet = true
                        },
                        onDismiss = { posCustomerExpanded = false }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Section Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isPurchaseMode) "اختر الصنف للوزن والشراء" else "اختر الصنف للوزن والبيع",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "اضغط ✎ للتعديل السريع",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            when (productsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    EmptyStateCard(
                        icon = Icons.Rounded.WarningAmber,
                        title = "تعذر تحميل الأصناف",
                        subtitle = productsState.message
                    )
                }

                is UiState.Success -> {
                    if (products.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.PointOfSale,
                            title = "ابدأ بإضافة أصناف الفراخ والطيور",
                            subtitle = "يمكنك إضافة الأصناف الأساسية بضغطة واحدة وتعديل أسعارها ومخزونها في أي وقت.",
                            primaryActionLabel = "إضافة الأصناف الأساسية (بيضاء، ساسو، بلدي، بط...)",
                            onPrimaryAction = onAddStarterProducts,
                            secondaryActionLabel = "إضافة صنف مخصص",
                            onSecondaryAction = { showAddProductSheet = true }
                        )
                    } else {
                        AppSearchField(
                            value = productSearchQuery,
                            onValueChange = { q ->
                                onUpdateActiveWindow { it.copy(productSearchQuery = q) }
                            },
                            placeholder = "ابحث عن صنف بالاسم أو النوع...",
                            testTag = "pos_product_search_input",
                            compact = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (filteredProducts.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Rounded.PointOfSale,
                                title = "لا توجد أصناف مطابقة للبحث",
                                subtitle = "جرّب البحث بكلمة أخرى أو امسح خانة البحث.",
                                primaryActionLabel = "مسح البحث",
                                onPrimaryAction = {
                                    onUpdateActiveWindow { it.copy(productSearchQuery = "") }
                                }
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 136.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(
                                    bottom = if (cartItems.isNotEmpty()) 82.dp else 14.dp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                items(filteredProducts, key = { it.id }) { product ->
                                    PoultryProductCard(
                                        product = product,
                                        saleType = saleType,
                                        invoiceKind = invoiceKind,
                                        currency = store.currency,
                                        showCost = backupPrefs.showCostInPos,
                                        onTap = { selectedProductForScale = product },
                                        onEdit = { editingProduct = product }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Sticky Floating Cart Bar
        AnimatedVisibility(
            visible = cartItems.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val (totalMoney, totalKg, totalBirds) = remember(cartItems) {
                var money = 0.0
                var kg = 0.0
                var birds = 0L
                for (item in cartItems) {
                    money += item.lineTotal
                    kg += item.netWeightKg
                    birds += item.birdCount
                }
                Triple(money, kg, birds)
            }
            val cartBarColor = when {
                invoiceKind == InvoiceKind.PURCHASE -> SupplierTeal
                saleType == SaleType.WHOLESALE -> AmberWholesale
                else -> EmeraldDeep
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 5.dp,
                color = cartBarColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { setShowCheckoutSheet(true) }
                    .testTag("open_checkout_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${cartItems.size} بند • $totalBirds فرخة • ${formatWeight(totalKg)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatMoney(totalMoney, store.currency),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        activeCustomer?.let { cust ->
                            Text(
                                text = "${cust.name} • ${formatBalanceStatus(cust.debtBalance, store.currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (invoiceKind == InvoiceKind.PURCHASE) "إتمام الشراء" else "إتمام البيع",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cartBarColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    // Weight & Crate Calculator Sheet (for adding a product or editing a cart line)
    selectedProductForScale?.let { prod ->
        WeighingCalculatorSheet(
            productName = prod.name,
            initialPricePerKg = prod.priceFor(saleType, invoiceKind),
            saleType = saleType,
            invoiceKind = invoiceKind,
            defaultCrateWeightKg = store.defaultCrateWeightKg,
            currency = store.currency,
            existingItem = null,
            onConfirm = { birds, crates, tarePerCrate, grossKg, tareKg, netKg, price ->
                onAddCartItem(prod, birds, crates, tarePerCrate, grossKg, tareKg, netKg, price)
                selectedProductForScale = null
                setShowCheckoutSheet(true)
            },
            onDismiss = { selectedProductForScale = null }
        )
    }

    editingCartItem?.let { item ->
        WeighingCalculatorSheet(
            productName = item.productName,
            initialPricePerKg = item.pricePerKg,
            saleType = saleType,
            invoiceKind = invoiceKind,
            defaultCrateWeightKg = item.tarePerCrateKg.takeIf { it > 0 } ?: store.defaultCrateWeightKg,
            currency = store.currency,
            existingItem = item,
            onConfirm = { birds, crates, tarePerCrate, grossKg, tareKg, netKg, price ->
                onUpdateCartItem(
                    item.copy(
                        birdCount = birds,
                        crateCount = crates,
                        tarePerCrateKg = tarePerCrate,
                        grossWeightKg = grossKg,
                        tareWeightKg = tareKg,
                        netWeightKg = netKg,
                        pricePerKg = price
                    )
                )
                editingCartItem = null
            },
            onDismiss = { editingCartItem = null }
        )
    }

    if (showCheckoutSheet) {
        CheckoutSheet(
            windows = resolvedWindows,
            activeWindow = activeWindow,
            onSelectWindow = onSelectWindow,
            onUpdateWindow = onUpdateActiveWindow,
            store = store,
            cartItems = cartItems,
            customers = orderedCustomers,
            invoices = invoices,
            payments = payments,
            selectedCustomer = activeCustomer,
            onCustomerChange = { onSelectedCustomerIdChange(it?.id) },
            onOpenAddCustomer = { showAddCustomerSheet = true },
            onAddMoreProduct = { setShowCheckoutSheet(false) },
            saleType = saleType,
            invoiceKind = invoiceKind,
            onInvoiceKindChange = onInvoiceKindChange,
            currency = store.currency,
            isBusy = isBusy,
            onEditItem = { item ->
                editingCartItem = item
            },
            onRemoveItem = onRemoveCartItem,
            onClearCart = {
                onClearCart()
            },
            onPrintCustomerPdf = onPrintCustomerPdf,
            onShareCustomerWhatsapp = onShareCustomerWhatsapp,
            onSendCustomerTelegram = onSendCustomerTelegram,
            onOpenInvoice = onOpenInvoice,
            onEditInvoice = onEditInvoice,
            onOpenPayment = onOpenPayment,
            onComplete = { cust, method, discount, paid, notes ->
                onCompleteSale(cust, method, discount, paid, notes, invoiceKind) {
                    setShowCheckoutSheet(false)
                }
            },
            onDismiss = { setShowCheckoutSheet(false) }
        )
    }

    if (showAddCustomerSheet) {
        CustomerEditorSheet(
            existing = null,
            currency = store.currency,
            initialType = when {
                invoiceKind == InvoiceKind.PURCHASE -> CustomerType.SUPPLIER
                saleType == SaleType.WHOLESALE -> CustomerType.WHOLESALE
                else -> CustomerType.RETAIL
            },
            useDialog = true,
            isSaving = isBusy,
            onSave = { newCust ->
                onSaveCustomerAndSelect(newCust) { newId ->
                    if (newId.isNotBlank()) onSelectedCustomerIdChange(newId)
                    showAddCustomerSheet = false
                }
            },
            onDelete = null,
            onDismiss = { showAddCustomerSheet = false }
        )
    }

    posInspectingCustomer?.let { targetCust ->
        val latestCust = customers.firstOrNull { it.id == targetCust.id } ?: targetCust
        CustomerAccountDetailSheet(
            customer = latestCust,
            store = store,
            invoices = invoices.filter { it.customerId == latestCust.id },
            payments = payments.filter { it.customerId == latestCust.id },
            onPrintPdf = { onPrintCustomerPdf(latestCust) },
            onSendWhatsappPdf = { onShareCustomerWhatsapp(latestCust) },
            onSendTelegramPdf = { onSendCustomerTelegram(latestCust) },
            onOpenInvoice = { inv ->
                posInspectingCustomer = null
                onOpenInvoice(inv)
            },
            onEditInvoice = { inv ->
                posInspectingCustomer = null
                onEditInvoice(inv)
            },
            onOpenPayment = { p ->
                posInspectingCustomer = null
                onOpenPayment(p)
            },
            onCollectPayment = null,
            backToInvoiceLabel = if (invoiceKind == InvoiceKind.PURCHASE) "رجوع لفاتورة الشراء" else "رجوع لفاتورة البيع",
            onDismiss = { posInspectingCustomer = null }
        )
    }

    if (showAddProductSheet || editingProduct != null) {
        ProductEditorSheet(
            existing = editingProduct,
            currency = store.currency,
            onSave = { prod ->
                onSaveProduct(prod) {
                    showAddProductSheet = false
                    editingProduct = null
                }
            },
            onDelete = editingProduct?.let { ep ->
                { id ->
                    onDeleteProduct(id)
                    editingProduct = null
                }
            },
            onDismiss = {
                showAddProductSheet = false
                editingProduct = null
            }
        )
    }

    if (showBulkPriceSheet) {
        BulkPriceEditorSheet(
            products = products,
            currency = store.currency,
            onSave = { updated ->
                onBulkUpdatePrices(updated) {
                    showBulkPriceSheet = false
                }
            },
            onDismiss = { showBulkPriceSheet = false }
        )
    }
}

@Composable
private fun PoultryProductCard(
    product: PoultryProduct,
    saleType: SaleType,
    invoiceKind: InvoiceKind,
    currency: String,
    showCost: Boolean,
    onTap: () -> Unit,
    onEdit: () -> Unit
) {
    val activePrice = product.priceFor(saleType, invoiceKind)
    val isLowStock = product.stockBirds <= product.lowStockBirds
    val isPurchase = invoiceKind == InvoiceKind.PURCHASE
    val accentColor = when {
        isPurchase -> SupplierTeal
        saleType == SaleType.WHOLESALE -> AmberWholesale
        else -> MaterialTheme.colorScheme.primary
    }
    val accentBg = when {
        isPurchase -> SupplierTeal.copy(alpha = 0.13f)
        saleType == SaleType.WHOLESALE -> AmberContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLowStock) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onTap() }
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusChip(
                    text = product.categoryEnum().labelAr,
                    tint = accentColor,
                    containerColor = accentBg,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onEdit() }
                        .testTag("edit_product_${product.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "تعديل ${product.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = if (isPurchase) "شراء: ${formatNumber(activePrice)} $currency/كجم"
                else "${formatNumber(activePrice)} $currency/كجم",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    isPurchase -> "بيع: ${formatNumber(product.wholesalePricePerKg)} جملة"
                    saleType == SaleType.WHOLESALE -> "قطاعي: ${formatNumber(product.retailPricePerKg)}"
                    else -> "جملة: ${formatNumber(product.wholesalePricePerKg)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            if (showCost && product.costPerKg > 0.0) {
                Text(
                    text = "تكلفة: ${formatNumber(product.costPerKg)} $currency",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(3.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${product.stockBirds} طائر",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatWeight(product.stockKg),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeighingCalculatorSheet(
    productName: String,
    initialPricePerKg: Double,
    saleType: SaleType,
    invoiceKind: InvoiceKind,
    defaultCrateWeightKg: Double,
    currency: String,
    existingItem: CartItem?,
    onConfirm: (Long, Long, Double, Double, Double, Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var useCrates by remember(saleType, invoiceKind, existingItem) {
        mutableStateOf(
            if (existingItem != null) existingItem.crateCount > 0L
            else saleType == SaleType.WHOLESALE || invoiceKind == InvoiceKind.PURCHASE
        )
    }
    var birdsStr by remember(existingItem) {
        mutableStateOf(existingItem?.birdCount?.toString() ?: if (saleType == SaleType.WHOLESALE || invoiceKind == InvoiceKind.PURCHASE) "10" else "1")
    }
    var cratesStr by remember(existingItem) {
        mutableStateOf(existingItem?.crateCount?.takeIf { it > 0 }?.toString() ?: "1")
    }
    var tarePerCrateStr by remember(existingItem, defaultCrateWeightKg) {
        mutableStateOf(
            existingItem?.tarePerCrateKg?.takeIf { it > 0 }?.let(::formatInputNumber)
                ?: formatInputNumber(defaultCrateWeightKg)
        )
    }
    var grossOrNetStr by remember(existingItem) {
        mutableStateOf(
            existingItem?.let {
                formatInputNumber(if (it.crateCount > 0) it.grossWeightKg else it.netWeightKg)
            }.orEmpty()
        )
    }
    var priceStr by remember(initialPricePerKg) {
        mutableStateOf(formatInputNumber(initialPricePerKg))
    }

    val birds = parseLongInput(birdsStr) ?: 0L
    val crates = if (useCrates) (parseLongInput(cratesStr) ?: 0L) else 0L
    val tarePerCrate = if (useCrates) (parseNumberInput(tarePerCrateStr) ?: 0.0) else 0.0
    val rawWeight = parseNumberInput(grossOrNetStr) ?: 0.0
    val totalTare = roundWeight(crates * tarePerCrate)
    val netWeight = roundWeight(if (useCrates) (rawWeight - totalTare).coerceAtLeast(0.0) else rawWeight.coerceAtLeast(0.0))
    val grossWeight = if (useCrates) rawWeight else netWeight
    val pricePerKg = parseNumberInput(priceStr) ?: 0.0
    val avgPerBird = if (birds > 0 && netWeight > 0) netWeight / birds else 0.0
    val lineTotal = roundMoney(netWeight * pricePerKg)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Scale,
                    contentDescription = null,
                    tint = if (invoiceKind == InvoiceKind.PURCHASE) SupplierTeal else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = productName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            existingItem != null -> "تعديل البند في السلة"
                            invoiceKind == InvoiceKind.PURCHASE -> "حاسبة وزن الشراء الوارد (${invoiceKind.labelAr})"
                            else -> "حاسبة وزن الفراخ الحية (${saleType.labelAr})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", modifier = Modifier.size(18.dp))
                }
            }

            // Weighing mode toggle: Crates (Tare) vs Direct Net Weight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (!useCrates) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (!useCrates) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { useCrates = false }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            "وزن صافي مباشر",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (!useCrates) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (useCrates) AmberContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (useCrates) BorderStroke(1.dp, AmberWholesale) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { useCrates = true }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Text(
                            "بالأقفاص (قائم - فارغ)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (useCrates) AmberWholesale else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Main weight input + bird count (Compact)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PosCompactInputField(
                    value = grossOrNetStr,
                    onValueChange = { grossOrNetStr = it },
                    label = if (useCrates) "الوزن القائم (كجم)" else "الوزن الصافي (كجم)",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "weigh_input_kg",
                    modifier = Modifier.weight(1.2f)
                )
                PosCompactInputField(
                    value = birdsStr,
                    onValueChange = { birdsStr = it },
                    label = "عدد الطيور",
                    keyboardType = KeyboardType.Number,
                    testTag = "weigh_input_birds",
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Quick bird count chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val quickCounts = if (useCrates) listOf(10, 20, 30, 50) else listOf(1, 2, 3, 5)
                quickCounts.forEach { q ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { birdsStr = q.toString() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${localizeNumber(q)} طائر", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = useCrates) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PosCompactInputField(
                        value = cratesStr,
                        onValueChange = { cratesStr = it },
                        label = "عدد الأقفاص",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    PosCompactInputField(
                        value = tarePerCrateStr,
                        onValueChange = { tarePerCrateStr = it },
                        label = "وزن القفص الفارغ (كجم)",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            PosCompactInputField(
                value = priceStr,
                onValueChange = { priceStr = it },
                label = "سعر الكيلو ($currency) — قابل للتعديل",
                keyboardType = KeyboardType.Decimal,
                testTag = "weigh_input_price",
                modifier = Modifier.fillMaxWidth()
            )

            // Live Summary Card (Compact)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (useCrates) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الفارغ المخصوم (${localizeNumber(crates)} × ${formatNumber(tarePerCrate)})", style = MaterialTheme.typography.labelSmall)
                            Text("- ${formatWeight(totalTare)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الوزن الصافي", style = MaterialTheme.typography.labelMedium)
                        Text(formatWeight(netWeight), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                    if (avgPerBird > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("متوسط وزن الفرخة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatWeight(avgPerBird), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("الإجمالي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            formatMoney(lineTotal, currency),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onConfirm(birds, crates, tarePerCrate, grossWeight, totalTare, netWeight, pricePerKg)
                },
                enabled = netWeight > 0.0 && pricePerKg >= 0.0,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("confirm_weigh_add_button")
            ) {
                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (existingItem == null) "إضافة إلى الفاتورة" else "حفظ التعديل",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutSheet(
    windows: List<CashierWindowSession>,
    activeWindow: CashierWindowSession,
    onSelectWindow: (Int) -> Unit,
    onUpdateWindow: ((CashierWindowSession) -> CashierWindowSession) -> Unit,
    store: StoreSettings,
    cartItems: List<CartItem>,
    customers: List<Customer>,
    invoices: List<Invoice>,
    payments: List<CustomerPayment>,
    selectedCustomer: Customer?,
    onCustomerChange: (Customer?) -> Unit,
    onOpenAddCustomer: () -> Unit,
    onAddMoreProduct: () -> Unit,
    saleType: SaleType,
    invoiceKind: InvoiceKind,
    onInvoiceKindChange: (InvoiceKind) -> Unit,
    currency: String,
    isBusy: Boolean,
    onEditItem: (CartItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onPrintCustomerPdf: (Customer) -> Unit,
    onShareCustomerWhatsapp: (Customer) -> Unit,
    onSendCustomerTelegram: (Customer) -> Unit,
    onOpenInvoice: (Invoice) -> Unit,
    onEditInvoice: (Invoice) -> Unit,
    onOpenPayment: (CustomerPayment) -> Unit,
    onComplete: (Customer?, PaymentMethod, Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inspectingCustomer by remember { mutableStateOf<Customer?>(null) }
    var customerExpanded by remember(activeWindow.index) { mutableStateOf(false) }
    var showDueDatePicker by remember(activeWindow.index) { mutableStateOf(false) }

    val paymentMethod = activeWindow.paymentMethod
    val paidStr = activeWindow.paidStr
    val notes = activeWindow.notes
    val dueDateMs = activeWindow.dueDateMs

    val isPurchase = invoiceKind == InvoiceKind.PURCHASE
    val accentColor = if (isPurchase) SupplierTeal else MaterialTheme.colorScheme.primary
    val subtotal = roundMoney(cartItems.sumOf { it.lineTotal })
    val totalAmount = subtotal
    val signedPrevBalance = roundMoney(selectedCustomer?.debtBalance ?: 0.0)
    val previousAbsoluteDue = if (isPurchase) {
        roundMoney((-signedPrevBalance).coerceAtLeast(0.0))
    } else {
        roundMoney(signedPrevBalance.coerceAtLeast(0.0))
    }
    val totalWithOld = roundMoney(totalAmount + previousAbsoluteDue)
    val maxPayable = if (selectedCustomer != null) totalWithOld else totalAmount
    val enteredPaid = when {
        paidStr.isNotBlank() -> roundMoney((parseNumberInput(paidStr) ?: 0.0).coerceIn(0.0, maxPayable))
        paymentMethod == PaymentMethod.CREDIT -> 0.0
        else -> totalAmount
    }
    val paidOnInvoice = roundMoney(enteredPaid.coerceAtMost(totalAmount))
    val remaining = roundMoney((totalAmount - paidOnInvoice).coerceAtLeast(0.0))
    val oldDebtPaid = if (selectedCustomer != null) roundMoney((enteredPaid - paidOnInvoice).coerceIn(0.0, previousAbsoluteDue)) else 0.0
    val finalSignedBalanceAfter = if (isPurchase) {
        roundMoney(signedPrevBalance - remaining + oldDebtPaid)
    } else {
        roundMoney((signedPrevBalance - oldDebtPaid + remaining).coerceAtLeast(0.0))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 4-window switcher directly inside Checkout sheet too
            if (windows.size > 1) {
                PosWindowsBar(
                    windows = windows,
                    activeWindowIndex = activeWindow.index,
                    onSelectWindow = onSelectWindow,
                    insideSheet = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPurchase) "مراجعة فاتورة الشراء" else "مراجعة الفاتورة (${saleType.labelAr})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "نافذة ${localizeNumber(activeWindow.index + 1)} • إتمام الفاتورة",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
                TextButton(
                    onClick = onClearCart,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("إفراغ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", modifier = Modifier.size(18.dp))
                }
            }

            // Kind quick toggle inside CheckoutSheet (Compact)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InvoiceKind.entries.forEach { kind ->
                    val sel = invoiceKind == kind
                    val chipTint = if (kind == InvoiceKind.PURCHASE) SupplierTeal else MaterialTheme.colorScheme.primary
                    Surface(
                        onClick = { onInvoiceKindChange(kind) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (sel) chipTint else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .testTag("checkout_kind_${kind.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = kind.labelAr,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Added Products Header + Compact Add Product Icon next to it
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "المنتجات المضافة (${localizeNumber(cartItems.size)})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        onClick = onAddMoreProduct,
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("checkout_add_product_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AddShoppingCart,
                                contentDescription = "إضافة منتج",
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = formatMoney(totalAmount, currency),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }

            // Editable cart items (Compact)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cartItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, top = 5.dp, bottom = 5.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.productName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${localizeNumber(item.birdCount)} طائر • ${formatWeight(item.netWeightKg)} × ${formatNumber(item.pricePerKg)} = ${formatMoney(item.lineTotal, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onEditItem(item) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "تعديل البند", modifier = Modifier.size(15.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onRemoveItem(item.localId) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف البند",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Customer / Supplier Picker + Compact Add Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { customerExpanded = true }
                        .testTag("checkout_customer_picker_field")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (selectedCustomer != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = selectedCustomer?.let { "${it.name} (${it.typeEnum().badgeAr})" }
                                ?: when {
                                    isPurchase -> "مورد نقدي (اضغط للاختيار)"
                                    saleType == SaleType.WHOLESALE -> "تاجر نقدي (اضغط للاختيار)"
                                    else -> "عميل نقدي (اختياري)"
                                },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (customerExpanded) {
                    SearchableCustomerPickerSheet(
                        title = if (isPurchase) "اختيار المورد / المزرعة" else "اختيار العميل / التاجر",
                        customers = customers,
                        currency = currency,
                        cashOptionLabel = if (isPurchase) "مورد نقدي (بدون حساب)" else "عميل / تاجر نقدي (بدون حساب)",
                        addNewOptionLabel = if (isPurchase) "إضافة مورد / عميل جديد" else "إضافة عميل / مورد جديد",
                        accentColor = accentColor,
                        onSelect = { cust ->
                            onCustomerChange(cust)
                            customerExpanded = false
                        },
                        onAddNew = {
                            customerExpanded = false
                            onOpenAddCustomer()
                        },
                        onDismiss = { customerExpanded = false }
                    )
                }

                Surface(
                    onClick = onOpenAddCustomer,
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("checkout_add_customer_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PersonAdd,
                            contentDescription = if (isPurchase) "إضافة مورد جديد" else "إضافة عميل جديد",
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("جديد", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accentColor)
                    }
                }
            }

            // Clickable Previous Account Balance Card (Compact)
            selectedCustomer?.let { cust ->
                val prevCardColor = when {
                    cust.debtBalance > 0.01 -> MaterialTheme.colorScheme.error
                    cust.debtBalance < -0.01 -> SupplierTeal
                    else -> MaterialTheme.colorScheme.primary
                }
                val custInvoiceCount = invoices.count { it.customerId == cust.id }
                Surface(
                    onClick = { inspectingCustomer = cust },
                    shape = RoundedCornerShape(10.dp),
                    color = prevCardColor.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, prevCardColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_previous_balance_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(prevCardColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "تفاصيل الحساب القديم",
                                tint = prevCardColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPurchase) "حساب المورد السابق ($custInvoiceCount فاتورة)" else "ما على العميل السابق ($custInvoiceCount فاتورة)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = prevCardColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = formatBalanceStatus(cust.debtBalance, currency),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = prevCardColor
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                                contentDescription = null,
                                tint = prevCardColor,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }

            // Payment method selector (Compact)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                PaymentMethod.entries.forEach { method ->
                    val selected = paymentMethod == method
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) accentColor else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                onUpdateWindow {
                                    it.copy(
                                        paymentMethod = method,
                                        paidStr = if (method == PaymentMethod.CREDIT) "0" else ""
                                    )
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = method.labelAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Balance & Paid Compact Inputs
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PosCompactInputField(
                    value = if (selectedCustomer != null) formatBalanceStatus(signedPrevBalance, currency) else "0",
                    onValueChange = {},
                    readOnly = true,
                    label = if (isPurchase) "رصيد المورد" else "رصيد العميل",
                    trailingContent = if (selectedCustomer != null) {
                        {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { inspectingCustomer = selectedCustomer }
                                    .testTag("checkout_field_old_balance_details"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                                    contentDescription = "تفاصيل الرصيد السابق",
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    } else null,
                    testTag = "checkout_customer_balance_field",
                    modifier = Modifier.weight(1f)
                )
                PosCompactInputField(
                    value = paidStr,
                    onValueChange = { v -> onUpdateWindow { it.copy(paidStr = v) } },
                    label = "المدفوع ($currency)",
                    placeholder = formatNumber(if (selectedCustomer != null && previousAbsoluteDue > 0.0) totalWithOld else totalAmount),
                    keyboardType = KeyboardType.Decimal,
                    testTag = "checkout_paid_input",
                    modifier = Modifier.weight(1f)
                )
            }

            if (selectedCustomer != null && previousAbsoluteDue > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CompactChipButton(
                        text = "الكل (${formatNumber(totalWithOld)})",
                        selected = kotlin.math.abs(enteredPaid - totalWithOld) < 0.01,
                        accentColor = accentColor,
                        onClick = {
                            onUpdateWindow {
                                it.copy(
                                    paymentMethod = if (it.paymentMethod == PaymentMethod.CREDIT) PaymentMethod.CASH else it.paymentMethod,
                                    paidStr = formatInputNumber(totalWithOld)
                                )
                            }
                        },
                        testTag = "checkout_pay_all_with_old"
                    )
                    CompactChipButton(
                        text = "الفاتورة (${formatNumber(totalAmount)})",
                        selected = kotlin.math.abs(enteredPaid - totalAmount) < 0.01,
                        accentColor = accentColor,
                        onClick = {
                            onUpdateWindow {
                                it.copy(
                                    paymentMethod = if (it.paymentMethod == PaymentMethod.CREDIT) PaymentMethod.CASH else it.paymentMethod,
                                    paidStr = formatInputNumber(totalAmount)
                                )
                            }
                        },
                        testTag = "checkout_pay_invoice_only"
                    )
                    CompactChipButton(
                        text = "آجل (0)",
                        selected = enteredPaid <= 0.0,
                        accentColor = accentColor,
                        onClick = {
                            onUpdateWindow {
                                it.copy(paymentMethod = PaymentMethod.CREDIT, paidStr = "0")
                            }
                        },
                        testTag = "checkout_pay_credit"
                    )
                }
            }

            PosCompactInputField(
                value = notes,
                onValueChange = { v -> onUpdateWindow { it.copy(notes = v) } },
                label = "ملاحظات الفاتورة (اختياري)",
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )

            // Final total summary (Compact)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isPurchase) "إجمالي الشراء" else "إجمالي الفاتورة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            formatMoney(totalAmount, currency),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                    selectedCustomer?.let { cust ->
                        val prevColor = when {
                            signedPrevBalance > 0.01 -> MaterialTheme.colorScheme.error
                            signedPrevBalance < -0.01 -> SupplierTeal
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { inspectingCustomer = cust }
                                .padding(vertical = 2.dp)
                                .testTag("checkout_summary_old_debt_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الرصيد السابق ◀",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = prevColor
                            )
                            Text(
                                text = formatBalanceStatus(signedPrevBalance, currency),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = prevColor
                            )
                        }
                        if (previousAbsoluteDue > 0.0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("المطلوب الكلي", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                Text(formatMoney(totalWithOld, currency), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = accentColor)
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isPurchase) "المدفوع للمورد" else "المدفوع الآن", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        Text(formatMoney(enteredPaid, currency), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    if (oldDebtPaid > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المسدد من السابق", style = MaterialTheme.typography.labelSmall, color = accentColor)
                            Text("- ${formatMoney(oldDebtPaid, currency)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accentColor)
                        }
                    }
                    if (remaining > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isPurchase) "المتبقي للمورد (آجل)" else "المتبقي (آجل)", style = MaterialTheme.typography.labelSmall, color = if (isPurchase) SupplierTeal else MaterialTheme.colorScheme.error)
                            Text(formatMoney(remaining, currency), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (isPurchase) SupplierTeal else MaterialTheme.colorScheme.error)
                        }
                    }
                    selectedCustomer?.let {
                        val afterColor = when {
                            finalSignedBalanceAfter > 0.01 -> MaterialTheme.colorScheme.error
                            finalSignedBalanceAfter < -0.01 -> SupplierTeal
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("صافي الرصيد بعد الفاتورة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            Text(formatBalanceStatus(finalSignedBalanceAfter, currency), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = afterColor)
                        }
                    }
                }
            }

            if (!isPurchase && (remaining > 0.0 || (selectedCustomer != null && finalSignedBalanceAfter > 0.01))) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (dueDateMs != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else AmberWholesale.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (dueDateMs != null) MaterialTheme.colorScheme.primary else AmberWholesale,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = dueDateMs?.let { "تحصيل: ${formatDueDateArabic(it)}" } ?: "موعد تحصيل المتبقي",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (dueDateMs != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (dueDateMs != null) {
                                Text(
                                    text = "مسح",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onUpdateWindow { it.copy(dueDateMs = null) } }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            listOf(
                                1 to "غداً",
                                3 to "3 أيام",
                                7 to "أسبوع",
                                15 to "15 يوم",
                                30 to "شهر"
                            ).forEach { (days, label) ->
                                val targetMs = addDaysFromTodayStartMs(days)
                                CompactChipButton(
                                    text = label,
                                    selected = dueDateMs == targetMs,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onUpdateWindow { it.copy(dueDateMs = targetMs) } },
                                    testTag = "checkout_due_${days}d"
                                )
                            }
                            CompactChipButton(
                                text = "مخصص",
                                selected = false,
                                accentColor = MaterialTheme.colorScheme.primary,
                                icon = Icons.Rounded.CalendarMonth,
                                onClick = { showDueDatePicker = true },
                                testTag = "checkout_due_custom"
                            )
                        }
                    }
                }
            }

            val hasRealCustomer = selectedCustomer != null && selectedCustomer.id.isNotBlank()
            val isCreditSaleWithoutCustomer = !isPurchase && !hasRealCustomer &&
                (remaining > 0.009 || paymentMethod == PaymentMethod.CREDIT)

            if (isCreditSaleWithoutCustomer) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("credit_sale_requires_customer_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (remaining > 0.009) {
                                "لا يمكن إتمام البيع الآجل دون اختيار عميل مسجل (${formatMoney(remaining, currency)})."
                            } else {
                                "لا يمكن إتمام البيع الآجل دون اختيار عميل مسجل."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { customerExpanded = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("credit_sale_pick_customer_button")
                            ) {
                                Text("اختيار عميل", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenAddCustomer,
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("credit_sale_add_customer_button")
                            ) {
                                Text("عميل جديد", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
            } else if (isPurchase && remaining > 0.0 && !hasRealCustomer) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AmberContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "تنبيه: يفضل اختيار مورد لتسجيل المتبقي له (${formatMoney(remaining, currency)}).",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWholesale,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val hasAnyRemaining = !isPurchase && (remaining > 0.0 || (hasRealCustomer && finalSignedBalanceAfter > 0.01))
                    val finalNotes = if (hasAnyRemaining) {
                        appendDueDateNote(notes, dueDateMs)
                    } else {
                        notes.trim()
                    }
                    onComplete(selectedCustomer, paymentMethod, 0.0, enteredPaid, finalNotes)
                },
                enabled = !isBusy && cartItems.isNotEmpty() && !isCreditSaleWithoutCustomer,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (isPurchase) SupplierTeal else EmeraldVibrant),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("complete_sale_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isCreditSaleWithoutCustomer -> "اختر عميلاً لإتمام البيع الآجل"
                            isPurchase -> "إتمام فاتورة الشراء وإضافة للمخزون"
                            else -> "إتمام البيع وحفظ نسخة تلقائية"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    if (showDueDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDateMs ?: addDaysFromTodayStartMs(7)
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { picked ->
                            onUpdateWindow { it.copy(dueDateMs = picked) }
                        }
                        showDueDatePicker = false
                    }
                ) { Text("اختيار الموعد") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    inspectingCustomer?.let { targetCust ->
        val latestCust = customers.firstOrNull { it.id == targetCust.id } ?: targetCust
        CustomerAccountDetailSheet(
            customer = latestCust,
            store = store,
            invoices = invoices.filter { it.customerId == latestCust.id },
            payments = payments.filter { it.customerId == latestCust.id },
            onPrintPdf = { onPrintCustomerPdf(latestCust) },
            onSendWhatsappPdf = { onShareCustomerWhatsapp(latestCust) },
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
            onCollectPayment = null,
            backToInvoiceLabel = "رجوع للفاتورة الحالية",
            onDismiss = { inspectingCustomer = null }
        )
    }
}

@Composable
private fun PosWindowsBar(
    windows: List<CashierWindowSession>,
    activeWindowIndex: Int,
    onSelectWindow: (Int) -> Unit,
    insideSheet: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = if (insideSheet) RoundedCornerShape(10.dp) else RoundedCornerShape(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (insideSheet) "checkout_windows_bar" else "cashier_windows_top_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (insideSheet) 4.dp else 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                windows.take(CashierViewModel.MAX_CASHIER_WINDOWS).forEach { win ->
                    val selected = win.index == activeWindowIndex
                    val hasItems = win.cartItems.isNotEmpty()
                    val hasDraft = !hasItems && win.hasPendingEdits
                    val activeAccent = if (win.invoiceKind == InvoiceKind.PURCHASE) {
                        SupplierTeal
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                    val totalAmount = remember(win.cartItems) {
                        win.cartItems.sumOf { it.lineTotal }
                    }
                    Surface(
                        shape = RoundedCornerShape(if (insideSheet) 8.dp else 10.dp),
                        color = when {
                            selected -> MaterialTheme.colorScheme.surface
                            hasItems || hasDraft -> MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                            else -> Color.Transparent
                        },
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (insideSheet) 34.dp else 36.dp)
                            .clip(RoundedCornerShape(if (insideSheet) 8.dp else 10.dp))
                            .clickable { onSelectWindow(win.index) }
                            .testTag("cashier_window_tab_${win.index + 1}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "نافذة ${localizeNumber(win.index + 1)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasItems) {
                                Text(
                                    text = "${localizeNumber(win.cartItems.size)} • ${formatNumber(totalAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onSurfaceVariant else activeAccent,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (hasDraft) {
                                Text(
                                    text = "قيد التعديل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeAccent,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            if (!insideSheet) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
            }
        }
    }
}

@Composable
private fun PosCompactInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    trailingContent: (@Composable () -> Unit)? = null,
    testTag: String? = null
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused && !readOnly) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Column(
        modifier = modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (focused && !readOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = if (readOnly) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
            border = BorderStroke(if (focused && !readOnly) 1.4.dp else 1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        maxLines = if (singleLine) 1 else 2,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused }
                    )
                }
                trailingContent?.invoke()
            }
        }
    }
}

@Composable
private fun CompactChipButton(
    text: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    testTag: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .height(28.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
