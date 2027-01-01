package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Customer
import com.example.data.CustomerType
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceStatus
import com.example.data.PoultryCategory
import com.example.data.PoultryProduct
import com.example.data.SaleType
import com.example.data.StoreSettings
import com.example.data.formatBalanceStatus
import com.example.data.formatDateTime
import com.example.data.formatInputNumber
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.formatWeight
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.data.parseLongInput
import com.example.data.parseNumberInput
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen

@Composable
fun MetricPillCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(if (compact) 12.dp else 16.dp))
            .clickable(onClick = onClick)
    } else modifier
    Surface(
        shape = RoundedCornerShape(if (compact) 12.dp else 16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = cardModifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 6.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 26.dp else 34.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(if (compact) 14.dp else 18.dp)
                )
            }
            Spacer(modifier = Modifier.width(if (compact) 6.dp else 8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall)
                        .copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SaleTypeToggle(
    selected: SaleType,
    onSelect: (SaleType) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(if (compact) 11.dp else 16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 2.dp else 4.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
        ) {
            SaleType.entries.forEach { type ->
                val isSelected = selected == type
                val bg = when {
                    isSelected && type == SaleType.WHOLESALE -> AmberWholesale
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> Color.Transparent
                }
                val fg = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = if (compact) 36.dp else 48.dp)
                        .clip(RoundedCornerShape(if (compact) 9.dp else 12.dp))
                        .background(bg)
                        .clickable { onSelect(type) }
                        .testTag("sale_mode_${type.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (type == SaleType.WHOLESALE) "بيع جملة (بالأقفاص)" else "بيع قطاعي (بالفرخة)",
                        style = if (compact) MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        else MaterialTheme.typography.labelLarge,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun StatusChip(
    text: String,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onPrimaryAction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("empty_primary_action")
                ) {
                    Text(primaryActionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSecondaryAction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("empty_secondary_action")
                ) {
                    Text(secondaryActionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    compact: Boolean = false
) {
    if (compact) {
        val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .then(tagMod)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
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
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (value.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { onValueChange("") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "مسح البحث",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = if (value.isNotEmpty()) {
                {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchableCustomerPickerSheet(
    title: String,
    customers: List<Customer>,
    currency: String,
    cashOptionLabel: String,
    addNewOptionLabel: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onSelect: (Customer?) -> Unit,
    onAddNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(customers, query) {
        if (query.isBlank()) customers
        else customers.filter {
            matchesSearch(query, it.name, it.phone, it.typeEnum().badgeAr, it.notes)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }
            AppSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "ابحث بالاسم أو رقم الهاتف أو التصنيف...",
                testTag = "customer_picker_search"
            )
            OutlinedButton(
                onClick = onAddNew,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(addNewOptionLabel, color = accentColor, fontWeight = FontWeight.Bold)
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (query.isBlank()) {
                    item(key = "__cash__") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(null) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cashOptionLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item(key = "__empty__") {
                        Text(
                            text = "لا توجد نتائج مطابقة للبحث",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp)
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { cust ->
                        val balColor = when {
                            cust.debtBalance > 0.01 -> MaterialTheme.colorScheme.error
                            cust.debtBalance < -0.01 -> Color(0xFF0D9488)
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(cust) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${cust.name} (${cust.typeEnum().badgeAr})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (cust.phone.isNotBlank()) {
                                        Text(
                                            text = localizeNumber(cust.phone),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = formatBalanceStatus(cust.debtBalance, currency),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = balColor
                                )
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
fun BulkPriceEditorSheet(
    products: List<PoultryProduct>,
    currency: String,
    onSave: (List<PoultryProduct>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val filteredProducts = remember(products, searchQuery) {
        if (searchQuery.isBlank()) products
        else products.filter { matchesSearch(searchQuery, it.name, it.categoryEnum().labelAr, it.notes) }
    }
    val retailMap = remember(products) {
        mutableStateMapOf<String, String>().apply {
            products.forEach { put(it.id, formatInputNumber(it.retailPricePerKg)) }
        }
    }
    val wholesaleMap = remember(products) {
        mutableStateMapOf<String, String>().apply {
            products.forEach { put(it.id, formatInputNumber(it.wholesalePricePerKg)) }
        }
    }
    val costMap = remember(products) {
        mutableStateMapOf<String, String>().apply {
            products.forEach { put(it.id, formatInputNumber(it.costPerKg)) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تعديل أسعار اليوم السريع",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "عدّل أسعار القطاعي والجملة والتكلفة دفعة واحدة ($currency/كجم)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            AppSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "ابحث عن صنف لتعديل سعره...",
                testTag = "bulk_price_search_input"
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredProducts, key = { it.id }) { prod ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = prod.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = retailMap[prod.id].orEmpty(),
                                    onValueChange = { retailMap[prod.id] = it },
                                    label = { Text("قطاعي") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = wholesaleMap[prod.id].orEmpty(),
                                    onValueChange = { wholesaleMap[prod.id] = it },
                                    label = { Text("جملة") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = costMap[prod.id].orEmpty(),
                                    onValueChange = { costMap[prod.id] = it },
                                    label = { Text("التكلفة") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    val updated = products.map { p ->
                        p.copy(
                            retailPricePerKg = retailMap[p.id]?.let(::parseNumberInput) ?: p.retailPricePerKg,
                            wholesalePricePerKg = wholesaleMap[p.id]?.let(::parseNumberInput) ?: p.wholesalePricePerKg,
                            costPerKg = costMap[p.id]?.let(::parseNumberInput) ?: p.costPerKg
                        )
                    }
                    onSave(updated)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_bulk_prices_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("حفظ جميع الأسعار", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorSheet(
    existing: PoultryProduct?,
    currency: String,
    onSave: (PoultryProduct) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.categoryEnum() ?: PoultryCategory.WHITE) }
    var retailPrice by remember(existing) { mutableStateOf(existing?.retailPricePerKg?.takeIf { it > 0 }?.toString().orEmpty()) }
    var wholesalePrice by remember(existing) { mutableStateOf(existing?.wholesalePricePerKg?.takeIf { it > 0 }?.toString().orEmpty()) }
    var costPrice by remember(existing) { mutableStateOf(existing?.costPerKg?.takeIf { it > 0 }?.toString().orEmpty()) }
    var stockBirds by remember(existing) { mutableStateOf(existing?.stockBirds?.toString() ?: "0") }
    var stockKg by remember(existing) { mutableStateOf(existing?.stockKg?.toString() ?: "0") }
    var lowStock by remember(existing) { mutableStateOf(existing?.lowStockBirds?.toString() ?: "10") }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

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
                Text(
                    text = if (existing == null) "إضافة صنف جديد" else "تعديل الصنف",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (existing != null && onDelete != null) {
                    IconButton(onClick = { onDelete(existing.id) }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف الصنف",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم الصنف (مثال: فراخ بيضاء)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            Text(
                text = "التصنيف",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PoultryCategory.entries.chunked(4).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItems.forEach { cat ->
                            val selected = category == cat
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clickable { category = cat }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                                    Text(
                                        text = cat.labelAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = retailPrice,
                    onValueChange = { retailPrice = it },
                    label = { Text("قطاعي ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = wholesalePrice,
                    onValueChange = { wholesalePrice = it },
                    label = { Text("جملة ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = costPrice,
                    onValueChange = { costPrice = it },
                    label = { Text("سعر التكلفة") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lowStock,
                    onValueChange = { lowStock = it },
                    label = { Text("تنبيه نقص (عدد)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stockBirds,
                    onValueChange = { stockBirds = it },
                    label = { Text("المخزون (عدد)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = stockKg,
                    onValueChange = { stockKg = it },
                    label = { Text("المخزون (كجم)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    onSave(
                        (existing ?: PoultryProduct()).copy(
                            name = name.trim(),
                            category = category.name,
                            retailPricePerKg = parseNumberInput(retailPrice) ?: 0.0,
                            wholesalePricePerKg = parseNumberInput(wholesalePrice) ?: 0.0,
                            costPerKg = parseNumberInput(costPrice) ?: 0.0,
                            stockBirds = parseLongInput(stockBirds) ?: 0L,
                            stockKg = parseNumberInput(stockKg) ?: 0.0,
                            lowStockBirds = parseLongInput(lowStock) ?: 10L,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("حفظ الصنف", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceReceiptSheet(
    invoice: Invoice,
    store: StoreSettings,
    onPrintPdf: () -> Unit,
    onShareWhatsapp: () -> Unit,
    onSendTelegram: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onVoid: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إيصال الفاتورة",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(
                    text = invoice.statusEnum().labelAr,
                    tint = if (invoice.statusEnum() == InvoiceStatus.VOIDED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    containerColor = if (invoice.statusEnum() == InvoiceStatus.VOIDED) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Thermal-style receipt card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = store.storeName,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (store.phone.isNotBlank()) {
                        Text(
                            text = store.phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val invKind = invoice.invoiceKindEnum()
                    val partyLabel = if (invKind == InvoiceKind.PURCHASE) "المورد / المزرعة" else "العميل / التاجر"
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    ReceiptRow("رقم الفاتورة", invoice.invoiceNumber)
                    ReceiptRow(
                        label = "نوع العملية",
                        value = invKind.labelAr,
                        bold = true,
                        valueColor = if (invKind == InvoiceKind.PURCHASE) Color(0xFF0D9488) else MaterialTheme.colorScheme.primary
                    )
                    if (invKind == InvoiceKind.SALE) {
                        ReceiptRow("نوع البيع", invoice.saleTypeEnum().labelAr)
                    }
                    ReceiptRow(partyLabel, invoice.customerName)
                    if (invoice.sellerName.isNotBlank()) {
                        ReceiptRow("البائع / المسجل", invoice.sellerName)
                    }
                    ReceiptRow("طريقة الدفع", invoice.paymentEnum().labelAr)
                    ReceiptRow("التاريخ", formatDateTime(invoice.createdAt))
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    invoice.items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.productName, style = MaterialTheme.typography.titleSmall)
                                val sub = buildString {
                                    if (item.birdCount > 0) append("${localizeNumber(item.birdCount)} فرخة • ")
                                    if (item.crateCount > 0) append("${localizeNumber(item.crateCount)} قفص (قائم ${formatNumber(item.grossWeightKg)} - فارغ ${formatNumber(item.tareWeightKg)}) • ")
                                    append("صافي ${formatWeight(item.netWeightKg)}")
                                }
                                Text(
                                    sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${formatNumber(item.pricePerKg)} ${store.currency}/كجم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatMoney(item.lineTotal, store.currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    ReceiptRow("إجمالي الطيور", "${invoice.totalBirds} فرخة")
                    ReceiptRow("إجمالي الصافي", formatWeight(invoice.totalNetKg))
                    if (invoice.discount > 0.0) {
                        ReceiptRow("الخصم", "- ${formatMoney(invoice.discount, store.currency)}")
                    }
                    ReceiptRow("الإجمالي النهائي", formatMoney(invoice.totalAmount, store.currency), bold = true)
                    ReceiptRow("المدفوع من الفاتورة", formatMoney(invoice.paidAmount, store.currency))
                    if (invoice.remainingAmount > 0.0) {
                        ReceiptRow(
                            "المتبقي (آجل)",
                            formatMoney(invoice.remainingAmount, store.currency),
                            valueColor = MaterialTheme.colorScheme.error,
                            bold = true
                        )
                    }
                    if (invoice.customerId.isNotBlank() || invoice.previousDebt != 0.0 || invoice.oldDebtPaid > 0.0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        ReceiptRow(
                            label = "الرصيد السابق للحساب",
                            value = formatBalanceStatus(invoice.previousDebt, store.currency),
                            bold = invoice.previousDebt != 0.0,
                            valueColor = when {
                                invoice.previousDebt > 0.0 -> MaterialTheme.colorScheme.error
                                invoice.previousDebt < 0.0 -> Color(0xFF0D9488)
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                        if (invoice.oldDebtPaid > 0.0) {
                            ReceiptRow(
                                label = "المسدد من الحساب القديم",
                                value = "- ${formatMoney(invoice.oldDebtPaid, store.currency)}",
                                bold = true,
                                valueColor = MaterialTheme.colorScheme.primary
                            )
                            ReceiptRow(
                                label = "إجمالي المدفوع (الفاتورة + القديم)",
                                value = formatMoney(invoice.totalCollected(), store.currency),
                                bold = true,
                                valueColor = MaterialTheme.colorScheme.primary
                            )
                        }
                        val totalAfter = invoice.totalDebtAfter()
                        ReceiptRow(
                            label = "صافي الرصيد بعد الفاتورة",
                            value = formatBalanceStatus(totalAfter, store.currency),
                            bold = true,
                            valueColor = when {
                                totalAfter > 0.0 -> MaterialTheme.colorScheme.error
                                totalAfter < 0.0 -> Color(0xFF0D9488)
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                    if (invoice.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "ملاحظة: ${invoice.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (invoice.statusEnum() == InvoiceStatus.COMPLETED && onEdit != null) {
                Button(
                    onClick = onEdit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("receipt_edit_invoice_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تعديل الفاتورة", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = onPrintPdf,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("receipt_print_pdf_button")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("طباعة الفاتورة PDF", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onShareWhatsapp,
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("receipt_whatsapp_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("واتساب PDF", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onSendTelegram,
                    colors = ButtonDefaults.buttonColors(containerColor = TelegramBlue),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("receipt_telegram_button")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تيليجرام PDF", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (invoice.statusEnum() == InvoiceStatus.COMPLETED && onVoid != null) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onVoid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        "إلغاء الفاتورة وإرجاع الكمية للمخزون",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerEditorSheet(
    existing: Customer?,
    currency: String,
    initialType: CustomerType = CustomerType.WHOLESALE,
    useDialog: Boolean = false,
    isSaving: Boolean = false,
    onSave: (Customer) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var phone by remember(existing) { mutableStateOf(existing?.phone.orEmpty()) }
    var type by remember(existing, initialType) {
        mutableStateOf(existing?.typeEnum() ?: initialType)
    }
    var openingDebt by remember(existing) {
        mutableStateOf(
            existing?.debtBalance?.let { kotlin.math.abs(it) }?.takeIf { it > 0.0 }?.toString().orEmpty()
        )
    }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var contactNotice by remember { mutableStateOf<String?>(null) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val contactUri = result.data?.data
            if (contactUri != null) {
                runCatching {
                    val projection = arrayOf(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    )
                    context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            val pickedName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                            val pickedNumber = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                            val cleanPhone = pickedNumber.replace(Regex("[\\s\\-()]"), "").trim()
                            if (pickedName.isNotBlank()) name = pickedName
                            if (cleanPhone.isNotBlank()) phone = cleanPhone
                            contactNotice = if (pickedName.isNotBlank() || cleanPhone.isNotBlank()) {
                                "تم استيراد بيانات جهة الاتصال بنجاح."
                            } else {
                                "لم يتم العثور على اسم أو رقم في جهة الاتصال المختارة."
                            }
                        }
                    } ?: run {
                        contactNotice = "تعذر قراءة بيانات جهة الاتصال."
                    }
                }.onFailure {
                    contactNotice = "تعذر استيراد جهة الاتصال على هذا الجهاز."
                }
            }
        }
    }

    val bodyContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = if (useDialog) 16.dp else 0.dp)
                .padding(bottom = if (useDialog) 16.dp else 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        existing != null -> "تعديل بيانات الحساب"
                        type == CustomerType.SUPPLIER -> "إضافة مورد / مزرعة جديدة"
                        else -> "إضافة عميل / تاجر جديد"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (existing != null && onDelete != null) {
                    IconButton(onClick = { onDelete(existing.id) }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف الحساب",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                    runCatching {
                        contactPickerLauncher.launch(intent)
                    }.onFailure {
                        contactNotice = "لا يوجد تطبيق جهات اتصال متاح على هذا الجهاز."
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("import_contact_button")
            ) {
                Icon(Icons.Rounded.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("استيراد من جهات الاتصال بالهاتف", style = MaterialTheme.typography.labelLarge)
            }

            contactNotice?.let { notice ->
                Text(
                    text = notice,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (notice.contains("بنجاح")) WhatsAppGreen else MaterialTheme.colorScheme.error
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (type == CustomerType.SUPPLIER) "اسم المورد / المزرعة" else "الاسم") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("رقم الهاتف / واتساب") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_phone_input")
            )

            Text(
                text = "التصنيف",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val options = listOf(
                    Triple(CustomerType.WHOLESALE, "تاجر جملة", AmberWholesale),
                    Triple(CustomerType.RETAIL, "عميل قطاعي", MaterialTheme.colorScheme.primary),
                    Triple(CustomerType.SUPPLIER, "مورد / مزرعة", Color(0xFF0D9488))
                )
                options.forEach { (t, label, tint) ->
                    val sel = type == t
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) tint else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { type = t }
                            .testTag("customer_type_${t.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            val balanceLabel = if (type == CustomerType.SUPPLIER) {
                "رصيد مستحق للمورد (له عندنا - اختياري $currency)"
            } else {
                "رصيد آجل سابق (عليه لنا - اختياري $currency)"
            }
            OutlinedTextField(
                value = openingDebt,
                onValueChange = { openingDebt = it },
                label = { Text(balanceLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_opening_debt_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val rawOpening = (parseNumberInput(openingDebt) ?: 0.0).coerceAtLeast(0.0)
                    val initialBalance = if (type == CustomerType.SUPPLIER) -rawOpening else rawOpening
                    onSave(
                        (existing ?: Customer()).copy(
                            name = name.trim(),
                            phone = phone.trim(),
                            customerType = type.name,
                            debtBalance = initialBalance,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = name.isNotBlank() && !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_customer_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isSaving) "جاري الحفظ..." else "حفظ البيانات", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (useDialog) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .heightIn(max = 680.dp)
            ) {
                bodyContent()
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
            bodyContent()
        }
    }
}

