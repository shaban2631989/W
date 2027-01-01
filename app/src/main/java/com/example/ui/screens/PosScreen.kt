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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    activeWindowIndex: Int = 0,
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
    var showCheckoutSheet by remember(activeWindowIndex) { mutableStateOf(false) }
    var showAddCustomerSheet by remember { mutableStateOf(false) }
    var posCustomerExpanded by remember(activeWindowIndex) { mutableStateOf(false) }
    var posInspectingCustomer by remember { mutableStateOf<Customer?>(null) }
    var productSearchQuery by remember(activeWindowIndex) { mutableStateOf("") }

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top Compact Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = store.storeName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { onOpenBackupSettings() }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (isBackingUp) Icons.Rounded.Sync else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isBackingUp) "جاري النسخ..." else "نسخ ($activeChannelsCount)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (products.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showBulkPriceSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_bulk_prices_button")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الأسعار", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showAddProductSheet = true }
                        .testTag("pos_add_product_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "إضافة صنف",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Today KPI Row
            val isPurchaseMode = invoiceKind == InvoiceKind.PURCHASE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricPillCard(
                    label = if (isPurchaseMode) "مشتريات اليوم (${todayStats.third})" else "مبيعات اليوم (${todayStats.third})",
                    value = formatMoney(todayStats.first, store.currency),
                    icon = Icons.Rounded.Payments,
                    tint = if (isPurchaseMode) SupplierTeal else MaterialTheme.colorScheme.primary,
                    containerColor = if (isPurchaseMode) SupplierTeal.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    label = if (isPurchaseMode) "وزن المشتريات" else "وزن اليوم",
                    value = formatWeight(todayStats.second),
                    icon = Icons.Rounded.Scale,
                    tint = AmberWholesale,
                    containerColor = AmberContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Invoice Kind Toggle: فاتورة بيع vs فاتورة شراء
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val saleSel = invoiceKind == InvoiceKind.SALE
                Surface(
                    onClick = { onInvoiceKindChange(InvoiceKind.SALE) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (saleSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (saleSel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("invoice_kind_sale")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "فاتورة بيع",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (saleSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val purchaseSel = invoiceKind == InvoiceKind.PURCHASE
                Surface(
                    onClick = { onInvoiceKindChange(InvoiceKind.PURCHASE) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (purchaseSel) SupplierTeal else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (purchaseSel) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("invoice_kind_purchase")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "فاتورة شراء",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (purchaseSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Retail vs Wholesale Toggle (for SALE) OR Purchase Info Strip (for PURCHASE)
            if (invoiceKind == InvoiceKind.SALE) {
                SaleTypeToggle(
                    selected = saleType,
                    onSelect = onSaleTypeChange
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SupplierTeal.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SupplierTeal.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "شراء وارد من مورد: تضاف الكمية للمخزون ويتحدث سعر التكلفة وحساب المورد",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SupplierTeal,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Customer/Supplier Picker + Direct Add Button + Balance Badge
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
                    shape = RoundedCornerShape(14.dp),
                    color = barBgColor,
                    border = BorderStroke(1.dp, barBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pos_customer_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { posCustomerExpanded = true }
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = when {
                                    isPurchaseMode -> SupplierTeal
                                    activeCustomer != null -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeCustomer?.let { "${it.name} (${it.typeEnum().badgeAr})" }
                                        ?: when {
                                            isPurchaseMode -> "مورد نقدي (اضغط للاختيار)"
                                            saleType == SaleType.WHOLESALE -> "تاجر نقدي (اضغط للاختيار)"
                                            else -> "عميل نقدي (اضغط للاختيار)"
                                        },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeCustomer == null) {
                                    Text(
                                        text = if (isPurchaseMode) "اختر مورداً أو أضف مورداً جديداً" else "اختر عميلاً أو أضف عميلاً جديداً",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "اختيار العميل أو المورد",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                                shape = RoundedCornerShape(10.dp),
                                color = badgeTint.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pos_old_balance_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = formatBalanceStatus(custBal, store.currency),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = badgeTint
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                                        contentDescription = "عرض تفاصيل الحساب",
                                        tint = badgeTint,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { showAddCustomerSheet = true },
                            shape = RoundedCornerShape(10.dp),
                            color = (if (isPurchaseMode) SupplierTeal else MaterialTheme.colorScheme.primary).copy(alpha = 0.14f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .testTag("pos_quick_add_customer_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = if (isPurchaseMode) "إضافة مورد جديد" else "إضافة عميل جديد",
                                    tint = if (isPurchaseMode) SupplierTeal else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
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

            Spacer(modifier = Modifier.height(10.dp))

            // Section Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isPurchaseMode) "اختر الصنف للوزن والشراء" else "اختر الصنف للوزن والبيع",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "اضغط ✎ للتعديل السريع",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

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
                            onValueChange = { productSearchQuery = it },
                            placeholder = "ابحث عن صنف بالاسم أو النوع...",
                            testTag = "pos_product_search_input"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (filteredProducts.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Rounded.PointOfSale,
                                title = "لا توجد أصناف مطابقة للبحث",
                                subtitle = "جرّب البحث بكلمة أخرى أو امسح خانة البحث.",
                                primaryActionLabel = "مسح البحث",
                                onPrimaryAction = { productSearchQuery = "" }
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 152.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(
                                    bottom = if (cartItems.isNotEmpty()) 104.dp else 20.dp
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
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 6.dp,
                color = cartBarColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCheckoutSheet = true }
                    .testTag("open_checkout_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${cartItems.size} بند • $totalBirds فرخة • ${formatWeight(totalKg)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatMoney(totalMoney, store.currency),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (invoiceKind == InvoiceKind.PURCHASE) "إتمام الشراء" else "إتمام البيع",
                            style = MaterialTheme.typography.labelLarge,
                            color = cartBarColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                showCheckoutSheet = true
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
            windowLabel = "نافذة ${activeWindowIndex + 1}",
            store = store,
            cartItems = cartItems,
            customers = orderedCustomers,
            invoices = invoices,
            payments = payments,
            selectedCustomer = activeCustomer,
            onCustomerChange = { onSelectedCustomerIdChange(it?.id) },
            onOpenAddCustomer = { showAddCustomerSheet = true },
            onAddMoreProduct = { showCheckoutSheet = false },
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
                onSelectedCustomerIdChange(null)
                showCheckoutSheet = false
            },
            onPrintCustomerPdf = onPrintCustomerPdf,
            onShareCustomerWhatsapp = onShareCustomerWhatsapp,
            onSendCustomerTelegram = onSendCustomerTelegram,
            onOpenInvoice = onOpenInvoice,
            onEditInvoice = onEditInvoice,
            onOpenPayment = onOpenPayment,
            onComplete = { cust, method, discount, paid, notes ->
                onCompleteSale(cust, method, discount, paid, notes, invoiceKind) {
                    onSelectedCustomerIdChange(null)
                    showCheckoutSheet = false
                }
            },
            onDismiss = { showCheckoutSheet = false }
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
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLowStock) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onTap() }
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_product_${product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "تعديل ${product.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isPurchase) "شراء: ${formatNumber(activePrice)} $currency / كجم"
                else "${formatNumber(activePrice)} $currency / كجم",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Text(
                text = when {
                    isPurchase -> "بيع: ${formatNumber(product.wholesalePricePerKg)} جملة"
                    saleType == SaleType.WHOLESALE -> "قطاعي: ${formatNumber(product.retailPricePerKg)}"
                    else -> "جملة: ${formatNumber(product.wholesalePricePerKg)}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (showCost && product.costPerKg > 0.0) {
                Text(
                    text = "تكلفة: ${formatNumber(product.costPerKg)} $currency",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(6.dp))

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
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Scale,
                    contentDescription = null,
                    tint = if (invoiceKind == InvoiceKind.PURCHASE) SupplierTeal else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = productName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = when {
                            existingItem != null -> "تعديل البند في السلة"
                            invoiceKind == InvoiceKind.PURCHASE -> "حاسبة وزن الشراء الوارد (${invoiceKind.labelAr})"
                            else -> "حاسبة وزن الفراخ الحية (${saleType.labelAr})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Weighing mode toggle: Crates (Tare) vs Direct Net Weight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!useCrates) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (!useCrates) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { useCrates = false }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                        Text(
                            "وزن صافي مباشر",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!useCrates) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (useCrates) AmberContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (useCrates) BorderStroke(1.dp, AmberWholesale) else null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { useCrates = true }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                        Text(
                            "بالأقفاص (قائم - فارغ)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (useCrates) AmberWholesale else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Main weight input + bird count
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = grossOrNetStr,
                    onValueChange = { grossOrNetStr = it },
                    label = { Text(if (useCrates) "الوزن القائم (كجم)" else "الوزن الصافي (كجم)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("weigh_input_kg")
                )
                OutlinedTextField(
                    value = birdsStr,
                    onValueChange = { birdsStr = it },
                    label = { Text("عدد الطيور") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("weigh_input_birds")
                )
            }

            // Quick bird count chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val quickCounts = if (useCrates) listOf(10, 20, 30, 50) else listOf(1, 2, 3, 5)
                quickCounts.forEach { q ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { birdsStr = q.toString() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("${localizeNumber(q)} طائر", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = useCrates) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cratesStr,
                        onValueChange = { cratesStr = it },
                        label = { Text("عدد الأقفاص") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tarePerCrateStr,
                        onValueChange = { tarePerCrateStr = it },
                        label = { Text("وزن القفص الفارغ (كجم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = priceStr,
                onValueChange = { priceStr = it },
                label = { Text("سعر الكيلو ($currency) — قابل للتعديل") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weigh_input_price")
            )

            // Live Summary Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (useCrates) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الفارغ المخصوم (${localizeNumber(crates)} × ${formatNumber(tarePerCrate)})", style = MaterialTheme.typography.bodySmall)
                            Text("- ${formatWeight(totalTare)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الوزن الصافي", style = MaterialTheme.typography.titleSmall)
                        Text(formatWeight(netWeight), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                    if (avgPerBird > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("متوسط وزن الفرخة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatWeight(avgPerBird), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي", style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatMoney(lineTotal, currency),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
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
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_weigh_add_button")
            ) {
                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (existingItem == null) "إضافة إلى الفاتورة" else "حفظ التعديل",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutSheet(
    windowLabel: String,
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
    var customerExpanded by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paidStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDateMs by remember { mutableStateOf<Long?>(null) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    val isPurchase = invoiceKind == InvoiceKind.PURCHASE
    val accentColor = if (isPurchase) SupplierTeal else MaterialTheme.colorScheme.primary
    val subtotal = roundMoney(cartItems.sumOf { it.lineTotal })
    val totalAmount = subtotal
    val signedPrevBalance = roundMoney(selectedCustomer?.debtBalance ?: 0.0)
    // For SALE: previous debt is positive debtBalance (> 0). For PURCHASE: previous credit owed to supplier is negative debtBalance (< 0 -> positive due).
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = accentColor)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPurchase) "مراجعة فاتورة الشراء" else "مراجعة الفاتورة (${saleType.labelAr})",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$windowLabel • إتمام الفاتورة",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
                TextButton(onClick = onClearCart) {
                    Text("إفراغ", color = MaterialTheme.colorScheme.error)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Kind quick toggle inside CheckoutSheet too
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InvoiceKind.entries.forEach { kind ->
                    val sel = invoiceKind == kind
                    val chipTint = if (kind == InvoiceKind.PURCHASE) SupplierTeal else MaterialTheme.colorScheme.primary
                    Surface(
                        onClick = { onInvoiceKindChange(kind) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (sel) chipTint else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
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

            // Editable cart items
            cartItems.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${localizeNumber(item.birdCount)} طائر • صافي ${formatWeight(item.netWeightKg)} × ${formatNumber(item.pricePerKg)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                formatMoney(item.lineTotal, currency),
                                style = MaterialTheme.typography.labelLarge,
                                color = accentColor
                            )
                        }
                        IconButton(onClick = { onEditItem(item) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل البند", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onRemoveItem(item.localId) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف البند",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onAddMoreProduct,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = accentColor.copy(alpha = 0.08f),
                    contentColor = accentColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("checkout_add_product_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddShoppingCart,
                    contentDescription = "أضف منتج",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "أضف منتج",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Customer / Supplier Picker + Direct Add Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { customerExpanded = true }
                        .testTag("checkout_customer_picker_field")
                ) {
                    OutlinedTextField(
                        value = selectedCustomer?.let { "${it.name} (${it.typeEnum().badgeAr})" }
                            ?: when {
                                isPurchase -> "مورد نقدي (اضغط للاختيار)"
                                saleType == SaleType.WHOLESALE -> "تاجر نقدي (اضغط للاختيار)"
                                else -> "عميل نقدي (اختياري)"
                            },
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text(if (isPurchase) "المورد / المزرعة" else "العميل / التاجر") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null) },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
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

                OutlinedButton(
                    onClick = onOpenAddCustomer,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .testTag("checkout_add_customer_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = if (isPurchase) "إضافة مورد جديد" else "إضافة عميل جديد", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("جديد", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Clickable Previous Account Balance Card
            selectedCustomer?.let { cust ->
                val prevCardColor = when {
                    cust.debtBalance > 0.01 -> MaterialTheme.colorScheme.error
                    cust.debtBalance < -0.01 -> SupplierTeal
                    else -> MaterialTheme.colorScheme.primary
                }
                val custInvoiceCount = invoices.count { it.customerId == cust.id }
                Surface(
                    onClick = { inspectingCustomer = cust },
                    shape = RoundedCornerShape(14.dp),
                    color = prevCardColor.copy(alpha = 0.1f),
                    border = BorderStroke(1.2.dp, prevCardColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_previous_balance_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(prevCardColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "تفاصيل الحساب القديم",
                                tint = prevCardColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPurchase) "حساب المورد السابق" else "ما على العميل (حساب قديم)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = prevCardColor
                            )
                            Text(
                                text = "اضغط لعرض التفاصيل ($custInvoiceCount فاتورة سابقة) والرجوع للفاتورة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatBalanceStatus(cust.debtBalance, currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = prevCardColor
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "عرض التفاصيل",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = prevCardColor
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                                    contentDescription = null,
                                    tint = prevCardColor,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Payment method selector
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PaymentMethod.entries.forEach { method ->
                    val selected = paymentMethod == method
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) accentColor else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                paymentMethod = method
                                paidStr = if (method == PaymentMethod.CREDIT) "0" else ""
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = method.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = if (selectedCustomer != null) formatBalanceStatus(signedPrevBalance, currency) else "0",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (isPurchase) "رصيد المورد" else "رصيد العميل") },
                    trailingIcon = if (selectedCustomer != null) {
                        {
                            IconButton(
                                onClick = { inspectingCustomer = selectedCustomer },
                                modifier = Modifier.testTag("checkout_field_old_balance_details")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                                    contentDescription = "تفاصيل الرصيد السابق",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("checkout_customer_balance_field")
                )
                OutlinedTextField(
                    value = paidStr,
                    onValueChange = { paidStr = it },
                    label = { Text("المدفوع ($currency)") },
                    placeholder = { Text(formatNumber(if (selectedCustomer != null && previousAbsoluteDue > 0.0) totalWithOld else totalAmount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("checkout_paid_input")
                )
            }

            if (selectedCustomer != null && previousAbsoluteDue > 0.0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = kotlin.math.abs(enteredPaid - totalWithOld) < 0.01,
                        onClick = {
                            if (paymentMethod == PaymentMethod.CREDIT) paymentMethod = PaymentMethod.CASH
                            paidStr = formatInputNumber(totalWithOld)
                        },
                        label = { Text("الفاتورة + السابق (${formatNumber(totalWithOld)})", maxLines = 1) },
                        modifier = Modifier.testTag("checkout_pay_all_with_old")
                    )
                    FilterChip(
                        selected = kotlin.math.abs(enteredPaid - totalAmount) < 0.01,
                        onClick = {
                            if (paymentMethod == PaymentMethod.CREDIT) paymentMethod = PaymentMethod.CASH
                            paidStr = formatInputNumber(totalAmount)
                        },
                        label = { Text("الفاتورة فقط (${formatNumber(totalAmount)})", maxLines = 1) },
                        modifier = Modifier.testTag("checkout_pay_invoice_only")
                    )
                    FilterChip(
                        selected = enteredPaid <= 0.0,
                        onClick = {
                            paymentMethod = PaymentMethod.CREDIT
                            paidStr = "0"
                        },
                        label = { Text("آجل (0)", maxLines = 1) },
                        modifier = Modifier.testTag("checkout_pay_credit")
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات الفاتورة (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Final total summary
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isPurchase) "إجمالي فاتورة الشراء" else "إجمالي الفاتورة الحالية", style = MaterialTheme.typography.titleMedium)
                        Text(
                            formatMoney(totalAmount, currency),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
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
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { inspectingCustomer = cust }
                                .padding(vertical = 4.dp)
                                .testTag("checkout_summary_old_debt_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الرصيد السابق (اضغط للتفاصيل ◀)",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = prevColor
                            )
                            Text(
                                text = formatBalanceStatus(signedPrevBalance, currency),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = prevColor
                            )
                        }
                        if (previousAbsoluteDue > 0.0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "المطلوب الكلي (الفاتورة + السابق)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = formatMoney(totalWithOld, currency),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accentColor
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (isPurchase) "إجمالي المدفوع للمورد" else "إجمالي المدفوع الآن", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                        Text(formatMoney(enteredPaid, currency), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                    if (oldDebtPaid > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المسدد من الحساب السابق", style = MaterialTheme.typography.bodySmall, color = accentColor)
                            Text(
                                "- ${formatMoney(oldDebtPaid, currency)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accentColor
                            )
                        }
                    }
                    if (remaining > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isPurchase) "المتبقي للمورد (آجل)" else "المتبقي (آجل الفاتورة)", style = MaterialTheme.typography.bodySmall, color = if (isPurchase) SupplierTeal else MaterialTheme.colorScheme.error)
                            Text(
                                formatMoney(remaining, currency),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isPurchase) SupplierTeal else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    selectedCustomer?.let {
                        val afterColor = when {
                            finalSignedBalanceAfter > 0.01 -> MaterialTheme.colorScheme.error
                            finalSignedBalanceAfter < -0.01 -> SupplierTeal
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "صافي الرصيد بعد الفاتورة",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = formatBalanceStatus(finalSignedBalanceAfter, currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = afterColor
                            )
                        }
                    }
                }
            }

            if (!isPurchase && (remaining > 0.0 || (selectedCustomer != null && finalSignedBalanceAfter > 0.01))) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (dueDateMs != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else AmberWholesale.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (dueDateMs != null) MaterialTheme.colorScheme.primary else AmberWholesale,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "موعد تحصيل المبلغ المتبقي",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            if (dueDateMs != null) {
                                TextButton(onClick = { dueDateMs = null }) {
                                    Text("مسح", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Text(
                            text = dueDateMs?.let { "تاريخ التحصيل: ${formatDueDateArabic(it)}" }
                                ?: "اختر موعد السداد لتفعيل التذكير التلقائي عند التأخر",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (dueDateMs != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                1 to "غداً",
                                3 to "بعد 3 أيام",
                                7 to "بعد أسبوع",
                                15 to "بعد 15 يوم",
                                30 to "بعد شهر"
                            ).forEach { (days, label) ->
                                val targetMs = addDaysFromTodayStartMs(days)
                                FilterChip(
                                    selected = dueDateMs == targetMs,
                                    onClick = { dueDateMs = targetMs },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("checkout_due_${days}d")
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = { showDueDatePicker = true },
                                label = { Text("تاريخ مخصص", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("checkout_due_custom")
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
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("credit_sale_requires_customer_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (remaining > 0.009) {
                                "لا يمكن استكمال فاتورة بيع أجل دون اختيار عميل حقيقي مسجل لتحميل المبلغ المتبقي (${formatMoney(remaining, currency)}) على حسابه."
                            } else {
                                "لا يمكن استكمال فاتورة بيع أجل دون اختيار عميل حقيقي مسجل."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { customerExpanded = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("credit_sale_pick_customer_button")
                            ) {
                                Text("اختيار عميل", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenAddCustomer,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("credit_sale_add_customer_button")
                            ) {
                                Text("عميل جديد", maxLines = 1)
                            }
                        }
                    }
                }
            } else if (isPurchase && remaining > 0.0 && !hasRealCustomer) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "تنبيه: يفضل اختيار مورد لتسجيل المبلغ المتبقي له (${formatMoney(remaining, currency)}) على حسابه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberWholesale,
                        modifier = Modifier.padding(10.dp)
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
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (isPurchase) SupplierTeal else EmeraldVibrant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("complete_sale_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isCreditSaleWithoutCustomer -> "اختر عميلاً لإتمام البيع الآجل"
                            isPurchase -> "إتمام فاتورة الشراء وإضافة للمخزون"
                            else -> "إتمام البيع وحفظ نسخة تلقائية"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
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
                            dueDateMs = picked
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
