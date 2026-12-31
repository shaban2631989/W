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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import com.example.data.Customer
import com.example.data.CustomerOverdueInfo
import com.example.data.CustomerPayment
import com.example.data.CustomerType
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceStatus
import com.example.data.OverdueStatus
import com.example.data.PaymentKind
import com.example.data.PaymentMethod
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.data.computeOverdueReminders
import com.example.data.formatBalanceStatus
import com.example.data.formatDateTime
import com.example.data.formatDueDateDisplay
import com.example.data.formatInputNumber
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.formatWeight
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.data.parseNumberInput
import com.example.ui.components.CustomerEditorSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.StatusChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen

private val SupplierTeal = Color(0xFF0D9488)
private val SupplierTealContainer = Color(0xFFCCFBF1)

private enum class CustomerFilter(val label: String) {
    ALL("الكل"),
    SUPPLIER("الموردون"),
    WHOLESALE("تجار جملة"),
    RETAIL("قطاعي"),
    OVERDUE("متأخرون"),
    DEBT("عليهم لنا"),
    SUPPLIER_DEBT("لهم عندنا")
}

@Composable
fun CustomersScreen(
    store: StoreSettings,
    customersState: UiState<List<Customer>>,
    invoices: List<Invoice>,
    payments: List<CustomerPayment>,
    overdueGraceDays: Int = 7,
    overdueReminders: List<CustomerOverdueInfo>? = null,
    onSaveCustomer: (Customer, () -> Unit) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onRecordPartyPayment: (Customer, Double, PaymentMethod, PaymentKind, String, () -> Unit) -> Unit,
    onPrintStatementPdf: (Customer) -> Unit,
    onShareStatementWhatsapp: (Customer) -> Unit,
    onSendStatementTelegram: (Customer) -> Unit,
    onOpenInvoice: (Invoice) -> Unit = {},
    onEditInvoice: (Invoice) -> Unit = {},
    onOpenPayment: ((CustomerPayment) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(CustomerFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchField by remember { mutableStateOf(false) }
    var showFilterDropdown by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var addInitialType by remember { mutableStateOf(CustomerType.WHOLESALE) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var payingCustomer by remember { mutableStateOf<Customer?>(null) }
    var viewingCustomer by remember { mutableStateOf<Customer?>(null) }

    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val resolvedOverdueReminders = overdueReminders ?: remember(customers, invoices, payments, overdueGraceDays) {
        computeOverdueReminders(customers, invoices, payments, overdueGraceDays)
    }
    val overdueMap = remember(resolvedOverdueReminders) {
        resolvedOverdueReminders.associateBy { it.customer.id }
    }
    val overdueCount = remember(overdueMap) { overdueMap.values.count { it.status == OverdueStatus.OVERDUE } }
    val filtered = remember(customers, filter, overdueMap, searchQuery) {
        val byTab = when (filter) {
            CustomerFilter.ALL -> customers
            CustomerFilter.SUPPLIER -> customers.filter { it.typeEnum() == CustomerType.SUPPLIER }
            CustomerFilter.WHOLESALE -> customers.filter { it.typeEnum() == CustomerType.WHOLESALE }
            CustomerFilter.RETAIL -> customers.filter { it.typeEnum() == CustomerType.RETAIL }
            CustomerFilter.OVERDUE -> customers.filter { overdueMap[it.id]?.status == OverdueStatus.OVERDUE }
            CustomerFilter.DEBT -> customers.filter { it.debtBalance > 0.01 }
            CustomerFilter.SUPPLIER_DEBT -> customers.filter { it.debtBalance < -0.01 }
        }
        if (searchQuery.isBlank()) byTab
        else byTab.filter {
            matchesSearch(searchQuery, it.name, it.phone, it.typeEnum().badgeAr, it.notes)
        }
    }
    val (totalToCollect, totalToPaySuppliers, suppliersCount) = remember(customers) {
        var collect = 0.0
        var paySuppliers = 0.0
        var suppliers = 0
        for (c in customers) {
            if (c.debtBalance > 0.0) collect += c.debtBalance
            else if (c.debtBalance < 0.0) paySuppliers += -c.debtBalance
            if (c.typeEnum() == CustomerType.SUPPLIER) suppliers++
        }
        Triple(collect, paySuppliers, suppliers)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("العملاء والتجار والموردون", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "حسابات الجملة والقطاعي والموردين والاستيراد من جهات الاتصال",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!showSearchField && searchQuery.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSearchField = true }
                            .testTag("toggle_search_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "بحث",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                "ابحث بالاسم أو الهاتف...",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                searchQuery = ""
                                showSearchField = false
                            }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "إغلاق البحث",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("customers_search_input")
                    )
                }

                Box {
                    val activeFilterLabel = if (filter == CustomerFilter.OVERDUE && overdueCount > 0) {
                        "${filter.label} ($overdueCount)"
                    } else {
                        filter.label
                    }
                    OutlinedButton(
                        onClick = { showFilterDropdown = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_dropdown_button")
                    ) {
                        Text(
                            text = activeFilterLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showFilterDropdown,
                        onDismissRequest = { showFilterDropdown = false }
                    ) {
                        CustomerFilter.entries.forEach { f ->
                            val isSelected = filter == f
                            val labelText = if (f == CustomerFilter.OVERDUE && overdueCount > 0) {
                                "${f.label} ($overdueCount)"
                            } else {
                                f.label
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = labelText,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    filter = f
                                    showFilterDropdown = false
                                }
                            )
                        }
                    }
                }

                if (!showSearchField && searchQuery.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "لنا عند العملاء",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatMoney(totalToCollect, store.currency),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SupplierTealContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, SupplierTeal.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "علينا للموردين",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatMoney(totalToPaySuppliers, store.currency),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SupplierTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

        when (customersState) {
            is UiState.Loading -> Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            is UiState.Error -> EmptyStateCard(
                icon = Icons.Rounded.WarningAmber,
                title = "تعذر تحميل قائمة العملاء",
                subtitle = customersState.message
            )

            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Groups,
                        title = "لا يوجد عملاء أو موردون هنا",
                        subtitle = "أضف تجار الجملة أو عملاء القطاعي أو الموردين يدوياً أو من جهات الاتصال.",
                        primaryActionLabel = "إضافة عميل أو مورد جديد",
                        onPrimaryAction = {
                            addInitialType = if (filter == CustomerFilter.SUPPLIER) CustomerType.SUPPLIER else CustomerType.WHOLESALE
                            showAddSheet = true
                        }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { cust ->
                            val hasReceivableDebt = cust.debtBalance > 0.01
                            val hasSupplierPayable = cust.debtBalance < -0.01
                            val custType = cust.typeEnum()
                            val chipTint = when (custType) {
                                CustomerType.SUPPLIER -> SupplierTeal
                                CustomerType.WHOLESALE -> AmberWholesale
                                CustomerType.RETAIL -> MaterialTheme.colorScheme.primary
                            }
                            val chipBg = when (custType) {
                                CustomerType.SUPPLIER -> SupplierTealContainer
                                CustomerType.WHOLESALE -> AmberContainer
                                CustomerType.RETAIL -> MaterialTheme.colorScheme.primaryContainer
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { viewingCustomer = cust }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = cust.name,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                StatusChip(
                                                    text = custType.badgeAr,
                                                    tint = chipTint,
                                                    containerColor = chipBg
                                                )
                                                val overdueInfo: CustomerOverdueInfo? = overdueMap[cust.id]
                                                if (overdueInfo != null) {
                                                    val isLate = overdueInfo.status == OverdueStatus.OVERDUE
                                                    val isSoon = overdueInfo.status == OverdueStatus.DUE_SOON
                                                    val badgeTint = when {
                                                        isLate -> MaterialTheme.colorScheme.error
                                                        isSoon -> AmberWholesale
                                                        else -> MaterialTheme.colorScheme.primary
                                                    }
                                                    val badgeText = when {
                                                        isLate -> "متأخر ${overdueInfo.daysOverdue} يوم"
                                                        isSoon && overdueInfo.daysUntilDue == 0 -> "مستحق اليوم"
                                                        isSoon -> "خلال ${overdueInfo.daysUntilDue} يوم"
                                                        else -> "موعد: ${formatDueDateDisplay(overdueInfo.dueDateMs)}"
                                                    }
                                                    StatusChip(
                                                        text = badgeText,
                                                        tint = badgeTint,
                                                        containerColor = badgeTint.copy(alpha = 0.14f)
                                                    )
                                                }
                                            }
                                            if (cust.phone.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Rounded.Phone,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(13.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = cust.phone,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(onClick = { editingCustomer = cust }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل ${cust.name}")
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.surfaceContainerLow,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (hasSupplierPayable) "مستحق للمورد" else "الرصيد الحالي",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = formatBalanceStatus(cust.debtBalance, store.currency),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = when {
                                                    hasReceivableDebt -> MaterialTheme.colorScheme.error
                                                    hasSupplierPayable -> SupplierTeal
                                                    else -> MaterialTheme.colorScheme.primary
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (hasReceivableDebt || hasSupplierPayable) {
                                                IconButton(
                                                    onClick = { payingCustomer = cust },
                                                    modifier = Modifier.testTag("customer_pay_${cust.id}")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .background(
                                                                if (hasSupplierPayable) SupplierTeal else MaterialTheme.colorScheme.primary,
                                                                RoundedCornerShape(10.dp)
                                                            )
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Payments,
                                                            contentDescription = if (hasSupplierPayable) "صرف دفعة لـ ${cust.name}" else "تحصيل من ${cust.name}",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = { onShareStatementWhatsapp(cust) },
                                                modifier = Modifier.testTag("customer_send_pdf_${cust.id}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .background(
                                                            WhatsAppGreen.copy(alpha = 0.14f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.PictureAsPdf,
                                                        contentDescription = "إرسال PDF ${cust.name}",
                                                        tint = WhatsAppGreen,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onPrintStatementPdf(cust) },
                                                modifier = Modifier.testTag("customer_print_pdf_${cust.id}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .background(
                                                            MaterialTheme.colorScheme.primaryContainer,
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Print,
                                                        contentDescription = "طباعة كشف حساب ${cust.name} PDF",
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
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

        FloatingActionButton(
            onClick = {
                addInitialType = if (filter == CustomerFilter.SUPPLIER || filter == CustomerFilter.SUPPLIER_DEBT) {
                    CustomerType.SUPPLIER
                } else {
                    CustomerType.WHOLESALE
                }
                showAddSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("add_customer_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "إضافة عميل أو مورد جديد")
        }
    }

    if (showAddSheet || editingCustomer != null) {
        CustomerEditorSheet(
            existing = editingCustomer,
            currency = store.currency,
            initialType = editingCustomer?.typeEnum() ?: addInitialType,
            onSave = { c ->
                onSaveCustomer(c) {
                    showAddSheet = false
                    editingCustomer = null
                }
            },
            onDelete = editingCustomer?.let { { id -> onDeleteCustomer(id); editingCustomer = null } },
            onDismiss = {
                showAddSheet = false
                editingCustomer = null
            }
        )
    }

    payingCustomer?.let { cust ->
        CollectPaymentSheet(
            customer = cust,
            currency = store.currency,
            onConfirm = { amount, method, kind, notes ->
                onRecordPartyPayment(cust, amount, method, kind, notes) { payingCustomer = null }
            },
            onDismiss = { payingCustomer = null }
        )
    }

    viewingCustomer?.let { rawCust ->
        // Keep customer snapshot fresh when a payment is recorded
        val latestCust = customers.firstOrNull { it.id == rawCust.id } ?: rawCust
        CustomerAccountDetailSheet(
            customer = latestCust,
            store = store,
            invoices = invoices.filter { it.customerId == latestCust.id }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L },
            payments = payments.filter { it.customerId == latestCust.id }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L },
            onPrintPdf = { onPrintStatementPdf(latestCust) },
            onSendWhatsappPdf = { onShareStatementWhatsapp(latestCust) },
            onSendTelegramPdf = { onSendStatementTelegram(latestCust) },
            onOpenInvoice = { inv ->
                viewingCustomer = null
                onOpenInvoice(inv)
            },
            onEditInvoice = { inv ->
                viewingCustomer = null
                onEditInvoice(inv)
            },
            onOpenPayment = onOpenPayment?.let { openPay ->
                { p ->
                    viewingCustomer = null
                    openPay(p)
                }
            },
            onCollectPayment = {
                viewingCustomer = null
                payingCustomer = latestCust
            },
            onDismiss = { viewingCustomer = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerAccountDetailSheet(
    customer: Customer,
    store: StoreSettings,
    invoices: List<Invoice>,
    payments: List<CustomerPayment>,
    onPrintPdf: () -> Unit,
    onSendWhatsappPdf: () -> Unit,
    onSendTelegramPdf: () -> Unit,
    onOpenInvoice: ((Invoice) -> Unit)? = null,
    onEditInvoice: ((Invoice) -> Unit)? = null,
    onOpenPayment: ((CustomerPayment) -> Unit)? = null,
    onCollectPayment: (() -> Unit)? = null,
    backToInvoiceLabel: String? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val completed = invoices.filter { it.statusEnum() == InvoiceStatus.COMPLETED }
    val totalInvoiced = completed.sumOf { it.totalAmount }
    val totalPaidInvoices = completed.sumOf { it.paidAmount }
    val totalPayments = payments.sumOf { it.amount }
    val hasReceivableDebt = customer.debtBalance > 0.01
    val hasPayableDebt = customer.debtBalance < -0.01
    val balanceColor = when {
        hasReceivableDebt -> MaterialTheme.colorScheme.error
        hasPayableDebt -> SupplierTeal
        else -> MaterialTheme.colorScheme.primary
    }
    val balanceContainerColor = when {
        hasReceivableDebt -> MaterialTheme.colorScheme.errorContainer
        hasPayableDebt -> SupplierTealContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (backToInvoiceLabel != null) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("detail_back_to_invoice_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(backToInvoiceLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "كشف حساب — ${customer.name}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${customer.typeEnum().labelAr}${if (customer.phone.isNotBlank()) " • ${customer.phone}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Summary Grid
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPillCard(
                    label = "إجمالي الفواتير (${completed.size})",
                    value = formatMoney(totalInvoiced, store.currency),
                    icon = Icons.Rounded.ReceiptLong,
                    tint = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    label = if (hasPayableDebt) "مستحق له عندنا" else "صافي الرصيد",
                    value = formatBalanceStatus(customer.debtBalance, store.currency),
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tint = balanceColor,
                    containerColor = balanceContainerColor,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricPillCard(
                    label = "مدفوع مع الفواتير",
                    value = formatMoney(totalPaidInvoices, store.currency),
                    icon = Icons.Rounded.Payments,
                    tint = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    label = "سندات قبض/صرف (${payments.size})",
                    value = formatMoney(totalPayments, store.currency),
                    icon = Icons.Rounded.Payments,
                    tint = AmberWholesale,
                    containerColor = AmberContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            // Primary PDF Actions
            Button(
                onClick = onSendWhatsappPdf,
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("detail_send_whatsapp_pdf")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("إرسال كشف الحساب الكامل PDF عبر واتساب", style = MaterialTheme.typography.labelLarge)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPrintPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("detail_print_pdf")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("طباعة PDF")
                }
                OutlinedButton(
                    onClick = onSendTelegramPdf,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TelegramBlue),
                    border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("detail_send_telegram_pdf")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تيليجرام PDF")
                }
            }

            if ((hasReceivableDebt || hasPayableDebt) && onCollectPayment != null) {
                Button(
                    onClick = onCollectPayment,
                    colors = if (hasPayableDebt) ButtonDefaults.buttonColors(containerColor = SupplierTeal) else ButtonDefaults.buttonColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasPayableDebt) "صرف دفعة للمورد" else "تحصيل دفعة جديدة")
                }
            }

            HorizontalDivider()

            Text("جميع الفواتير وتفاصيلها (${localizeNumber(invoices.size)})", style = MaterialTheme.typography.titleMedium)
            if (invoices.isEmpty()) {
                Text(
                    "لا توجد فواتير مسجلة لهذا الحساب بعد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                invoices.forEach { inv ->
                    val isVoid = inv.statusEnum() == InvoiceStatus.VOIDED
                    val isPurchase = inv.invoiceKindEnum() == InvoiceKind.PURCHASE
                    val badgeLabel = when {
                        isVoid -> "ملغاة"
                        isPurchase -> "شراء"
                        else -> inv.saleTypeEnum().labelAr
                    }
                    val badgeTint = when {
                        isVoid -> MaterialTheme.colorScheme.error
                        isPurchase -> SupplierTeal
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val badgeContainer = when {
                        isVoid -> MaterialTheme.colorScheme.errorContainer
                        isPurchase -> SupplierTealContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (onOpenInvoice != null) Modifier.clickable { onOpenInvoice(inv) }
                                else Modifier
                            )
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(localizeNumber(inv.invoiceNumber), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                StatusChip(
                                    text = badgeLabel,
                                    tint = badgeTint,
                                    containerColor = badgeContainer
                                )
                            }
                            Text(
                                text = formatDateTime(inv.createdAt) + if (inv.sellerName.isNotBlank()) " • البائع: ${inv.sellerName}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            inv.items.forEach { item ->
                                Text(
                                    "• ${item.productName}: ${localizeNumber(item.birdCount)} فرخة • صافي ${formatWeight(item.netWeightKg)} × ${formatNumber(item.pricePerKg)} = ${formatMoney(item.lineTotal, store.currency)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("الإجمالي: ${formatMoney(inv.totalAmount, store.currency)}", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "مدفوع: ${formatMoney(inv.paidAmount, store.currency)} | متبقي: ${formatMoney(inv.remainingAmount, store.currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (inv.remainingAmount > 0 && !isVoid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (inv.previousDebt != 0.0 || inv.oldDebtPaid > 0.0) {
                                val oldPaySuffix = if (inv.oldDebtPaid > 0.0) " • سداد قديم: ${formatMoney(inv.oldDebtPaid, store.currency)}" else ""
                                Text(
                                    text = "السابق: ${formatBalanceStatus(inv.previousDebt, store.currency)}$oldPaySuffix • بعد الفاتورة: ${formatBalanceStatus(inv.totalDebtAfter(), store.currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (onOpenInvoice != null || (!isVoid && onEditInvoice != null)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (onOpenInvoice != null) {
                                        OutlinedButton(
                                            onClick = { onOpenInvoice(inv) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("view_customer_invoice_${inv.id}")
                                        ) {
                                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("عرض الإيصال", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        }
                                    }
                                    if (!isVoid && onEditInvoice != null) {
                                        Button(
                                            onClick = { onEditInvoice(inv) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("edit_customer_invoice_${inv.id}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("تعديل الفاتورة", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Text("الدفعات والسندات المسجلة (${payments.size})", style = MaterialTheme.typography.titleMedium)
            if (payments.isEmpty()) {
                Text(
                    "لا توجد سندات إضافية مسجلة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                payments.forEach { p ->
                    val isPayout = p.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (onOpenPayment != null) Modifier.clickable { onOpenPayment(p) }
                                else Modifier
                            )
                            .testTag("customer_payment_row_${p.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${p.paymentKindEnum().labelAr} • ${p.paymentEnum().labelAr}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = formatDateTime(p.createdAt) + if (p.sellerName.isNotBlank()) " • ${p.sellerName}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (p.notes.isNotBlank()) {
                                    Text(p.notes, style = MaterialTheme.typography.bodySmall)
                                }
                                if (onOpenPayment != null) {
                                    Text(
                                        text = "اضغط للتفاصيل والتعديل ◀",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = formatMoney(p.amount, store.currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isPayout) SupplierTeal else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (backToInvoiceLabel != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(backToInvoiceLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectPaymentSheet(
    customer: Customer,
    currency: String,
    onConfirm: (Double, PaymentMethod, PaymentKind, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialKind = if (customer.typeEnum() == CustomerType.SUPPLIER || customer.debtBalance < -0.01) {
        PaymentKind.SUPPLIER_PAYOUT
    } else {
        PaymentKind.COLLECTION
    }
    var paymentKind by remember(customer.id) { mutableStateOf(initialKind) }
    var amountStr by remember(customer.id) {
        mutableStateOf(
            kotlin.math.abs(customer.debtBalance).takeIf { it > 0.0 }?.let {
                formatInputNumber(it)
            }.orEmpty()
        )
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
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
                Text(
                    text = if (paymentKind == PaymentKind.SUPPLIER_PAYOUT) {
                        "صرف دفعة للمورد — ${customer.name}"
                    } else {
                        "تحصيل دفعة — ${customer.name}"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
            }
            Text(
                text = "الرصيد الحالي: ${formatBalanceStatus(customer.debtBalance, currency)}",
                style = MaterialTheme.typography.titleSmall,
                color = if (customer.debtBalance < 0.0) SupplierTeal else MaterialTheme.colorScheme.error
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentKind.entries.forEach { k ->
                    val sel = paymentKind == k
                    val tint = if (k == PaymentKind.SUPPLIER_PAYOUT) SupplierTeal else MaterialTheme.colorScheme.primary
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) tint else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { paymentKind = k }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = k.labelAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it },
                label = { Text(if (paymentKind == PaymentKind.SUPPLIER_PAYOUT) "المبلغ المصروف ($currency)" else "المبلغ المحصل ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PaymentMethod.CASH, PaymentMethod.TRANSFER).forEach { m ->
                    val sel = method == m
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { method = m }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                m.labelAr,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onConfirm(parseNumberInput(amountStr) ?: 0.0, method, paymentKind, notes) },
                enabled = (parseNumberInput(amountStr) ?: 0.0) > 0.0,
                colors = if (paymentKind == PaymentKind.SUPPLIER_PAYOUT) ButtonDefaults.buttonColors(containerColor = SupplierTeal) else ButtonDefaults.buttonColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (paymentKind == PaymentKind.SUPPLIER_PAYOUT) "تأكيد الصرف وحفظ نسخة" else "تأكيد التحصيل وحفظ نسخة",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

