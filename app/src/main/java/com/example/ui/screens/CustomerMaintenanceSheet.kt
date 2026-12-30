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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.Customer
import com.example.data.CustomerType
import com.example.data.formatMoney
import com.example.data.localizeNumber
import com.example.data.normalizeDigitsToAscii
import com.example.ui.components.AppSearchField
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen

data class DuplicateCustomerGroup(
    val key: String,
    val reason: String,
    val customers: List<Customer>
)

private val TASHKEEL_REGEX = Regex("[\\u064B-\\u065F\\u0670]")
private val WHITESPACE_REGEX = Regex("\\s+")

private fun normalizeArabicName(input: String): String {
    return input.trim()
        .lowercase()
        .replace(TASHKEEL_REGEX, "") // remove tashkeel
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')
        .replace(WHITESPACE_REGEX, " ")
}

private fun normalizePhoneKey(phone: String): String {
    val digits = buildString {
        for (ch in phone) {
            when (ch) {
                in '٠'..'٩' -> append('0' + (ch - '٠'))
                in '۰'..'۹' -> append('0' + (ch - '۰'))
                in '0'..'9' -> append(ch)
            }
        }
    }
    return if (digits.length >= 8) digits.takeLast(8) else ""
}

fun findDuplicateCustomerGroups(customers: List<Customer>): List<DuplicateCustomerGroup> {
    if (customers.size < 2) return emptyList()
    val groups = mutableListOf<DuplicateCustomerGroup>()
    val consumedIds = mutableSetOf<String>()

    // 1. Group by normalized name
    val byName = customers.groupBy { normalizeArabicName(it.name) }
        .filter { (k, v) -> k.isNotBlank() && v.size >= 2 }
    byName.forEach { (normName, members) ->
        groups.add(
            DuplicateCustomerGroup(
                key = "name_$normName",
                reason = "تشابه في الاسم: ${members.first().name}",
                customers = members
            )
        )
        members.forEach { consumedIds.add(it.id) }
    }

    // 2. Group remaining by normalized phone (last 8 digits)
    val byPhone = customers.filterNot { it.id in consumedIds }
        .groupBy { normalizePhoneKey(it.phone) }
        .filter { (k, v) -> k.isNotBlank() && v.size >= 2 }
    byPhone.forEach { (normPhone, members) ->
        groups.add(
            DuplicateCustomerGroup(
                key = "phone_$normPhone",
                reason = "تشابه في رقم الهاتف: ${localizeNumber(members.first().phone)}",
                customers = members
            )
        )
    }

    return groups
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerMaintenanceSheet(
    customers: List<Customer>,
    currency: String,
    isBusy: Boolean,
    onSaveCustomer: (Customer, () -> Unit) -> Unit,
    onMergeCustomers: (Customer, List<Customer>) -> Unit,
    onDeleteCustomersBatch: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val duplicateGroups = remember(customers) { findDuplicateCustomerGroups(customers) }

    // Tab 0 state: chosen primary customer per group + confirm dialog
    val primaryByGroup = remember { mutableStateMapOf<String, String>() }
    var pendingMerge by remember { mutableStateOf<Pair<Customer, List<Customer>>?>(null) }

    // Tab 1 state: search, edit, multi-select delete
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var confirmBatchDelete by remember { mutableStateOf(false) }

    val filteredCustomers = remember(customers, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) customers
        else {
            val nq = normalizeArabicName(q)
            val dq = normalizeDigitsToAscii(q)
            customers.filter {
                normalizeArabicName(it.name).contains(nq) ||
                    normalizeDigitsToAscii(it.phone).contains(dq) ||
                    it.notes.contains(q, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TelegramBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = TelegramBlue)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "دمج المكرر وتعديل وحذف العملاء",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "إجمالي العملاء: ${localizeNumber(customers.size)} • مجموعات مكررة: ${localizeNumber(duplicateGroups.size)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_customer_maintenance_sheet")) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("دمج المكرر (${localizeNumber(duplicateGroups.size)})") },
                    modifier = Modifier.testTag("tab_merge_duplicates")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("تعديل ومسح (${localizeNumber(customers.size)})") },
                    modifier = Modifier.testTag("tab_edit_delete_customers")
                )
            }

            if (selectedTab == 0) {
                Text(
                    text = "يتم جمع الأرصدة والمشتريات في الحساب الأساسي المختار وحذف الحسابات المكررة بأمان.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (duplicateGroups.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WhatsAppGreen.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = WhatsAppGreen)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "لا توجد حسابات مكررة تلقائياً",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = WhatsAppGreen
                                )
                                Text(
                                    text = "يمكنك استخدام تبويب «تعديل ومسح» لتحديد أي حسابين يدوياً ودمجهما أو تعديلهما.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(duplicateGroups, key = { it.key }) { group ->
                            val defaultPrimaryId = group.customers.maxByOrNull { it.totalPurchases }?.id
                                ?: group.customers.first().id
                            val chosenPrimaryId = primaryByGroup[group.key] ?: defaultPrimaryId
                            val primary = group.customers.firstOrNull { it.id == chosenPrimaryId } ?: group.customers.first()
                            val duplicates = group.customers.filter { it.id != primary.id }
                            val combinedDebt = group.customers.sumOf { it.debtBalance }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, AmberWholesale.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = group.reason,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = AmberWholesale
                                    )
                                    Text(
                                        text = "اختر الحساب الأساسي الذي ستحتفظ به:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    group.customers.forEach { c ->
                                        val isPrimary = c.id == primary.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isPrimary) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                    else Color.Transparent
                                                )
                                                .clickable { primaryByGroup[group.key] = c.id }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isPrimary,
                                                onClick = { primaryByGroup[group.key] = c.id }
                                            )
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = c.name + if (isPrimary) " (أساسي)" else "",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "الرصيد: ${formatMoney(c.debtBalance, currency)}" +
                                                        if (c.phone.isNotBlank()) " • ${localizeNumber(c.phone)}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "الرصيد بعد الدمج: ${formatMoney(combinedDebt, currency)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = { pendingMerge = primary to duplicates },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = AmberWholesale),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("merge_group_button_${group.key}")
                                        ) {
                                            Icon(Icons.Rounded.CallMerge, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("دمج الآن")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Search + Edit + Multi-Select Merge/Delete
                AppSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "بحث بالاسم أو رقم الهاتف أو الملاحظات...",
                    testTag = "customer_maintenance_search_input"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == filteredCustomers.size && filteredCustomers.isNotEmpty()) {
                                emptySet()
                            } else {
                                filteredCustomers.map { it.id }.toSet()
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_select_all_customers")
                    ) {
                        Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (selectedIds.size == filteredCustomers.size && filteredCustomers.isNotEmpty()) "إلغاء التحديد"
                            else "تحديد الكل"
                        )
                    }
                    Text(
                        text = "المحدد: ${localizeNumber(selectedIds.size)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedIds.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCustomers, key = { it.id }) { c ->
                        val isSelected = c.id in selectedIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIds = if (isSelected) selectedIds - c.id else selectedIds + c.id
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) selectedIds + c.id else selectedIds - c.id
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = c.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${c.typeEnum().labelAr} • الرصيد: ${formatMoney(c.debtBalance, currency)}" +
                                            if (c.phone.isNotBlank()) " • ${localizeNumber(c.phone)}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { editingCustomer = c },
                                    modifier = Modifier.testTag("edit_customer_btn_${c.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "تعديل ${c.name}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom action strip for selected customers
                if (selectedIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedIds.size >= 2) {
                            Button(
                                onClick = {
                                    val chosen = customers.filter { it.id in selectedIds }
                                    val primary = chosen.maxByOrNull { it.totalPurchases } ?: chosen.first()
                                    val dups = chosen.filter { it.id != primary.id }
                                    pendingMerge = primary to dups
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = AmberWholesale),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("manual_merge_selected_button")
                            ) {
                                Icon(Icons.Rounded.CallMerge, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("دمج (${localizeNumber(selectedIds.size)})")
                            }
                        }
                        Button(
                            onClick = { confirmBatchDelete = true },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("delete_selected_customers_button")
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("حذف المحدد (${localizeNumber(selectedIds.size)})")
                        }
                    }
                }
            }
        }
    }

    pendingMerge?.let { (primary, duplicates) ->
        val totalDebt = primary.debtBalance + duplicates.sumOf { it.debtBalance }
        AlertDialog(
            onDismissRequest = { pendingMerge = null },
            title = { Text("تأكيد دمج الحسابات") },
            text = {
                Text(
                    "سيتم دمج ${localizeNumber(duplicates.size)} حساب مع «${primary.name}» ليصبح الرصيد المجمع ${formatMoney(totalDebt, currency)} وحذف الحسابات المكررة. لا يمكن التراجع بعد الدمج."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMergeCustomers(primary, duplicates)
                        selectedIds = emptySet()
                        pendingMerge = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberWholesale),
                    modifier = Modifier.testTag("confirm_merge_customers_button")
                ) {
                    Text("تأكيد الدمج")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMerge = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    if (confirmBatchDelete) {
        AlertDialog(
            onDismissRequest = { confirmBatchDelete = false },
            title = { Text("تأكيد حذف العملاء المحددين") },
            text = {
                Text("هل أنت متأكد من حذف ${localizeNumber(selectedIds.size)} عميل محدد نهائياً من قائمة الحسابات؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomersBatch(selectedIds.toList())
                        selectedIds = emptySet()
                        confirmBatchDelete = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_batch_delete_customers_button")
                ) {
                    Text("حذف الآن")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBatchDelete = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    editingCustomer?.let { target ->
        EditCustomerQuickDialog(
            customer = target,
            onSave = { updated ->
                onSaveCustomer(updated) { editingCustomer = null }
            },
            onDismiss = { editingCustomer = null }
        )
    }
}

@Composable
private fun EditCustomerQuickDialog(
    customer: Customer,
    onSave: (Customer) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(customer.id) { mutableStateOf(customer.name) }
    var phone by remember(customer.id) { mutableStateOf(customer.phone) }
    var notes by remember(customer.id) { mutableStateOf(customer.notes) }
    var type by remember(customer.id) { mutableStateOf(customer.typeEnum()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل بيانات العميل") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم العميل أو التاجر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomerType.entries.forEach { ct ->
                        FilterChip(
                            selected = type == ct,
                            onClick = { type = ct },
                            label = { Text(ct.badgeAr, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        customer.copy(
                            name = name.trim(),
                            phone = phone.trim(),
                            customerType = type.name,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_edited_customer_button")
            ) {
                Text("حفظ التعديلات")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
