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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceLineItem
import com.example.data.InvoiceStatus
import com.example.data.PaymentMethod
import com.example.data.StoreSettings
import com.example.data.formatDateTime
import com.example.data.formatMoney
import com.example.data.formatWeight
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.data.roundMoney
import com.example.data.roundWeight
import com.example.ui.components.AppSearchField
import com.example.ui.components.StatusChip
import java.util.Locale

private val InvoiceTeal = Color(0xFF0F766E)
private val InvoiceTealContainer = Color(0xFFCCFBF1)

private enum class HomeInvoicesFilter(val label: String) {
    ALL("الكل"),
    SALE("بيع"),
    PURCHASE("شراء"),
    VOIDED("ملغاة")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeInvoicesSheet(
    store: StoreSettings,
    invoices: List<Invoice>,
    onOpenInvoice: (Invoice) -> Unit,
    onEditInvoice: (Invoice) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HomeInvoicesFilter.ALL) }

    val sorted = remember(invoices) {
        invoices.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val filtered = remember(sorted, query, filter) {
        sorted.filter { inv ->
            val matchesFilter = when (filter) {
                HomeInvoicesFilter.ALL -> true
                HomeInvoicesFilter.SALE -> inv.statusEnum() == InvoiceStatus.COMPLETED && inv.invoiceKindEnum() == InvoiceKind.SALE
                HomeInvoicesFilter.PURCHASE -> inv.statusEnum() == InvoiceStatus.COMPLETED && inv.invoiceKindEnum() == InvoiceKind.PURCHASE
                HomeInvoicesFilter.VOIDED -> inv.statusEnum() == InvoiceStatus.VOIDED
            }
            val matchesQuery = matchesSearch(
                query,
                inv.invoiceNumber,
                inv.customerName,
                inv.sellerName,
                inv.paymentEnum().labelAr,
                inv.notes,
                inv.totalAmount.toString()
            )
            matchesFilter && matchesQuery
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InvoiceTealContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = InvoiceTeal,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الفواتير (${localizeNumber(filtered.size)})",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "اضغط على أي فاتورة لعرض الإيصال أو تعديلها",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("home_invoices_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            AppSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "ابحث برقم الفاتورة، العميل، المبلغ أو الملاحظات...",
                testTag = "home_invoices_search_input"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HomeInvoicesFilter.entries.forEach { f ->
                    val count = when (f) {
                        HomeInvoicesFilter.ALL -> sorted.size
                        HomeInvoicesFilter.SALE -> sorted.count { it.statusEnum() == InvoiceStatus.COMPLETED && it.invoiceKindEnum() == InvoiceKind.SALE }
                        HomeInvoicesFilter.PURCHASE -> sorted.count { it.statusEnum() == InvoiceStatus.COMPLETED && it.invoiceKindEnum() == InvoiceKind.PURCHASE }
                        HomeInvoicesFilter.VOIDED -> sorted.count { it.statusEnum() == InvoiceStatus.VOIDED }
                    }
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text("${f.label} (${localizeNumber(count)})") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_invoices_filter_${f.name.lowercase(Locale.ROOT)}")
                    )
                }
            }

            if (filtered.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "لا توجد فواتير مطابقة للعرض.",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { inv ->
                        val isVoid = inv.statusEnum() == InvoiceStatus.VOIDED
                        val isPurchase = inv.invoiceKindEnum() == InvoiceKind.PURCHASE
                        val badgeLabel = when {
                            isVoid -> "ملغاة"
                            isPurchase -> "شراء"
                            else -> inv.saleTypeEnum().labelAr
                        }
                        val badgeTint = when {
                            isVoid -> MaterialTheme.colorScheme.error
                            isPurchase -> InvoiceTeal
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val badgeContainer = when {
                            isVoid -> MaterialTheme.colorScheme.errorContainer
                            isPurchase -> InvoiceTealContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onDismiss()
                                    onOpenInvoice(inv)
                                }
                                .testTag("home_invoice_card_${inv.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = localizeNumber(inv.invoiceNumber),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = inv.customerName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    StatusChip(
                                        text = badgeLabel,
                                        tint = badgeTint,
                                        containerColor = badgeContainer
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${formatDateTime(inv.createdAt)} • ${localizeNumber(inv.totalBirds)} طائر • ${formatWeight(inv.totalNetKg)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "الإجمالي: ${formatMoney(inv.totalAmount, store.currency)}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "مدفوع: ${formatMoney(inv.paidAmount, store.currency)} | متبقي: ${formatMoney(inv.remainingAmount, store.currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (inv.remainingAmount > 0.01 && !isVoid) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    if (!isVoid) {
                                        OutlinedButton(
                                            onClick = {
                                                onDismiss()
                                                onEditInvoice(inv)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("home_invoice_edit_${inv.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "تعديل الفاتورة",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("تعديل", style = MaterialTheme.typography.labelMedium)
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

private data class EditableInvoiceLineState(
    val source: InvoiceLineItem,
    val birdsText: String,
    val netWeightText: String,
    val priceText: String
) {
    fun parsedBirds(): Long = parseArabicDigits(birdsText).toLongOrNull()?.coerceIn(0L, 1_000_000L) ?: source.birdCount
    fun parsedNetKg(): Double = parseArabicDigits(netWeightText).toDoubleOrNull()?.coerceIn(0.0, 1_000_000.0) ?: 0.0
    fun parsedPrice(): Double = parseArabicDigits(priceText).toDoubleOrNull()?.coerceIn(0.0, 100_000.0) ?: 0.0
    fun lineTotal(): Double = roundMoney(parsedNetKg() * parsedPrice())
    fun toLineItem(): InvoiceLineItem {
        val net = roundWeight(parsedNetKg())
        val price = roundMoney(parsedPrice())
        val tare = roundWeight(source.tareWeightKg)
        return source.copy(
            birdCount = parsedBirds(),
            tareWeightKg = tare,
            grossWeightKg = roundWeight(maxOf(source.grossWeightKg, net + tare)),
            netWeightKg = net,
            pricePerKg = price,
            lineTotal = roundMoney(net * price)
        )
    }
}

private fun parseArabicDigits(input: String): String {
    val arabic = "٠١٢٣٤٥٦٧٨٩"
    val sb = StringBuilder(input.length)
    input.trim().forEach { ch ->
        val idx = arabic.indexOf(ch)
        when {
            idx >= 0 -> sb.append(idx)
            ch == '٫' || ch == ',' -> sb.append('.')
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

private fun formatEditableNumber(value: Double): String {
    val rounded = roundWeight(value)
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString()
    else String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditInvoiceSheet(
    invoice: Invoice,
    store: StoreSettings,
    isBusy: Boolean = false,
    onSave: (
        updatedItems: List<InvoiceLineItem>,
        paymentMethod: PaymentMethod,
        discount: Double,
        paidAmount: Double,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentMethod by remember(invoice.id) { mutableStateOf(invoice.paymentEnum()) }
    var discountText by remember(invoice.id) { mutableStateOf(formatEditableNumber(invoice.discount)) }
    var paidText by remember(invoice.id) { mutableStateOf(formatEditableNumber(invoice.paidAmount)) }
    var notes by remember(invoice.id) { mutableStateOf(invoice.notes) }
    val lines = remember(invoice.id) {
        mutableStateListOf<EditableInvoiceLineState>().apply {
            invoice.items.forEach { item ->
                add(
                    EditableInvoiceLineState(
                        source = item,
                        birdsText = item.birdCount.toString(),
                        netWeightText = formatEditableNumber(item.netWeightKg),
                        priceText = formatEditableNumber(item.pricePerKg)
                    )
                )
            }
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val subtotal = roundMoney(lines.sumOf { it.lineTotal() })
    val parsedDiscount = (parseArabicDigits(discountText).toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val newTotal = roundMoney((subtotal - parsedDiscount).coerceAtLeast(0.0))
    val parsedPaid = (parseArabicDigits(paidText).toDoubleOrNull() ?: 0.0).coerceIn(0.0, newTotal)
    val newRemaining = roundMoney((newTotal - parsedPaid).coerceAtLeast(0.0))
    val isPurchase = invoice.invoiceKindEnum() == InvoiceKind.PURCHASE
    val isCreditSaleWithoutCustomer = !isPurchase && invoice.customerId.isBlank() &&
        (paymentMethod == PaymentMethod.CREDIT || newRemaining > 0.009)
    val remainingDelta = roundMoney(newRemaining - invoice.remainingAmount)
    val debtDelta = if (isPurchase) -remainingDelta else remainingDelta

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تعديل الفاتورة — ${localizeNumber(invoice.invoiceNumber)}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${invoice.customerName} • ${invoice.invoiceKindEnum().labelAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("edit_invoice_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Payment Method Selector
            Text(
                text = "طريقة الدفع",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = {
                            paymentMethod = method
                            if (method == PaymentMethod.CASH || method == PaymentMethod.TRANSFER) {
                                paidText = formatEditableNumber(newTotal)
                            } else if (method == PaymentMethod.CREDIT) {
                                paidText = "0"
                            }
                        },
                        label = { Text(method.labelAr) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_invoice_method_${method.name.lowercase(Locale.ROOT)}")
                    )
                }
            }

            // Editable Line Items
            Text(
                text = "الأصناف (${localizeNumber(lines.size)})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
            lines.forEachIndexed { idx, line ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = line.source.productName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatMoney(line.lineTotal(), store.currency),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = line.birdsText,
                                onValueChange = { v ->
                                    lines[idx] = line.copy(birdsText = v)
                                    validationError = null
                                },
                                label = { Text("العدد") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_invoice_item_birds_$idx")
                            )
                            OutlinedTextField(
                                value = line.netWeightText,
                                onValueChange = { v ->
                                    lines[idx] = line.copy(netWeightText = v)
                                    validationError = null
                                },
                                label = { Text("صافي كجم") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("edit_invoice_item_weight_$idx")
                            )
                            OutlinedTextField(
                                value = line.priceText,
                                onValueChange = { v ->
                                    lines[idx] = line.copy(priceText = v)
                                    validationError = null
                                },
                                label = { Text("سعر كجم") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("edit_invoice_item_price_$idx")
                            )
                        }
                    }
                }
            }

            // Discount & Paid Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = discountText,
                    onValueChange = {
                        discountText = it
                        validationError = null
                    },
                    label = { Text("الخصم (${store.currency})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_invoice_discount_input")
                )
                OutlinedTextField(
                    value = paidText,
                    onValueChange = {
                        paidText = it
                        validationError = null
                    },
                    label = { Text("المدفوع (${store.currency})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_invoice_paid_input")
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("ملاحظات الفاتورة") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_invoice_notes_input")
            )

            // Live Totals & Balance Impact Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي الفرعي", style = MaterialTheme.typography.bodySmall)
                        Text(formatMoney(subtotal, store.currency), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الصافي بعد الخصم", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            formatMoney(newTotal, store.currency),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المدفوع / المتبقي", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${formatMoney(parsedPaid, store.currency)} / ${formatMoney(newRemaining, store.currency)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (newRemaining > 0.01) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    if (invoice.customerId.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        val deltaLabel = when {
                            debtDelta > 0.01 -> "زيادة على الرصيد: +${formatMoney(debtDelta, store.currency)}"
                            debtDelta < -0.01 -> "تخفيض من الرصيد: ${formatMoney(debtDelta, store.currency)}"
                            else -> "لا تغيير على رصيد العميل"
                        }
                        Text(
                            text = deltaLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                debtDelta > 0.01 -> MaterialTheme.colorScheme.error
                                debtDelta < -0.01 -> InvoiceTeal
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            if (isCreditSaleWithoutCustomer) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا يمكن تحويل فاتورة عميل نقدي إلى بيع أجل أو إبقاء مبلغ غير مدفوع دون عميل حقيقي مسجل.",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            validationError?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val itemsToSave = lines.map { it.toLineItem() }
                    if (itemsToSave.any { it.netWeightKg <= 0.0 || it.pricePerKg < 0.0 }) {
                        validationError = "يرجى إدخال وزن صافي أكبر من صفر وسعر صحيح لكل صنف."
                        return@Button
                    }
                    if (isCreditSaleWithoutCustomer) {
                        validationError = "لا يمكن تحويل فاتورة بدون عميل حقيقي إلى بيع أجل."
                        return@Button
                    }
                    onSave(itemsToSave, paymentMethod, parsedDiscount, parsedPaid, notes)
                },
                enabled = !isBusy && !isCreditSaleWithoutCustomer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("edit_invoice_save_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isBusy) "جاري الحفظ..." else "حفظ التعديلات وتحديث الرصيد")
            }
        }
    }
}
