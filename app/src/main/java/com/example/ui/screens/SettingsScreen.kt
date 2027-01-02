package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.example.data.parseIntInput
import com.example.data.parseNumberInput
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.net.Uri
import com.example.auth.BiometricAvailability
import com.example.auth.ManagerBiometricAuth
import com.example.auth.ProtectedScope
import com.example.data.AppAccentPreset
import com.example.data.AppThemeMode
import com.example.data.BackupPreferences
import com.example.data.PoultryProduct
import com.example.data.SaleType
import com.example.data.StoreSettings
import com.example.data.SyncStatusUi
import com.example.data.formatDateTime
import com.example.data.formatFileStamp
import com.example.data.localizeNumber
import com.example.ai.findArabicRegionOption
import com.example.ui.components.AssistantVoiceSettingsPanel
import com.example.ui.components.BulkPriceEditorSheet
import com.example.ui.components.CustomThemeColorsSheet
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.CardWhite
import com.example.ui.theme.DarkCanvas
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DriveAmber
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WarmCanvas
import com.example.ui.theme.WhatsAppGreen

private enum class SettingsSection {
    IDENTITY,
    SECURITY,
    APPEARANCE,
    POS_INVENTORY,
    PDF_PRINT,
    SMART_AI,
    BACKUP_ACCOUNT,
    DATA_TOOLS
}

@Composable
fun SettingsScreen(
    store: StoreSettings,
    prefs: BackupPreferences,
    products: List<PoultryProduct>,
    userEmail: String,
    isLocalMode: Boolean,
    isBusy: Boolean,
    syncStatus: SyncStatusUi = SyncStatusUi(),
    isJoinedSeller: Boolean = false,
    localBackupsCount: Int = 0,
    onSaveStoreSettings: (StoreSettings) -> Unit,
    onUpdatePrefs: ((BackupPreferences) -> BackupPreferences) -> Unit,
    onBulkUpdatePrices: (List<PoultryProduct>, () -> Unit) -> Unit,
    onAddStarterProducts: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenTeamSync: () -> Unit = {},
    onOpenLocalBackups: () -> Unit = {},
    onOpenDriveRestore: () -> Unit = {},
    onOpenTelegramRestore: () -> Unit = {},
    onOpenWhatsappRestore: () -> Unit = {},
    customersCount: Int = 0,
    duplicateGroupsCount: Int = 0,
    onOpenCustomerMaintenance: () -> Unit = {},
    onExportPdfToUri: (Uri) -> Unit,
    onExportExcelToUri: (Uri) -> Unit,
    onRestoreFromUri: (Uri) -> Unit,
    onPrintFullBackupPdf: () -> Unit,
    onResetReportPeriod: () -> Unit,
    onClearLocalInvoices: () -> Unit,
    onRequestSignIn: () -> Unit,
    onSignOut: () -> Unit,
    managerUnlockUntilMillis: Long = 0L,
    onRequireManagerAuth: (ProtectedScope, () -> Unit) -> Unit = { _, action -> action() },
    onLockManagerNow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var storeName by remember(store.storeName) { mutableStateOf(store.storeName) }
    var phone by remember(store.phone) { mutableStateOf(store.phone) }
    var currency by remember(store.currency) { mutableStateOf(store.currency) }
    var crateWeight by remember(store.defaultCrateWeightKg) {
        mutableStateOf(store.defaultCrateWeightKg.toString())
    }

    var storeAddress by remember(prefs.storeAddress) { mutableStateOf(prefs.storeAddress) }
    var invoicePrefix by remember(prefs.invoicePrefix) { mutableStateOf(prefs.invoicePrefix) }
    var invoiceFooter by remember(prefs.invoiceFooter) { mutableStateOf(prefs.invoiceFooter) }
    var defaultLowStock by remember(prefs.defaultLowStockBirds) {
        mutableStateOf(prefs.defaultLowStockBirds.toString())
    }
    var overdueGraceDays by remember(prefs.overdueGraceDays) {
        mutableStateOf(prefs.overdueGraceDays.toString())
    }
    var geminiApiKey by remember(prefs.geminiUserApiKey) {
        mutableStateOf(prefs.geminiUserApiKey)
    }
    var showGeminiKey by remember { mutableStateOf(false) }

    LaunchedEffect(store.updatedAt) {
        storeName = store.storeName
        phone = store.phone
        currency = store.currency
        crateWeight = store.defaultCrateWeightKg.toString()
    }

    var showBulkPriceSheet by remember { mutableStateOf(false) }
    var showCustomColorsSheet by remember { mutableStateOf(false) }
    var showResetPeriodDialog by remember { mutableStateOf(false) }
    var showClearInvoicesDialog by remember { mutableStateOf(false) }
    var showStarterProductsDialog by remember { mutableStateOf(false) }
    var expandedSections by remember { mutableStateOf(emptySet<SettingsSection>()) }
    val toggleSection: (SettingsSection) -> Unit = { section ->
        expandedSections = if (section in expandedSections) {
            expandedSections - section
        } else {
            expandedSections + section
        }
    }

    val systemDark = isSystemInDarkTheme()
    val isDarkPreview = when (prefs.themeModeEnum()) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let(onExportPdfToUri) }

    val exportExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri -> uri?.let(onExportExcelToUri) }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onRestoreFromUri) }

    val currencyPresets = remember { listOf("ج.م", "ر.س", "د.إ", "د.ك", "ر.ق", "د.أ") }
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Designer Credit Banner (Very top of Settings, matching requested style)
        item {
            Surface(
                onClick = {
                    runCatching {
                        uriHandler.openUri("https://www.facebook.com/abwtarq.alhndawy")
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("settings_designer_credit_card")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "تصميم ابو طارق الهنداوي",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "الإعدادات",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "الإعدادات والتخصيص الكامل",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "اضغط على أي قائمة لفتح خياراتها وتعديلها",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val allExpanded = expandedSections.size == SettingsSection.entries.size
                TextButton(
                    onClick = {
                        expandedSections = if (allExpanded) emptySet() else SettingsSection.entries.toSet()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_toggle_all_sections_button")
                ) {
                    Icon(
                        imageVector = if (allExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (allExpanded) "طي الكل" else "فتح الكل")
                }
                IconButton(
                    onClick = onOpenBackup,
                    modifier = Modifier.testTag("settings_shortcut_backup_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Backup,
                        contentDescription = "النسخ الاحتياطي",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Section 1: Store identity & invoice
        item {
            CollapsibleSettingsSection(
                title = "هوية المحل والفاتورة",
                subtitle = "${store.storeName} • العملة: ${store.currency}",
                icon = Icons.Rounded.Storefront,
                iconTint = MaterialTheme.colorScheme.primary,
                expanded = SettingsSection.IDENTITY in expandedSections,
                onToggle = { toggleSection(SettingsSection.IDENTITY) },
                testTag = "settings_section_identity"
            ) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("اسم المحل / المزرعة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_store_name_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الهاتف") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("settings_phone_input")
                    )
                    OutlinedTextField(
                        value = invoicePrefix,
                        onValueChange = { invoicePrefix = it.uppercase().take(8) },
                        label = { Text("بادئة الفاتورة") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("settings_invoice_prefix_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = storeAddress,
                    onValueChange = { storeAddress = it },
                    label = { Text("العنوان (يظهر في ترويسة الفواتير و PDF)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_address_input")
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "العملة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currencyPresets.forEach { preset ->
                        FilterChip(
                            selected = currency.trim() == preset,
                            onClick = { currency = preset },
                            label = { Text(preset, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("settings_currency_${preset}")
                        )
                    }
                }
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it.take(10) },
                    label = { Text("أو اكتب رمز عملة مخصص") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = invoiceFooter,
                    onValueChange = { invoiceFooter = it.take(160) },
                    label = { Text("تذييل الفاتورة") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_footer_input")
                )
                Spacer(Modifier.height(12.dp))
                if (isJoinedSeller) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TelegramBlue.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = TelegramBlue, modifier = Modifier.size(18.dp))
                            Text(
                                text = "أنت متصل كبائع في فريق عمل؛ تعديل بيانات المحل الأساسية يظهر من حساب مالك المحل.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TelegramBlue
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        onRequireManagerAuth(ProtectedScope.STORE_SETTINGS) {
                            val parsedCrate = parseNumberInput(crateWeight) ?: store.defaultCrateWeightKg
                            onSaveStoreSettings(
                                store.copy(
                                    storeName = storeName.trim().ifEmpty { store.storeName },
                                    phone = phone.trim(),
                                    currency = currency.trim().ifEmpty { "ج.م" },
                                    defaultCrateWeightKg = parsedCrate.coerceIn(0.0, 50.0)
                                )
                            )
                            onUpdatePrefs {
                                it.copy(
                                    storeAddress = storeAddress.trim(),
                                    invoicePrefix = invoicePrefix.trim().uppercase().ifEmpty { "INV" },
                                    invoiceFooter = invoiceFooter.trim()
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_save_identity_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("حفظ هوية المحل والفاتورة")
                }
            }
        }

        // Section 1.5: Manager Face Biometric Lock
        item {
            val ctx = LocalContext.current
            val availability = remember(ctx) { ManagerBiometricAuth.checkAvailability(ctx) }
            val bioReady = availability == BiometricAvailability.AVAILABLE_BIOMETRIC ||
                availability == BiometricAvailability.AVAILABLE_DEVICE_CREDENTIAL
            val isUnlockedNow = System.currentTimeMillis() < managerUnlockUntilMillis

            CollapsibleSettingsSection(
                title = "الأمان وبصمة وجه المدير",
                subtitle = if (prefs.managerBiometricEnabled) {
                    "مفعّلة • حماية التعديل والبرنامج والمحل"
                } else {
                    "غير مفعّلة • اضغط للتفعيل"
                },
                icon = Icons.Rounded.Face,
                iconTint = if (prefs.managerBiometricEnabled) WhatsAppGreen else AmberWholesale,
                expanded = SettingsSection.SECURITY in expandedSections,
                onToggle = { toggleSection(SettingsSection.SECURITY) },
                testTag = "settings_section_security"
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (bioReady) WhatsAppGreen.copy(alpha = 0.1f) else AmberWholesale.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (bioReady) WhatsAppGreen.copy(alpha = 0.35f) else AmberWholesale.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = if (bioReady) WhatsAppGreen else AmberWholesale,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = ManagerBiometricAuth.availabilityLabelAr(availability),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (bioReady) WhatsAppGreen else AmberWholesale,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                SettingsSwitchRow(
                    title = "قفل التعديل والبرنامج والمحل ببصمة وجه المدير",
                    subtitle = "يمنع البائعين من تعديل البيانات أو البرنامج أو المحل بدون بصمة وجه المدير",
                    checked = prefs.managerBiometricEnabled,
                    onCheckedChange = { enabled ->
                        onRequireManagerAuth(ProtectedScope.SECURITY_SETTINGS) {
                            onUpdatePrefs { it.copy(managerBiometricEnabled = enabled) }
                        }
                    },
                    testTag = "settings_manager_biometric_master_switch"
                )
                if (prefs.managerBiometricEnabled) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "حماية التعديل والحذف",
                        subtitle = "تعديل أو إلغاء الفواتير والأصناف والعملاء والمصروفات والسندات",
                        checked = prefs.lockEditingWithFace,
                        onCheckedChange = { checked ->
                            onRequireManagerAuth(ProtectedScope.SECURITY_SETTINGS) {
                                onUpdatePrefs { it.copy(lockEditingWithFace = checked) }
                            }
                        },
                        testTag = "settings_lock_editing_face_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "حماية إعدادات البرنامج والنسخ",
                        subtitle = "إعدادات المظهر والألوان والنسخ الاحتياطي والاستعادة والتصفير",
                        checked = prefs.lockAppWithFace,
                        onCheckedChange = { checked ->
                            onRequireManagerAuth(ProtectedScope.SECURITY_SETTINGS) {
                                onUpdatePrefs { it.copy(lockAppWithFace = checked) }
                            }
                        },
                        testTag = "settings_lock_app_face_switch"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "حماية إعدادات المحل الأساسية",
                        subtitle = "اسم المحل، رقم الهاتف، العملة، وزن القفص، وتذييل الفاتورة",
                        checked = prefs.lockStoreWithFace,
                        onCheckedChange = { checked ->
                            onRequireManagerAuth(ProtectedScope.SECURITY_SETTINGS) {
                                onUpdatePrefs { it.copy(lockStoreWithFace = checked) }
                            }
                        },
                        testTag = "settings_lock_store_face_switch"
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "مدة فتح وضع المدير بعد بصمة الوجه",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "لكل عملية", 5 to "٥ دقائق", 15 to "١٥ دقيقة").forEach { (mins, label) ->
                            FilterChip(
                                selected = prefs.managerUnlockMinutes == mins,
                                onClick = {
                                    onRequireManagerAuth(ProtectedScope.SECURITY_SETTINGS) {
                                        onUpdatePrefs { it.copy(managerUnlockMinutes = mins) }
                                    }
                                },
                                label = { Text(label, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_unlock_duration_$mins")
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isUnlockedNow) {
                        OutlinedButton(
                            onClick = onLockManagerNow,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_lock_manager_now_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("قفل وضع المدير الآن")
                        }
                    } else {
                        Button(
                            onClick = {
                                if (bioReady) {
                                    onRequireManagerAuth(ProtectedScope.SECURITY_SETTINGS) {}
                                } else {
                                    ManagerBiometricAuth.openSecuritySettings(ctx)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("settings_test_face_unlock_button")
                        ) {
                            Icon(Icons.Rounded.Face, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (bioReady) "التحقق ببصمة الوجه" else "إعداد بصمة الوجه")
                        }
                    }
                }
            }
        }

        // Section 2: Appearance & live theme
        item {
            CollapsibleSettingsSection(
                title = "المظهر والألوان",
                subtitle = "${prefs.themeModeEnum().labelAr} • ${prefs.accentPresetEnum().labelAr}",
                icon = Icons.Rounded.Palette,
                iconTint = Color(0xFF6D28D9),
                expanded = SettingsSection.APPEARANCE in expandedSections,
                onToggle = { toggleSection(SettingsSection.APPEARANCE) },
                testTag = "settings_section_appearance"
            ) {
                Text(
                    text = "وضع العرض",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                val activeMode = prefs.themeModeEnum()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(AppThemeMode.LIGHT, "نهاري", Icons.Rounded.LightMode),
                        Triple(AppThemeMode.DARK, "ليلي", Icons.Rounded.DarkMode),
                        Triple(AppThemeMode.SYSTEM, "تلقائي", Icons.Rounded.SettingsBrightness)
                    ).forEach { (mode, label, icon) ->
                        val selected = activeMode == mode
                        Surface(
                            onClick = { onUpdatePrefs { it.copy(themeMode = mode.name) } },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("settings_theme_${mode.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "اللون الرئيسي للتطبيق",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                val activeAccent = prefs.accentPresetEnum()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppAccentPreset.entries.forEach { preset ->
                        val selected = activeAccent == preset
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onUpdatePrefs { it.copy(accentColor = preset.name) } }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("settings_accent_${preset.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.hexColor))
                                    .then(
                                        if (selected) {
                                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier.border(1.dp, Color.Black.copy(alpha = 0.12f), CircleShape)
                                        }
                                    )
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = preset.labelAr,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = preset.labelAr.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                val hasCustomColors = prefs.customBackgroundColorHex != 0L ||
                    prefs.customSurfaceColorHex != 0L ||
                    prefs.customButtonColorHex != 0L
                val previewBgColor = if (prefs.customBackgroundColorHex != 0L) {
                    Color(prefs.customBackgroundColorHex)
                } else {
                    if (isDarkPreview) DarkCanvas else WarmCanvas
                }
                val previewSurfaceColor = if (prefs.customSurfaceColorHex != 0L) {
                    Color(prefs.customSurfaceColorHex)
                } else {
                    if (isDarkPreview) DarkSurface else CardWhite
                }
                val previewButtonColor = if (prefs.customButtonColorHex != 0L) {
                    Color(prefs.customButtonColorHex)
                } else {
                    Color(activeAccent.hexColor)
                }
                OutlinedButton(
                    onClick = { showCustomColorsSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (hasCustomColors) 1.5.dp else 1.dp,
                        color = if (hasCustomColors) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("settings_customize_theme_colors_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "تعديل الألوان",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تعديل ألوان الخلفية والقوائم والأزرار",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (hasCustomColors) "ألوان مخصصة مفعّلة • اضغط للتعديل أو الاستعادة" else "اختر لوناً مستقلاً لكل عنصر",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasCustomColors) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(previewBgColor, previewSurfaceColor, previewButtonColor).forEach { dotColor ->
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: POS & Inventory defaults
        item {
            CollapsibleSettingsSection(
                title = "البيع والميزان والمخزون",
                subtitle = "${prefs.defaultSaleTypeEnum().labelAr} • ${localizeNumber(products.size)} صنف • القفص ${store.defaultCrateWeightKg} كجم",
                icon = Icons.Rounded.PointOfSale,
                iconTint = AmberWholesale,
                expanded = SettingsSection.POS_INVENTORY in expandedSections,
                onToggle = { toggleSection(SettingsSection.POS_INVENTORY) },
                testTag = "settings_section_pos_inventory"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = crateWeight,
                        onValueChange = { crateWeight = it },
                        label = { Text("وزن القفص الافتراضي (كجم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_crate_weight_input")
                    )
                    OutlinedTextField(
                        value = defaultLowStock,
                        onValueChange = { defaultLowStock = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("حد تنبيه المخزون (طائر)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_low_stock_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "وضع البيع الافتراضي عند فتح الكاشير",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                val defaultSale = prefs.defaultSaleTypeEnum()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(SaleType.RETAIL to "قطاعي", SaleType.WHOLESALE to "جملة").forEach { (type, label) ->
                        FilterChip(
                            selected = defaultSale == type,
                            onClick = { onUpdatePrefs { it.copy(defaultSaleType = type.name) } },
                            label = { Text(label, fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_default_sale_${type.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                SettingsSwitchRow(
                    title = "إظهار سعر التكلفة في الكاشير",
                    subtitle = "يعرض تكلفة الكيلو لمعرفة هامش الربح أثناء البيع",
                    checked = prefs.showCostInPos,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(showCostInPos = checked) } },
                    testTag = "settings_show_cost_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "إظهار تنبيه المتأخرين عن السداد في الرئيسية",
                    subtitle = "يعرض شريط تذكير بالعملاء الذين مر عليهم موعد التحصيل",
                    checked = prefs.showOverdueBanner,
                    onCheckedChange = { checked -> onUpdatePrefs { it.copy(showOverdueBanner = checked) } },
                    testTag = "settings_show_overdue_switch"
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = overdueGraceDays,
                    onValueChange = { overdueGraceDays = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("مدة التذكير الافتراضية للمتأخرين (أيام)") },
                    supportingText = { Text("تُستخدم للفواتير الآجلة التي لم يُحدد لها موعد تحصيل يدوي") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_overdue_days_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onRequireManagerAuth(ProtectedScope.STORE_SETTINGS) {
                            val parsedCrate = parseNumberInput(crateWeight) ?: store.defaultCrateWeightKg
                            val parsedLow = parseIntInput(defaultLowStock) ?: prefs.defaultLowStockBirds
                            val parsedGrace = parseIntInput(overdueGraceDays) ?: prefs.overdueGraceDays
                            onSaveStoreSettings(
                                store.copy(defaultCrateWeightKg = parsedCrate.coerceIn(0.0, 50.0))
                            )
                            onUpdatePrefs {
                                it.copy(
                                    defaultLowStockBirds = parsedLow.coerceIn(0, 10000),
                                    overdueGraceDays = parsedGrace.coerceIn(1, 365)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_save_pos_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("حفظ إعدادات الميزان والمخزون")
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                SettingsActionRow(
                    title = "تعديل أسعار اليوم لجميع الأصناف",
                    subtitle = "${localizeNumber(products.size)} صنف مسجل حالياً",
                    icon = Icons.Rounded.PriceChange,
                    iconTint = AmberWholesale,
                    onClick = {
                        onRequireManagerAuth(ProtectedScope.EDITING) { showBulkPriceSheet = true }
                    },
                    testTag = "settings_bulk_prices_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "إدارة الأصناف والمخزون والوارد والنافق",
                    subtitle = "فتح صفحة المخزون الكاملة",
                    icon = Icons.Rounded.Inventory2,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenInventory,
                    testTag = "settings_open_inventory_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "إضافة الأصناف الأساسية للدواجن",
                    subtitle = "فراخ بيضاء، ساسو، بلدي، أمهات، بط، كتاكيت",
                    icon = Icons.Rounded.AddCircleOutline,
                    iconTint = WhatsAppGreen,
                    onClick = {
                        onRequireManagerAuth(ProtectedScope.EDITING) { showStarterProductsDialog = true }
                    },
                    testTag = "settings_add_starters_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "دمج الحسابات المكررة وتعديل وحذف العملاء",
                    subtitle = if (duplicateGroupsCount > 0) {
                        "تم اكتشاف ${localizeNumber(duplicateGroupsCount)} مجموعة مكررة • إجمالي العملاء: ${localizeNumber(customersCount)}"
                    } else {
                        "تعديل بيانات العملاء أو تحديد وحذف عدة حسابات (${localizeNumber(customersCount)})"
                    },
                    icon = Icons.Rounded.ManageAccounts,
                    iconTint = if (duplicateGroupsCount > 0) AmberWholesale else TelegramBlue,
                    onClick = {
                        onRequireManagerAuth(ProtectedScope.EDITING, onOpenCustomerMaintenance)
                    },
                    testTag = "settings_customer_maintenance_row"
                )
            }
        }

        // Section 4: PDF & Printing preferences
        item {
            CollapsibleSettingsSection(
                title = "إعدادات PDF والطباعة",
                subtitle = "بيانات التواصل، الأقفاص، التوقيع، والطباعة",
                icon = Icons.Rounded.PictureAsPdf,
                iconTint = Color(0xFFB91C1C),
                expanded = SettingsSection.PDF_PRINT in expandedSections,
                onToggle = { toggleSection(SettingsSection.PDF_PRINT) },
                testTag = "settings_section_pdf_print"
            ) {
                SettingsSwitchRow(
                    title = "إظهار الهاتف والعنوان في PDF",
                    subtitle = "طباعة بيانات التواصل في أعلى الفاتورة وكشوف الحساب",
                    checked = prefs.pdfShowPhoneAddress,
                    onCheckedChange = { c -> onUpdatePrefs { it.copy(pdfShowPhoneAddress = c) } },
                    testTag = "settings_pdf_contact_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "إظهار تفاصيل الأقفاص والصافي",
                    subtitle = "عرض القائم، الفارغ، عدد الأقفاص، والصافي في كل بند",
                    checked = prefs.pdfShowCrateDetails,
                    onCheckedChange = { c -> onUpdatePrefs { it.copy(pdfShowCrateDetails = c) } },
                    testTag = "settings_pdf_crates_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsSwitchRow(
                    title = "إظهار خانة التوقيع والاستلام",
                    subtitle = "إضافة توقيع البائع والمستلم أسفل الفاتورة وكشف الحساب",
                    checked = prefs.pdfShowSignature,
                    onCheckedChange = { c -> onUpdatePrefs { it.copy(pdfShowSignature = c) } },
                    testTag = "settings_pdf_signature_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "طباعة نسخة PDF شاملة الآن",
                    subtitle = "معاينة وطباعة جميع بيانات المحل والمخزون والعملاء",
                    icon = Icons.Rounded.Print,
                    iconTint = Color(0xFFB91C1C),
                    onClick = onPrintFullBackupPdf,
                    testTag = "settings_print_full_pdf_row"
                )
            }
        }

        // Section 4.5: Smart Assistant Voice & Gemini Settings
        item {
            val activeVoiceRegion = remember(prefs.assistantVoiceLocale) {
                findArabicRegionOption(prefs.assistantVoiceLocale).shortLabel
            }
            val aiSubtitle = buildString {
                if (prefs.assistantVoiceEnabled) append("الصوت: $activeVoiceRegion")
                else append("النطق الصوتي معطّل")
                append(" • ")
                append(if (prefs.geminiUserApiKey.isNotBlank()) "مفتاح خاص مفعّل" else "الوضع التلقائي")
            }
            CollapsibleSettingsSection(
                title = "المساعد الذكي والصوت واللغة",
                subtitle = aiSubtitle,
                icon = Icons.Rounded.AutoAwesome,
                iconTint = MaterialTheme.colorScheme.primary,
                expanded = SettingsSection.SMART_AI in expandedSections,
                onToggle = { toggleSection(SettingsSection.SMART_AI) },
                testTag = "settings_section_smart_ai"
            ) {
                AssistantVoiceSettingsPanel(
                    prefs = prefs,
                    onUpdatePrefs = onUpdatePrefs
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "مفتاح Gemini الخاص (اختياري)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "إذا كان حقل المفتاح فارغاً، يستخدم التطبيق التحقق التلقائي (يعمل داخل AI Studio أو عند النشر على متجر Play). لتشغيل المساعد الذكي مباشرة على أي نسخة APK مثبتة على الهاتف، أضف مفتاح Gemini المجاني الخاص بك هنا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = geminiApiKey,
                    onValueChange = { geminiApiKey = it },
                    label = { Text("مفتاح Gemini API (اختياري)") },
                    placeholder = { Text("AIza...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showGeminiKey) "إخفاء المفتاح" else "إظهار المفتاح"
                            )
                        }
                    },
                    visualTransformation = if (showGeminiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    supportingText = {
                        Text(
                            text = if (prefs.geminiUserApiKey.isNotBlank()) {
                                "المفتاح الخاص مفعّل حالياً على هذا الهاتف"
                            } else {
                                "الحالة: الوضع التلقائي الافتراضي"
                            },
                            color = if (prefs.geminiUserApiKey.isNotBlank()) {
                                WhatsAppGreen
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_gemini_api_key_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val trimmed = geminiApiKey.trim()
                            geminiApiKey = trimmed
                            onUpdatePrefs { it.copy(geminiUserApiKey = trimmed) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_save_gemini_key_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ المفتاح")
                    }
                    if (geminiApiKey.isNotBlank() || prefs.geminiUserApiKey.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                geminiApiKey = ""
                                onUpdatePrefs { it.copy(geminiUserApiKey = "") }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_clear_gemini_key_button")
                        ) {
                            Text("مسح")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            uriHandler.openUri("https://aistudio.google.com/apikey")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_get_gemini_key_link")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("إنشاء مفتاح مجاني من Google AI Studio")
                }
            }
        }

        // Section 5: Backup & Account
        item {
            CollapsibleSettingsSection(
                title = "النسخ الاحتياطي والفريق والحساب",
                subtitle = if (isLocalMode) {
                    "وضع محلي • ${localizeNumber(localBackupsCount)} نسخة"
                } else {
                    "متصل بحساب قوقل • ${localizeNumber(localBackupsCount)} نسخة محلية"
                },
                icon = Icons.Rounded.Backup,
                iconTint = TelegramBlue,
                expanded = SettingsSection.BACKUP_ACCOUNT in expandedSections,
                onToggle = { toggleSection(SettingsSection.BACKUP_ACCOUNT) },
                testTag = "settings_section_backup_account"
            ) {
                SettingsActionRow(
                    title = "المزامنة بين أكثر من هاتف وفريق العمل",
                    subtitle = when {
                        isLocalMode -> "ربط عدة هواتف للبيع والمزامنة التلقائية أوفلاين وأونلاين"
                        syncStatus.joinedAsSeller -> "مرتبط بمحل: ${syncStatus.workspaceStoreName.ifBlank { store.storeName }}"
                        else -> "أنشئ كود دعوة للبائعين وراقب المزامنة اللحظية"
                    },
                    icon = Icons.Rounded.Groups,
                    iconTint = TelegramBlue,
                    onClick = onOpenTeamSync,
                    testTag = "settings_open_team_sync_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "النسخ المحلي التلقائي على الهاتف (${localizeNumber(localBackupsCount)})",
                    subtitle = if (prefs.localAutoEnabled) "مفعّل • يحفظ تلقائياً بعد كل فاتورة وسند بدون إنترنت" else "معطّل — اضغط لإدارة النسخ والاستعادة",
                    icon = Icons.Rounded.PhoneAndroid,
                    iconTint = WhatsAppGreen,
                    onClick = onOpenLocalBackups,
                    testTag = "settings_open_local_backups_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "استعادة من قوقل درايف (آخر ٢٠ نسخة)",
                    subtitle = if (prefs.isDriveFolderConfigured) {
                        "يجلب آخر ٢٠ نسخة احتياطية من مجلد: ${prefs.driveFolderName}"
                    } else {
                        "اربط مجلد قوقل درايف لعرض آخر ٢٠ نسخة واستعادتها بضغطة واحدة"
                    },
                    icon = Icons.Rounded.Restore,
                    iconTint = DriveAmber,
                    onClick = { onRequireManagerAuth(ProtectedScope.APP_SETTINGS, onOpenDriveRestore) },
                    testTag = "settings_open_drive_restore_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "استرجاع من تيليجرام",
                    subtitle = if (prefs.isTelegramConfigured) {
                        "اختر ملف النسخة من تيليجرام أو اجلبه مباشرة من البوت"
                    } else {
                        "اختر ملف النسخة المحفوظ من تيليجرام (PDF • Excel • JSON)"
                    },
                    icon = Icons.Rounded.Send,
                    iconTint = TelegramBlue,
                    onClick = { onRequireManagerAuth(ProtectedScope.APP_SETTINGS, onOpenTelegramRestore) },
                    testTag = "settings_open_telegram_restore_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "استرجاع من واتساب",
                    subtitle = "اختر ملف النسخة المحفوظ من محادثة واتساب (PDF • Excel • JSON)",
                    icon = Icons.Rounded.Share,
                    iconTint = WhatsAppGreen,
                    onClick = { onRequireManagerAuth(ProtectedScope.APP_SETTINGS, onOpenWhatsappRestore) },
                    testTag = "settings_open_whatsapp_restore_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "إعدادات النسخ التلقائي (درايف • تيليجرام • واتساب)",
                    subtitle = if (prefs.isDriveFolderConfigured || prefs.isTelegramConfigured) {
                        "مُهيأ للنسخ التلقائي بصيغة PDF و Excel"
                    } else {
                        "اضغط لربط قوقل درايف وتيليجرام وواتساب"
                    },
                    icon = Icons.Rounded.Backup,
                    iconTint = DriveAmber,
                    onClick = { onRequireManagerAuth(ProtectedScope.APP_SETTINGS, onOpenBackup) },
                    testTag = "settings_open_backup_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isLocalMode) AmberWholesale.copy(alpha = 0.14f) else WhatsAppGreen.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isLocalMode) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                                    contentDescription = null,
                                    tint = if (isLocalMode) AmberWholesale else WhatsAppGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isLocalMode) "وضع العمل المحلي" else "متصل بحساب قوقل",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isLocalMode) "البيانات محفوظة على هذا الجهاز فقط" else userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (isLocalMode) {
                        Button(
                            onClick = onRequestSignIn,
                            modifier = Modifier.testTag("settings_sign_in_button")
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تسجيل")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("settings_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("خروج")
                        }
                    }
                }
            }
        }

        // Section 6: Data tools
        item {
            CollapsibleSettingsSection(
                title = "أدوات البيانات والتصدير",
                subtitle = "تصدير Excel و PDF والاستعادة وتصفير الفترات",
                icon = Icons.Rounded.TableChart,
                iconTint = WhatsAppGreen,
                expanded = SettingsSection.DATA_TOOLS in expandedSections,
                onToggle = { toggleSection(SettingsSection.DATA_TOOLS) },
                testTag = "settings_section_data_tools"
            ) {
                SettingsActionRow(
                    title = "تصدير ملف Excel (.xlsx) شامل",
                    subtitle = "7 أوراق عمل عربية منظمة للفواتير والعملاء والمخزون",
                    icon = Icons.Rounded.TableChart,
                    iconTint = WhatsAppGreen,
                    onClick = { exportExcelLauncher.launch("cashier_backup_${formatFileStamp()}.xlsx") },
                    testTag = "settings_export_excel_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "تصدير نسخة PDF شاملة إلى الجهاز أو درايف",
                    subtitle = "تقرير PDF عربي كامل قابل للطباعة والحفظ",
                    icon = Icons.Rounded.PictureAsPdf,
                    iconTint = Color(0xFFB91C1C),
                    onClick = { exportPdfLauncher.launch("cashier_backup_${formatFileStamp()}.pdf") },
                    testTag = "settings_export_pdf_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "استعادة بيانات من أي صيغة",
                    subtitle = "يدعم: Excel (.xlsx) • PDF • JSON • CSV • XML • ZIP",
                    icon = Icons.Rounded.FileUpload,
                    iconTint = TelegramBlue,
                    onClick = {
                        onRequireManagerAuth(ProtectedScope.APP_SETTINGS) {
                            restoreJsonLauncher.launch(arrayOf("*/*"))
                        }
                    },
                    testTag = "settings_restore_json_row"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    title = "بدء فترة تقارير جديدة",
                    subtitle = if (prefs.reportResetEpochMs > 0L) {
                        "تبدأ الفترة الحالية من: ${formatDateTime(com.google.firebase.Timestamp(java.util.Date(prefs.reportResetEpochMs)))}"
                    } else {
                        "إعادة ضبط عرض الإحصائيات من الآن مع الاحتفاظ بسجل الفواتير"
                    },
                    icon = Icons.Rounded.RestartAlt,
                    iconTint = AmberWholesale,
                    onClick = {
                        onRequireManagerAuth(ProtectedScope.APP_SETTINGS) {
                            showResetPeriodDialog = true
                        }
                    },
                    testTag = "settings_reset_period_row"
                )
                if (isLocalMode) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        title = "تصفير الفواتير المحلية",
                        subtitle = "يمسح الفواتير من هذا الجهاز فقط دون التأثير على أرصدة العملاء",
                        icon = Icons.Rounded.DeleteSweep,
                        iconTint = MaterialTheme.colorScheme.error,
                        onClick = {
                            onRequireManagerAuth(ProtectedScope.APP_SETTINGS) {
                                showClearInvoicesDialog = true
                            }
                        },
                        testTag = "settings_clear_local_invoices_row"
                    )
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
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

    if (showCustomColorsSheet) {
        val defaultBg = if (isDarkPreview) DarkCanvas else WarmCanvas
        val defaultSurface = if (isDarkPreview) DarkSurface else CardWhite
        val defaultButton = Color(prefs.accentPresetEnum().hexColor)
        CustomThemeColorsSheet(
            currentBackgroundHex = prefs.customBackgroundColorHex,
            currentSurfaceHex = prefs.customSurfaceColorHex,
            currentButtonHex = prefs.customButtonColorHex,
            defaultBackgroundColor = defaultBg,
            defaultSurfaceColor = defaultSurface,
            defaultButtonColor = defaultButton,
            onApply = { bgHex, surfHex, btnHex ->
                onUpdatePrefs {
                    it.copy(
                        customBackgroundColorHex = bgHex,
                        customSurfaceColorHex = surfHex,
                        customButtonColorHex = btnHex
                    )
                }
            },
            onDismiss = { showCustomColorsSheet = false }
        )
    }

    if (showStarterProductsDialog) {
        AlertDialog(
            onDismissRequest = { showStarterProductsDialog = false },
            title = { Text("إضافة الأصناف الأساسية") },
            text = { Text("سيتم إضافة أصناف الفراخ والطيور الجاهزة (بيضاء، ساسو، بلدي، أمهات، بط، كتاكيت) بأسعار افتراضية قابلة للتعديل فوراً.") },
            confirmButton = {
                Button(onClick = {
                    showStarterProductsDialog = false
                    onAddStarterProducts()
                }) { Text("إضافة الآن") }
            },
            dismissButton = {
                TextButton(onClick = { showStarterProductsDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showResetPeriodDialog) {
        AlertDialog(
            onDismissRequest = { showResetPeriodDialog = false },
            title = { Text("بدء فترة تقارير جديدة") },
            text = {
                Text("ستبدأ الرئيسية والتقارير بحساب الأرقام من هذه اللحظة فصاعداً، مع بقاء جميع الفواتير السابقة محفوظة في الأرشيف وكشوف الحساب.")
            },
            confirmButton = {
                Button(onClick = {
                    showResetPeriodDialog = false
                    onResetReportPeriod()
                }) { Text("تأكيد البدء من الآن") }
            },
            dismissButton = {
                TextButton(onClick = { showResetPeriodDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showClearInvoicesDialog) {
        AlertDialog(
            onDismissRequest = { showClearInvoicesDialog = false },
            title = { Text("تصفير الفواتير المحلية") },
            text = {
                Text("سيتم مسح جميع الفواتير المحفوظة محلياً على هذا الجهاز فقط دون التأثير على الأصناف أو أرصدة العملاء. هل تريد المتابعة؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearInvoicesDialog = false
                        onClearLocalInvoices()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("تصفير الآن") }
            },
            dismissButton = {
                TextButton(onClick = { showClearInvoicesDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun CollapsibleSettingsSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "settings_section_chevron"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (expanded) 2.dp else 0.dp,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) iconTint.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 66.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag(testTag)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = iconTint.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "طي القائمة" else "فتح القائمة",
                    tint = if (expanded) iconTint else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(chevronRotation)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconTint.copy(alpha = 0.13f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}
