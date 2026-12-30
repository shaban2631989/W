package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.example.data.PaymentKind
import com.example.data.PaymentMethod
import com.example.data.formatBalanceStatus
import com.example.data.formatDateTime
import com.example.data.formatInputNumber
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.data.parseNumberInput
import com.example.ui.components.AppSearchField
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.DriveAmber
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class VoucherKind(val label: String) {
    RECEIPT("سند قبض"),
    PAYMENT("سند صرف")
}

data class CustomHomeShortcut(
    val id: String,
    val title: String,
    val actionKey: String,
    val colorHex: Long
)

data class HomeActionOption(
    val key: String,
    val defaultTitle: String,
    val icon: ImageVector,
    val defaultColorHex: Long
)

val HOME_ACTION_CATALOG: List<HomeActionOption> = listOf(
    HomeActionOption("pos", "فاتورة جديدة", Icons.Rounded.PointOfSale, 0xFF0F5132),
    HomeActionOption("invoices", "الفواتير", Icons.Rounded.ReceiptLong, 0xFF0F766E),
    HomeActionOption("voucher_receipt", "سند قبض", Icons.Rounded.CallReceived, 0xFF15803D),
    HomeActionOption("voucher_payment", "سند صرف", Icons.Rounded.CallMade, 0xFFDC2626),
    HomeActionOption("inventory", "المخزون", Icons.Rounded.Inventory2, 0xFFB45309),
    HomeActionOption("customers", "العملاء", Icons.Rounded.Groups, 0xFF0284C7),
    HomeActionOption("reports", "التقارير", Icons.Rounded.Assessment, 0xFF7C3AED),
    HomeActionOption("prices", "الأسعار", Icons.Rounded.PriceChange, 0xFF0D9488),
    HomeActionOption("statement_pdf", "كشف PDF", Icons.Rounded.PictureAsPdf, 0xFF16A34A),
    HomeActionOption("notes", "مذكراتي", Icons.Rounded.EditNote, 0xFF4F46E5),
    HomeActionOption("backup", "النسخ", Icons.Rounded.Backup, 0xFFD97706),
    HomeActionOption("settings", "الإعدادات", Icons.Rounded.Settings, 0xFF475569),
    HomeActionOption("print_pdf", "طباعة PDF", Icons.Rounded.Print, 0xFF0F5132),
    HomeActionOption("excel", "ملف Excel", Icons.Rounded.TableChart, 0xFF15803D),
    HomeActionOption("expense_quick", "مصروف", Icons.Rounded.MoneyOff, 0xFFB91C1C),
    HomeActionOption("voucher_both", "قبض / صرف", Icons.Rounded.AccountBalanceWallet, 0xFF1D4ED8)
)

fun homeActionOptionFor(key: String): HomeActionOption =
    HOME_ACTION_CATALOG.firstOrNull { it.key == key }
        ?: HomeActionOption("pos", "فاتورة جديدة", Icons.Rounded.ReceiptLong, 0xFF0F5132)

fun parseHiddenTileIds(raw: String): Set<String> =
    raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

fun encodeHiddenTileIds(ids: Set<String>): String = ids.joinToString(",")

fun parseTileLabelsMap(raw: String): Map<String, String> {
    if (raw.isBlank()) return emptyMap()
    return runCatching {
        val obj = JSONObject(raw)
        buildMap {
            obj.keys().forEach { k ->
                val v = obj.optString(k).trim()
                if (v.isNotEmpty()) put(k, v)
            }
        }
    }.getOrDefault(emptyMap())
}

fun encodeTileLabelsMap(map: Map<String, String>): String {
    val obj = JSONObject()
    map.forEach { (k, v) ->
        if (v.isNotBlank()) obj.put(k, v.trim().take(28))
    }
    return obj.toString()
}

fun parseCustomShortcuts(raw: String): List<CustomHomeShortcut> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id").trim()
                val title = o.optString("title").trim()
                val actionKey = o.optString("actionKey", "pos").trim()
                val colorHex = o.optLong("colorHex", 0xFF0F5132)
                if (id.isNotEmpty() && title.isNotEmpty()) {
                    add(CustomHomeShortcut(id, title, actionKey, colorHex))
                }
            }
        }
    }.getOrDefault(emptyList())
}

fun encodeCustomShortcuts(list: List<CustomHomeShortcut>): String {
    val arr = JSONArray()
    list.forEach { item ->
        arr.put(
            JSONObject().apply {
                put("id", item.id)
                put("title", item.title.trim().take(28))
                put("actionKey", item.actionKey)
                put("colorHex", item.colorHex)
            }
        )
    }
    return arr.toString()
}

private val TILE_COLOR_PRESETS: List<Long> = listOf(
    0xFF0F5132,
    0xFF1D4ED8,
    0xFF0D9488,
    0xFF7C3AED,
    0xFFB45309,
    0xFFDC2626,
    0xFF15803D,
    0xFF475569
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeVoucherSheet(
    initialKind: VoucherKind,
    editingExpense: Expense?,
    customers: List<Customer>,
    currency: String,
    initialCustomerId: String? = null,
    onSaveReceipt: (Customer, Double, PaymentMethod, String) -> Unit,
    onSavePayment: (String, ExpenseCategory, Double, String) -> Unit,
    onUpdatePayment: (Expense, String, ExpenseCategory, Double, String) -> Unit,
    onOpenCustomers: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditingPayment = editingExpense != null
    var kind by remember(initialKind, isEditingPayment) {
        mutableStateOf(if (isEditingPayment) VoucherKind.PAYMENT else initialKind)
    }

    // Receipt state
    var customerQuery by remember { mutableStateOf("") }
    var selectedCustomerId by remember(customers, initialCustomerId) {
        mutableStateOf(
            initialCustomerId?.takeIf { id -> customers.any { it.id == id } }
                ?: customers.firstOrNull { it.debtBalance > 0.0 }?.id
                ?: customers.firstOrNull()?.id.orEmpty()
        )
    }
    var receiptAmount by remember { mutableStateOf("") }
    var receiptMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var receiptNotes by remember { mutableStateOf("") }

    // Payment state
    var payTitle by remember(editingExpense) { mutableStateOf(editingExpense?.title.orEmpty()) }
    var payCategory by remember(editingExpense) {
        mutableStateOf(editingExpense?.categoryEnum()?.takeIf { it != ExpenseCategory.MORTALITY } ?: ExpenseCategory.OTHER)
    }
    var payAmount by remember(editingExpense) {
        mutableStateOf(
            editingExpense?.let { formatInputNumber(it.amount) }.orEmpty()
        )
    }
    var payNotes by remember(editingExpense) { mutableStateOf(editingExpense?.notes.orEmpty()) }

    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
    val filteredCustomers = remember(customers, customerQuery) {
        if (customerQuery.isBlank()) customers
        else customers.filter { matchesSearch(customerQuery, it.name, it.phone, it.typeEnum().badgeAr) }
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
                Text(
                    text = if (isEditingPayment) "تعديل سند صرف" else "إضافة سند قبض / صرف",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            if (!isEditingPayment) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(VoucherKind.RECEIPT, "سند قبض (استلام)", WhatsAppGreen),
                            Triple(VoucherKind.PAYMENT, "سند صرف (دفع)", Color(0xFFDC2626))
                        ).forEach { (itemKind, label, tint) ->
                            val selected = kind == itemKind
                            Surface(
                                onClick = { kind = itemKind },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) tint else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("voucher_tab_${itemKind.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (itemKind == VoucherKind.RECEIPT) Icons.Rounded.CallReceived else Icons.Rounded.CallMade,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (kind == VoucherKind.RECEIPT && !isEditingPayment) {
                if (customers.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "لا يوجد عملاء مسجلون بعد لإصدار سند قبض.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenCustomers()
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إضافة عميل من صفحة العملاء")
                            }
                        }
                    }
                } else {
                    AppSearchField(
                        value = customerQuery,
                        onValueChange = { customerQuery = it },
                        placeholder = "ابحث عن العميل / التاجر / المورد...",
                        testTag = "voucher_receipt_search"
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCustomers, key = { it.id }) { cust ->
                            val selected = cust.id == selectedCustomerId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedCustomerId = cust.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            cust.name,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            cust.phone.ifBlank { cust.typeEnum().labelAr },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = formatBalanceStatus(cust.debtBalance, currency),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            cust.debtBalance > 0.01 -> MaterialTheme.colorScheme.error
                                            cust.debtBalance < -0.01 -> Color(0xFF0D9488)
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(PaymentMethod.CASH to "كاش", PaymentMethod.TRANSFER to "تحويل / محفظة").forEach { (m, label) ->
                            FilterChip(
                                selected = receiptMethod == m,
                                onClick = { receiptMethod = m },
                                label = { Text(label, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voucher_receipt_method_${m.name.lowercase()}")
                            )
                        }
                    }

                    val isSupplierParty = selectedCustomer?.let {
                        it.typeEnum() == CustomerType.SUPPLIER || it.debtBalance < -0.01
                    } == true
                    OutlinedTextField(
                        value = receiptAmount,
                        onValueChange = { receiptAmount = it },
                        label = {
                            Text(if (isSupplierParty) "المبلغ المصروف للمورد ($currency)" else "المبلغ المستلم ($currency)")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voucher_receipt_amount")
                    )
                    OutlinedTextField(
                        value = receiptNotes,
                        onValueChange = { receiptNotes = it },
                        label = { Text("بيان / ملاحظات السند (اختياري)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voucher_receipt_notes")
                    )

                    val parsedAmount = parseNumberInput(receiptAmount) ?: 0.0
                    Button(
                        onClick = {
                            if (selectedCustomer != null && parsedAmount > 0.0) {
                                onSaveReceipt(selectedCustomer, parsedAmount, receiptMethod, receiptNotes)
                            }
                        },
                        enabled = selectedCustomer != null && parsedAmount > 0.0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSupplierParty) Color(0xFF0D9488) else WhatsAppGreen
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("voucher_save_receipt_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSupplierParty) "حفظ صرف دفعة لمورد وتحديث الرصيد" else "حفظ سند القبض وتحديث الرصيد")
                    }
                }
            } else {
                // Payment Voucher (Create or Edit)
                OutlinedTextField(
                    value = payTitle,
                    onValueChange = { payTitle = it },
                    label = { Text("البيان / المستفيد (مثال: توريد علف، يومية عامل)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voucher_payment_title")
                )

                Text(
                    text = "التصنيف",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExpenseCategory.entries
                    .filter { it != ExpenseCategory.MORTALITY || editingExpense?.categoryEnum() == ExpenseCategory.MORTALITY }
                    .chunked(3)
                    .forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { cat ->
                                val sel = payCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                    border = if (sel) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { payCategory = cat }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                        Text(
                                            cat.labelAr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                OutlinedTextField(
                    value = payAmount,
                    onValueChange = { payAmount = it },
                    label = { Text("المبلغ المصروف ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voucher_payment_amount")
                )
                OutlinedTextField(
                    value = payNotes,
                    onValueChange = { payNotes = it },
                    label = { Text("ملاحظات (اختياري)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voucher_payment_notes")
                )

                val parsedPay = parseNumberInput(payAmount) ?: 0.0
                Button(
                    onClick = {
                        if (payTitle.isNotBlank() && parsedPay > 0.0) {
                            if (editingExpense != null) {
                                onUpdatePayment(editingExpense, payTitle, payCategory, parsedPay, payNotes)
                            } else {
                                onSavePayment(payTitle, payCategory, parsedPay, payNotes)
                            }
                        }
                    },
                    enabled = payTitle.isNotBlank() && parsedPay > 0.0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("voucher_save_payment_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isEditingPayment) "حفظ تعديلات سند الصرف" else "حفظ سند الصرف")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTileEditorSheet(
    title: String,
    initialLabel: String,
    initialActionKey: String,
    initialColorHex: Long,
    allowActionAndColorEdit: Boolean,
    hiddenBuiltInOptions: List<HomeActionOption>,
    onRestoreBuiltIn: (String) -> Unit,
    onSave: (label: String, actionKey: String, colorHex: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var actionKey by remember(initialActionKey) { mutableStateOf(initialActionKey) }
    var colorHex by remember(initialColorHex) { mutableStateOf(initialColorHex) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            if (hiddenBuiltInOptions.isNotEmpty() && allowActionAndColorEdit) {
                Text(
                    text = "استعادة أزرار محذوفة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    hiddenBuiltInOptions.forEach { opt ->
                        Surface(
                            onClick = { onRestoreBuiltIn(opt.key) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(opt.icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Text("+ ${opt.defaultTitle}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it.take(28) },
                label = { Text("اسم الزر في الرئيسية") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_tile_editor_label")
            )

            if (allowActionAndColorEdit) {
                Text(
                    text = "الوظيفة عند الضغط",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HOME_ACTION_CATALOG.forEach { opt ->
                        val selected = actionKey == opt.key
                        FilterChip(
                            selected = selected,
                            onClick = {
                                actionKey = opt.key
                                if (label.isBlank()) label = opt.defaultTitle
                            },
                            label = { Text(opt.defaultTitle, maxLines = 1) },
                            leadingIcon = {
                                Icon(opt.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }

                Text(
                    text = "لون الأيقونة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TILE_COLOR_PRESETS.forEach { hex ->
                        val selected = colorHex == hex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { colorHex = hex }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    )
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val clean = label.trim()
                    if (clean.isNotEmpty()) {
                        onSave(clean, actionKey, colorHex)
                    }
                },
                enabled = label.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("home_tile_editor_save")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("حفظ")
            }
        }
    }
}

fun newShortcutId(): String = "custom_${UUID.randomUUID().toString().take(8)}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverdueRemindersSheet(
    reminders: List<com.example.data.CustomerOverdueInfo>,
    currency: String,
    onCollect: (Customer) -> Unit,
    onSendWhatsappReminder: (com.example.data.CustomerOverdueInfo) -> Unit,
    onSendStatementPdf: (Customer) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val filteredReminders = remember(reminders, searchQuery) {
        if (searchQuery.isBlank()) reminders
        else reminders.filter { matchesSearch(searchQuery, it.customer.name, it.customer.phone, it.customer.notes) }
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تذكيرات التحصيل والمتأخرين",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "العملاء الذين تجاوزوا موعد السداد أو اقترب موعدهم",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            if (reminders.isNotEmpty()) {
                AppSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "ابحث عن عميل متأخر بالاسم أو الهاتف...",
                    testTag = "overdue_reminders_search_input"
                )
            }

            if (filteredReminders.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (reminders.isEmpty()) "ممتاز! لا توجد أي مبالغ متأخرة أو مستحقة قريباً حالياً." else "لا توجد نتائج مطابقة للبحث.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredReminders, key = { it.customer.id }) { info ->
                        val isOverdue = info.status == com.example.data.OverdueStatus.OVERDUE
                        val isSoon = info.status == com.example.data.OverdueStatus.DUE_SOON
                        val badgeColor = when {
                            isOverdue -> Color(0xFFDC2626)
                            isSoon -> AmberWholesale
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val statusText = when {
                            isOverdue -> "متأخر ${info.daysOverdue} يوم"
                            isSoon && info.daysUntilDue == 0 -> "مستحق اليوم"
                            isSoon -> "خلال ${info.daysUntilDue} يوم"
                            else -> "متبقي ${info.daysUntilDue} يوم"
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = info.customer.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "موعد السداد: ${com.example.data.formatDueDateDisplay(info.dueDateMs)}" +
                                                if (info.hasExplicitDueDate) " (محدد)" else " (تلقائي)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = badgeColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الرصيد: ${formatMoney(info.customer.debtBalance, currency)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = badgeColor
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { onCollect(info.customer) },
                                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CallReceived, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تحصيل", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onSendWhatsappReminder(info) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("تذكير واتساب", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onSendStatementPdf(info.customer) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("PDF", style = MaterialTheme.typography.labelSmall, maxLines = 1)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentVoucherDetailSheet(
    expense: Expense,
    currency: String,
    matchedCustomer: Customer?,
    onOpenCustomerAccount: ((Customer) -> Unit)?,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFDC2626).copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.CallMade,
                        contentDescription = null,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "تفاصيل سند الصرف",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${expense.categoryEnum().labelAr} • ${com.example.data.formatDateTime(expense.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("البيان / المستفيد", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(expense.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المبلغ المصروف", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatMoney(expense.amount, currency),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (expense.sellerName.isNotBlank()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المسجل / البائع", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(expense.sellerName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (expense.mortalityBirds > 0 || expense.mortalityKg > 0.0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("كمية النافق", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${expense.mortalityBirds} طائر • ${com.example.data.formatWeight(expense.mortalityKg)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    if (expense.notes.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("ملاحظات", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(expense.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (matchedCustomer != null && onOpenCustomerAccount != null) {
                Button(
                    onClick = { onOpenCustomerAccount(matchedCustomer) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("voucher_open_matched_customer")
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("عرض تفاصيل حساب ${matchedCustomer.name} بالكامل")
                }
            }

            if (onEdit != null || onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onEdit != null) {
                        OutlinedButton(
                            onClick = onEdit,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voucher_edit_payment")
                        ) {
                            Text("تعديل السند")
                        }
                    }
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("voucher_delete_payment")
                        ) {
                            Text("حذف السند")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptVoucherDetailSheet(
    payment: CustomerPayment,
    currency: String,
    matchedCustomer: Customer?,
    onOpenCustomerAccount: ((Customer) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isPayout = payment.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT
    val accentColor = if (isPayout) Color(0xFF0D9488) else WhatsAppGreen
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPayout) Icons.Rounded.CallMade else Icons.Rounded.CallReceived,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (isPayout) "تفاصيل سند الصرف للمورد" else "تفاصيل سند القبض",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${payment.paymentKindEnum().labelAr} • ${formatDateTime(payment.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("العميل / المورد", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(payment.customerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("نوع السند", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(payment.paymentKindEnum().labelAr, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = accentColor)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("طريقة الدفع", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(payment.paymentEnum().labelAr, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المبلغ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatMoney(payment.amount, currency),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                    if (matchedCustomer != null && matchedCustomer.id.isNotBlank()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الرصيد الحالي", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatBalanceStatus(matchedCustomer.debtBalance, currency),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    if (payment.sellerName.isNotBlank()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المسجل / البائع", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(payment.sellerName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (payment.notes.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("ملاحظات", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(payment.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (matchedCustomer != null && onOpenCustomerAccount != null) {
                OutlinedButton(
                    onClick = { onOpenCustomerAccount(matchedCustomer) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("receipt_voucher_open_customer")
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("عرض تفاصيل حساب ${matchedCustomer.name} بالكامل")
                }
            }

            if (onEdit != null || onDelete != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onEdit != null) {
                        Button(
                            onClick = onEdit,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("receipt_voucher_edit_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تعديل السند")
                        }
                    }
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("receipt_voucher_delete_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("حذف السند")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditReceiptVoucherSheet(
    payment: CustomerPayment,
    currency: String,
    isBusy: Boolean = false,
    onSave: (Double, PaymentMethod, PaymentKind, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountStr by remember(payment.id) { mutableStateOf(formatInputNumber(payment.amount)) }
    var method by remember(payment.id) { mutableStateOf(payment.paymentEnum()) }
    var kind by remember(payment.id) { mutableStateOf(payment.paymentKindEnum()) }
    var notes by remember(payment.id) { mutableStateOf(payment.notes) }

    val parsedAmount = parseNumberInput(amountStr) ?: 0.0
    val canSave = parsedAmount > 0.0 && !isBusy

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "تعديل السند",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${payment.customerName} • ${formatDateTime(payment.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("نوع السند", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(PaymentKind.COLLECTION, PaymentKind.SUPPLIER_PAYOUT).forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kind = k },
                            label = { Text(k.labelAr) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("edit_receipt_kind_${k.name}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("طريقة الدفع", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(PaymentMethod.CASH, PaymentMethod.TRANSFER).forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.labelAr) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("edit_receipt_method_${m.name}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountStr,
                onValueChange = { amountStr = it },
                label = { Text("المبلغ ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_receipt_amount_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_receipt_notes_input")
            )

            Text(
                text = "ملاحظة: سيتم تعديل رصيد \"${payment.customerName}\" تلقائياً وفقاً للمبلغ والنوع الجديد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { onSave(parsedAmount, method, kind, notes) },
                enabled = canSave,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("edit_receipt_save_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBusy) "جارٍ الحفظ..." else "حفظ التعديلات")
            }
        }
    }
}

