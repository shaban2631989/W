package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PoultryProduct
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.data.formatNumber
import com.example.data.formatWeight
import com.example.ui.components.BulkPriceEditorSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricPillCard
import com.example.ui.components.ProductEditorSheet
import com.example.ui.components.StatusChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWholesale

@Composable
fun InventoryScreen(
    store: StoreSettings,
    productsState: UiState<List<PoultryProduct>>,
    onSaveProduct: (PoultryProduct, () -> Unit) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onBulkUpdatePrices: (List<PoultryProduct>, () -> Unit) -> Unit,
    onAddStarterProducts: () -> Unit,
    onRecordShipment: (PoultryProduct, Long, Double, Double, () -> Unit) -> Unit,
    onRecordMortality: (PoultryProduct, Long, Double, String, () -> Unit) -> Unit,
    onPrintInventoryPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingProduct by remember { mutableStateOf<PoultryProduct?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showBulkPriceSheet by remember { mutableStateOf(false) }
    var shipmentProduct by remember { mutableStateOf<PoultryProduct?>(null) }
    var mortalityProduct by remember { mutableStateOf<PoultryProduct?>(null) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val filtered = remember(products, searchQuery) {
        if (searchQuery.isBlank()) products
        else products.filter {
            it.name.contains(searchQuery.trim(), ignoreCase = true) ||
                it.categoryEnum().labelAr.contains(searchQuery.trim(), ignoreCase = true)
        }
    }
    val totalBirds = products.sumOf { it.stockBirds }
    val totalKg = products.sumOf { it.stockKg }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("المخزون والوارد والنافق", style = MaterialTheme.typography.titleLarge)
                Text(
                    "تابع عدد الطيور والأوزان وعدّل الأسعار فوراً",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (products.isNotEmpty()) {
                IconButton(
                    onClick = onPrintInventoryPdf,
                    modifier = Modifier.testTag("inventory_print_pdf_button")
                ) {
                    Icon(
                        Icons.Rounded.Print,
                        contentDescription = "طباعة جرد المخزون PDF",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedButton(
                    onClick = { showBulkPriceSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("الأسعار", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Button(
                onClick = { showAddSheet = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("inventory_add_product_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("صنف")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPillCard(
                label = "إجمالي الطيور بالمخزن",
                value = "$totalBirds طائر",
                icon = Icons.Rounded.Inventory2,
                tint = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.weight(1f)
            )
            MetricPillCard(
                label = "الوزن التقديري",
                value = formatWeight(totalKg),
                icon = Icons.Rounded.LocalShipping,
                tint = AmberWholesale,
                containerColor = AmberContainer,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (products.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث عن نوع الفراخ...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        when (productsState) {
            is UiState.Loading -> Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            is UiState.Error -> EmptyStateCard(
                icon = Icons.Rounded.WarningAmber,
                title = "تعذر تحميل المخزون",
                subtitle = productsState.message
            )

            is UiState.Success -> {
                if (products.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Inventory2,
                        title = "لا توجد أصناف مسجلة بعد",
                        subtitle = "أضف أنواع الفراخ الحية لإدارة المخزون والوارد والنافق.",
                        primaryActionLabel = "إضافة الأصناف الأساسية",
                        onPrimaryAction = onAddStarterProducts,
                        secondaryActionLabel = "إضافة صنف جديد",
                        onSecondaryAction = { showAddSheet = true }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { prod ->
                            val isLow = prod.stockBirds <= prod.lowStockBirds
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isLow) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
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
                                                    text = prod.name,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                if (isLow) {
                                                    StatusChip(
                                                        text = "مخزون منخفض",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        containerColor = MaterialTheme.colorScheme.errorContainer
                                                    )
                                                }
                                            }
                                            Text(
                                                text = prod.categoryEnum().labelAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { editingProduct = prod }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل ${prod.name}")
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
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        PriceMiniCol("قطاعي", "${formatNumber(prod.retailPricePerKg)} ${store.currency}", MaterialTheme.colorScheme.primary)
                                        PriceMiniCol("جملة", "${formatNumber(prod.wholesalePricePerKg)} ${store.currency}", AmberWholesale)
                                        PriceMiniCol("تكلفة", "${formatNumber(prod.costPerKg)} ${store.currency}", MaterialTheme.colorScheme.onSurfaceVariant)
                                        PriceMiniCol("الرصيد", "${prod.stockBirds} / ${formatNumber(prod.stockKg)}كجم", MaterialTheme.colorScheme.onSurface)
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { shipmentProduct = prod },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("وارد جديد", style = MaterialTheme.typography.labelLarge)
                                        }
                                        OutlinedButton(
                                            onClick = { mortalityProduct = prod },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("تسجيل نافق", style = MaterialTheme.typography.labelLarge)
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

    if (showAddSheet || editingProduct != null) {
        ProductEditorSheet(
            existing = editingProduct,
            currency = store.currency,
            onSave = { prod ->
                onSaveProduct(prod) {
                    showAddSheet = false
                    editingProduct = null
                }
            },
            onDelete = editingProduct?.let { { id -> onDeleteProduct(id); editingProduct = null } },
            onDismiss = {
                showAddSheet = false
                editingProduct = null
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

    shipmentProduct?.let { prod ->
        ShipmentSheet(
            product = prod,
            currency = store.currency,
            onConfirm = { birds, kg, cost ->
                onRecordShipment(prod, birds, kg, cost) { shipmentProduct = null }
            },
            onDismiss = { shipmentProduct = null }
        )
    }

    mortalityProduct?.let { prod ->
        MortalitySheet(
            product = prod,
            onConfirm = { birds, kg, notes ->
                onRecordMortality(prod, birds, kg, notes) { mortalityProduct = null }
            },
            onDismiss = { mortalityProduct = null }
        )
    }
}

@Composable
private fun PriceMiniCol(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShipmentSheet(
    product: PoultryProduct,
    currency: String,
    onConfirm: (Long, Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var birds by remember { mutableStateOf("") }
    var kg by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf(formatNumber(product.costPerKg).replace(",", "")) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("تسجيل وارد جديد — ${product.name}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
            }
            OutlinedTextField(
                value = birds,
                onValueChange = { birds = it },
                label = { Text("عدد الطيور الواردة") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = kg,
                onValueChange = { kg = it },
                label = { Text("الوزن الصافي الوارد (كجم)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = cost,
                onValueChange = { cost = it },
                label = { Text("سعر شراء الكيلو ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onConfirm(
                        birds.toLongOrNull() ?: 0L,
                        kg.toDoubleOrNull() ?: 0.0,
                        cost.toDoubleOrNull() ?: product.costPerKg
                    )
                },
                enabled = (birds.toLongOrNull() ?: 0L) > 0 || (kg.toDoubleOrNull() ?: 0.0) > 0.0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("إضافة للمخزون", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MortalitySheet(
    product: PoultryProduct,
    onConfirm: (Long, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var birds by remember { mutableStateOf("1") }
    var kg by remember { mutableStateOf("") }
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
                Text("تسجيل نافق / هالك — ${product.name}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "إغلاق") }
            }
            OutlinedTextField(
                value = birds,
                onValueChange = { birds = it },
                label = { Text("عدد الطيور النافقة") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = kg,
                onValueChange = { kg = it },
                label = { Text("الوزن التقديري للنافق (كجم)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("السبب / ملاحظات (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onConfirm(birds.toLongOrNull() ?: 0L, kg.toDoubleOrNull() ?: 0.0, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                enabled = (birds.toLongOrNull() ?: 0L) > 0 || (kg.toDoubleOrNull() ?: 0.0) > 0.0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("تأكيد خصم النافق", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
