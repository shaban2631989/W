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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Customer
import com.example.data.CustomerPayment
import com.example.data.Expense
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceStatus
import com.example.data.PaymentKind
import com.example.data.PoultryProduct
import com.example.data.StoreSettings
import com.example.data.formatBalanceStatus
import com.example.data.formatDateTime
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.formatWeight
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.example.ui.components.AppSearchField
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.DriveAmber
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen
import kotlinx.coroutines.delay

private enum class GlobalSearchFilter(val label: String) {
    ALL("الكل"),
    CUSTOMERS("العملاء"),
    INVOICES("الفواتير"),
    PRODUCTS("الأصناف"),
    VOUCHERS("السندات"),
    SHORTCUTS("الأقسام")
}

private data class GlobalShortcutItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeGlobalSearchSheet(
    store: StoreSettings,
    products: List<PoultryProduct>,
    customers: List<Customer>,
    invoices: List<Invoice>,
    payments: List<CustomerPayment>,
    expenses: List<Expense>,
    onSelectCustomer: (Customer) -> Unit,
    onSelectInvoice: (Invoice) -> Unit,
    onSelectProduct: () -> Unit,
    onSelectPayment: (CustomerPayment) -> Unit,
    onSelectExpense: (Expense) -> Unit,
    onOpenPos: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenInvoicesList: () -> Unit,
    onOpenBulkPrices: () -> Unit,
    onOpenReceiptVoucher: () -> Unit,
    onOpenPaymentVoucher: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenOverdue: () -> Unit,
    onOpenCustomerPdfPicker: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenLocalBackups: () -> Unit,
    onOpenTeamSync: () -> Unit,
    onOpenSmartAssistant: () -> Unit,
    onOpenSettings: () -> Unit,
    onExportExcel: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(GlobalSearchFilter.ALL) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
    }

    val shortcuts = remember(
        onOpenPos, onOpenInventory, onOpenCustomers, onOpenReports,
        onOpenInvoicesList, onOpenBulkPrices, onOpenReceiptVoucher, onOpenPaymentVoucher,
        onOpenNotes, onOpenOverdue, onOpenCustomerPdfPicker, onOpenBackup,
        onOpenLocalBackups, onOpenTeamSync, onOpenSmartAssistant, onOpenSettings, onExportExcel
    ) {
        listOf(
            GlobalShortcutItem("pos", "شاشة البيع والكاشير", "إنشاء فاتورة بيع أو شراء جديدة", "كاشير بيع شراء فاتورة جديدة وزن ميزان pos", Icons.Rounded.PointOfSale, WhatsAppGreen, onOpenPos),
            GlobalShortcutItem("invoices", "جميع الفواتير", "عرض وبحث وتعديل الفواتير السابقة", "فواتير إيصالات مبيعات مشتريات ملغاة", Icons.Rounded.ReceiptLong, TelegramBlue, onOpenInvoicesList),
            GlobalShortcutItem("customers", "العملاء والتجار والموردون", "الحسابات والديون وكشوف الحساب", "عملاء تجار موردين حسابات ديون ذمم", Icons.Rounded.Groups, AmberWholesale, onOpenCustomers),
            GlobalShortcutItem("inventory", "المخزون والأصناف", "إدارة الكميات والوارد والنافق", "مخزون أصناف فراخ وارد نافق هالك طيور", Icons.Rounded.Inventory2, Color(0xFF0D9488), onOpenInventory),
            GlobalShortcutItem("prices", "تعديل أسعار اليوم السريع", "تحديث قطاعي وجملة وتكلفة دفعة واحدة", "أسعار سعر الكيلو بورصة جملة قطاعي تكلفة", Icons.Rounded.PriceChange, AmberWholesale, onOpenBulkPrices),
            GlobalShortcutItem("receipt", "إضافة سند قبض", "تحصيل دفعة من عميل أو تاجر", "سند قبض تحصيل دفعة سداد", Icons.Rounded.CallReceived, WhatsAppGreen, onOpenReceiptVoucher),
            GlobalShortcutItem("payment", "إضافة سند صرف / مصروف", "تسجيل مصروفات يومية أو علف أو عمالة", "سند صرف مصروف مصروفات علف كهرباء يومية", Icons.Rounded.CallMade, Color(0xFFDC2626), onOpenPaymentVoucher),
            GlobalShortcutItem("reports", "مركز التقارير والتحليلات", "الأرباح والمبيعات والذمم والرسوم", "تقارير أرباح تحليلات رسوم مبيعات يومية شهرية", Icons.Rounded.Assessment, Color(0xFF7C3AED), onOpenReports),
            GlobalShortcutItem("overdue", "تذكيرات التحصيل والمتأخرين", "متابعة العملاء المتأخرين عن السداد", "متأخرين تذكير تحصيل موعد سداد ديون", Icons.Rounded.NotificationsActive, Color(0xFFDC2626), onOpenOverdue),
            GlobalShortcutItem("pdf", "كشف حساب عميل PDF", "طباعة أو إرسال كشف حساب بالواتساب", "pdf كشف حساب طباعة واتساب إرسال", Icons.Rounded.PictureAsPdf, WhatsAppGreen, onOpenCustomerPdfPicker),
            GlobalShortcutItem("excel", "تصدير Excel", "مشاركة جدول البيانات الكامل", "excel إكسل تصدير شيت ملف", Icons.Rounded.TableChart, WhatsAppGreen, onExportExcel),
            GlobalShortcutItem("notes", "الملاحظات السريعة", "مفكرة المحل والمهام اليومية", "ملاحظات مفكرة مهام تدوين", Icons.Rounded.EditNote, TelegramBlue, onOpenNotes),
            GlobalShortcutItem("assistant", "المساعد الذكي", "اسأل عن مبيعاتك وديونك وأصنافك", "مساعد ذكي ai سؤال تحليل", Icons.Rounded.AutoAwesome, Color(0xFF7C3AED), onOpenSmartAssistant),
            GlobalShortcutItem("backup", "النسخ الاحتياطي وقوقل درايف", "حفظ واستعادة البيانات سحابياً", "نسخ احتياطي درايف google drive استعادة تليجرام", Icons.Rounded.Backup, DriveAmber, onOpenBackup),
            GlobalShortcutItem("local_backup", "النسخ المحلية على الهاتف", "إدارة واستعادة النسخ المحفوظة محلياً", "محلي نسخة محلية هاتف استعادة", Icons.Rounded.PhoneAndroid, WhatsAppGreen, onOpenLocalBackups),
            GlobalShortcutItem("team", "المزامنة وحساب الفريق", "مزامنة البيانات بين الهواتف", "مزامنة فريق سحابة حساب جوجل ربط هاتف", Icons.Rounded.Sync, TelegramBlue, onOpenTeamSync),
            GlobalShortcutItem("settings", "الإعدادات والتخصيص", "اسم المحل والعملة والمظهر والوزن الافتراضي", "إعدادات مظهر ثيم داكن عملة قفص فارغ محل", Icons.Rounded.Settings, Color(0xFF475569), onOpenSettings)
        )
    }

    val matchedCustomers = remember(customers, query) {
        if (query.isBlank()) emptyList()
        else customers.filter {
            matchesSearch(query, it.name, it.phone, it.typeEnum().badgeAr, it.notes, it.debtBalance.toString())
        }.take(25)
    }
    val matchedInvoices = remember(invoices, query) {
        if (query.isBlank()) emptyList()
        else invoices.filter { inv ->
            val itemsText = inv.items.joinToString(" ") { it.productName }
            matchesSearch(
                query,
                inv.invoiceNumber,
                inv.customerName,
                inv.sellerName,
                inv.paymentEnum().labelAr,
                inv.invoiceKindEnum().labelAr,
                if (inv.statusEnum() == InvoiceStatus.VOIDED) "ملغاة" else "",
                inv.notes,
                inv.totalAmount.toString(),
                itemsText
            )
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(25)
    }
    val matchedProducts = remember(products, query) {
        if (query.isBlank()) emptyList()
        else products.filter {
            matchesSearch(
                query,
                it.name,
                it.categoryEnum().labelAr,
                it.notes,
                it.retailPricePerKg.toString(),
                it.wholesalePricePerKg.toString(),
                it.costPerKg.toString()
            )
        }.take(25)
    }
    val matchedPayments = remember(payments, query) {
        if (query.isBlank()) emptyList()
        else payments.filter {
            matchesSearch(query, it.customerName, it.paymentKindEnum().labelAr, it.paymentEnum().labelAr, it.sellerName, it.notes, it.amount.toString())
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(20)
    }
    val matchedExpenses = remember(expenses, query) {
        if (query.isBlank()) emptyList()
        else expenses.filter {
            matchesSearch(query, it.title, it.categoryEnum().labelAr, it.notes, it.amount.toString())
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }.take(20)
    }
    val matchedShortcuts = remember(shortcuts, query) {
        if (query.isBlank()) shortcuts
        else shortcuts.filter {
            matchesSearch(query, it.title, it.subtitle, it.keywords)
        }
    }

    val totalVouchers = matchedPayments.size + matchedExpenses.size
    val totalResults = matchedCustomers.size + matchedInvoices.size + matchedProducts.size + totalVouchers + matchedShortcuts.size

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "بحث شامل في التطبيق",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            AppSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "ابحث عن عميل، فاتورة، صنف، سند، تقرير، إعداد...",
                modifier = Modifier.focusRequester(focusRequester),
                testTag = "global_search_input"
            )

            if (query.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlobalSearchFilter.entries.forEach { f ->
                        val count = when (f) {
                            GlobalSearchFilter.ALL -> totalResults
                            GlobalSearchFilter.CUSTOMERS -> matchedCustomers.size
                            GlobalSearchFilter.INVOICES -> matchedInvoices.size
                            GlobalSearchFilter.PRODUCTS -> matchedProducts.size
                            GlobalSearchFilter.VOUCHERS -> totalVouchers
                            GlobalSearchFilter.SHORTCUTS -> matchedShortcuts.size
                        }
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = {
                                Text(
                                    "${f.label} (${localizeNumber(count)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (query.isBlank()) {
                    item(key = "hdr_quick") {
                        Text(
                            text = "انتقال سريع إلى أي قسم أو أداة",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(shortcuts, key = { "sc_${it.id}" }) { item ->
                        GlobalShortcutRow(item) {
                            onDismiss()
                            item.onClick()
                        }
                    }
                } else if (totalResults == 0) {
                    item(key = "no_results") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لا توجد نتائج مطابقة لـ «$query». جرّب البحث باسم أو رقم هاتف أو رقم فاتورة أو قسم آخر.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    if ((filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.CUSTOMERS) && matchedCustomers.isNotEmpty()) {
                        item(key = "hdr_cust") {
                            SearchSectionHeader("العملاء والتجار والموردون (${localizeNumber(matchedCustomers.size)})")
                        }
                        items(matchedCustomers, key = { "cust_${it.id}" }) { cust ->
                            val balColor = when {
                                cust.debtBalance > 0.01 -> MaterialTheme.colorScheme.error
                                cust.debtBalance < -0.01 -> Color(0xFF0D9488)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            GlobalResultCard(
                                icon = Icons.Rounded.Groups,
                                tint = balColor,
                                title = "${cust.name} (${cust.typeEnum().badgeAr})",
                                subtitle = if (cust.phone.isNotBlank()) localizeNumber(cust.phone) else cust.notes.ifBlank { "اضغط لعرض كشف الحساب" },
                                trailing = formatBalanceStatus(cust.debtBalance, store.currency),
                                trailingColor = balColor
                            ) {
                                onDismiss()
                                onSelectCustomer(cust)
                            }
                        }
                    }

                    if ((filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.INVOICES) && matchedInvoices.isNotEmpty()) {
                        item(key = "hdr_inv") {
                            SearchSectionHeader("الفواتير (${localizeNumber(matchedInvoices.size)})")
                        }
                        items(matchedInvoices, key = { "inv_${it.id}" }) { inv ->
                            val isVoid = inv.statusEnum() == InvoiceStatus.VOIDED
                            val isPurchase = inv.invoiceKindEnum() == InvoiceKind.PURCHASE
                            val tint = when {
                                isVoid -> MaterialTheme.colorScheme.error
                                isPurchase -> Color(0xFF0D9488)
                                else -> TelegramBlue
                            }
                            GlobalResultCard(
                                icon = Icons.Rounded.ReceiptLong,
                                tint = tint,
                                title = "${inv.invoiceNumber} • ${inv.customerName}",
                                subtitle = "${inv.invoiceKindEnum().labelAr} • ${formatWeight(inv.totalNetKg)} • ${formatDateTime(inv.createdAt)}",
                                trailing = if (isVoid) "ملغاة" else formatMoney(inv.totalAmount, store.currency),
                                trailingColor = tint
                            ) {
                                onDismiss()
                                onSelectInvoice(inv)
                            }
                        }
                    }

                    if ((filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.PRODUCTS) && matchedProducts.isNotEmpty()) {
                        item(key = "hdr_prod") {
                            SearchSectionHeader("الأصناف والمخزون (${localizeNumber(matchedProducts.size)})")
                        }
                        items(matchedProducts, key = { "prod_${it.id}" }) { prod ->
                            GlobalResultCard(
                                icon = Icons.Rounded.Inventory2,
                                tint = Color(0xFF0D9488),
                                title = prod.name,
                                subtitle = "${prod.categoryEnum().labelAr} • متاح ${localizeNumber(prod.stockBirds)} طائر (${formatWeight(prod.stockKg)})",
                                trailing = "${formatNumber(prod.retailPricePerKg)} ${store.currency}",
                                trailingColor = MaterialTheme.colorScheme.primary
                            ) {
                                onDismiss()
                                onSelectProduct()
                            }
                        }
                    }

                    if ((filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.VOUCHERS) && matchedPayments.isNotEmpty()) {
                        item(key = "hdr_pay") {
                            SearchSectionHeader("سندات القبض والتحصيل (${localizeNumber(matchedPayments.size)})")
                        }
                        items(matchedPayments, key = { "pay_${it.id}" }) { p ->
                            val isPayout = p.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT
                            val tint = if (isPayout) Color(0xFF0D9488) else WhatsAppGreen
                            GlobalResultCard(
                                icon = Icons.Rounded.CallReceived,
                                tint = tint,
                                title = p.customerName,
                                subtitle = "${p.paymentKindEnum().labelAr} • ${p.paymentEnum().labelAr} • ${formatDateTime(p.createdAt)}",
                                trailing = formatMoney(p.amount, store.currency),
                                trailingColor = tint
                            ) {
                                onDismiss()
                                onSelectPayment(p)
                            }
                        }
                    }

                    if ((filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.VOUCHERS) && matchedExpenses.isNotEmpty()) {
                        item(key = "hdr_exp") {
                            SearchSectionHeader("سندات الصرف والمصروفات (${localizeNumber(matchedExpenses.size)})")
                        }
                        items(matchedExpenses, key = { "exp_${it.id}" }) { exp ->
                            GlobalResultCard(
                                icon = Icons.Rounded.CallMade,
                                tint = Color(0xFFDC2626),
                                title = exp.title,
                                subtitle = "${exp.categoryEnum().labelAr} • ${formatDateTime(exp.createdAt)}",
                                trailing = formatMoney(exp.amount, store.currency),
                                trailingColor = Color(0xFFDC2626)
                            ) {
                                onDismiss()
                                onSelectExpense(exp)
                            }
                        }
                    }

                    if ((filter == GlobalSearchFilter.ALL || filter == GlobalSearchFilter.SHORTCUTS) && matchedShortcuts.isNotEmpty()) {
                        item(key = "hdr_sc") {
                            SearchSectionHeader("الأقسام والأدوات (${localizeNumber(matchedShortcuts.size)})")
                        }
                        items(matchedShortcuts, key = { "sc_m_${it.id}" }) { item ->
                            GlobalShortcutRow(item) {
                                onDismiss()
                                item.onClick()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
    )
}

@Composable
private fun GlobalShortcutRow(item: GlobalShortcutItem, onClick: () -> Unit) {
    GlobalResultCard(
        icon = item.icon,
        tint = item.tint,
        title = item.title,
        subtitle = item.subtitle,
        trailing = null,
        trailingColor = item.tint,
        onClick = onClick
    )
}

@Composable
private fun GlobalResultCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    trailing: String?,
    trailingColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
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
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!trailing.isNullOrBlank()) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = trailingColor,
                    maxLines = 1
                )
            }
        }
    }
}
