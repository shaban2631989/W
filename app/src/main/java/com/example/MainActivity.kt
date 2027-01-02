package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.SmartAssistantViewModel
import com.example.ai.configureAppCheck
import com.example.auth.ManagerBiometricAuth
import com.example.auth.ProtectedScope
import com.example.auth.safeFirebaseAuth
import com.example.auth.signOut
import com.example.data.BackupManager
import com.example.data.BackupPreferences
import com.example.data.BackupSettingsStore
import com.example.data.CashierRepository
import com.example.data.Customer
import com.example.data.CustomerPayment
import com.example.data.ExcelExportManager
import com.example.data.Expense
import com.example.data.Invoice
import com.example.data.LocalCashierStore
import com.example.data.NetworkSyncMonitor
import com.example.data.PdfExportManager
import com.example.data.StoreSettings
import com.example.data.UiState
import com.example.data.formatMoney
import com.example.ui.AppBannerEvent
import com.example.ui.BackupFileFormat
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.data.AppThemeMode
import com.example.ui.CashierViewModel
import com.example.ui.LocalIsTvDevice
import com.example.ui.LocalIsWideScreen
import com.example.ui.isTelevisionDevice
import com.example.ui.tvFocusRing
import com.example.ui.components.BackgroundVoiceState
import com.example.ui.components.BulkPriceEditorSheet
import com.example.ui.components.FloatingQuickToolsOverlay
import com.example.ui.components.HomeDockedMicOverlay
import com.example.ui.components.InvoiceReceiptSheet
import com.example.ui.components.ManagerFaceEnrollDialog
import com.example.ui.components.ManagerUnlockedBanner
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.CustomerAccountDetailSheet
import com.example.ui.screens.CustomerMaintenanceSheet
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DriveBackupsRestoreSheet
import com.example.ui.screens.EditInvoiceSheet
import com.example.ui.screens.EditReceiptVoucherSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HomeVoucherSheet
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LocalBackupsManagerSheet
import com.example.ui.screens.MessagingRestoreChannel
import com.example.ui.screens.MessagingRestoreSheet
import com.example.ui.screens.PaymentVoucherDetailSheet
import com.example.ui.screens.PosScreen
import com.example.ui.screens.ReceiptVoucherDetailSheet
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartAssistantSheet
import com.example.ui.screens.TeamSyncSheet
import com.example.ui.screens.VoucherKind
import com.example.ui.theme.CashierTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class CashierTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
    POS(R.string.nav_pos, Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale, "tab_pos"),
    CUSTOMERS(R.string.nav_customers, Icons.Rounded.Groups, Icons.Outlined.Groups, "tab_customers"),
    REPORTS(R.string.nav_reports, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "tab_reports"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings")
}

private enum class SecondaryScreen(val title: String) {
    NONE(""),
    INVENTORY("إدارة المخزون والأصناف"),
    BACKUP("النسخ الاحتياطي التلقائي")
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any Compose UI or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsStore = remember(context) { BackupSettingsStore(context.applicationContext) }
            val prefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = BackupPreferences())
            CashierTheme(
                themeMode = prefs.themeModeEnum(),
                accentPreset = prefs.accentPresetEnum(),
                customBackgroundHex = prefs.customBackgroundColorHex,
                customSurfaceHex = prefs.customSurfaceColorHex,
                customButtonHex = prefs.customButtonColorHex
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(prefs = prefs)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
private fun AppNavigation(prefs: BackupPreferences) {
    val context = LocalContext.current
    val firebaseAuth = remember(context) { safeFirebaseAuth(context) }
    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth?.currentUser) }
    var skippedAuth by remember { mutableStateOf(true) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null) {
                    skippedAuth = false
                }
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    if (user == null && !skippedAuth) {
        BackHandler { skippedAuth = true }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            AuthScreen(
                onAuthSuccess = {
                    skippedAuth = false
                    currentUser = firebaseAuth?.currentUser
                },
                onSkip = { skippedAuth = true }
            )
        }
    } else {
        val isLocalMode = user == null
        val sessionKey = user?.uid ?: "local_guest"
        val workspaceOwnerUid = if (!isLocalMode && prefs.linkedAccountUid == user?.uid) {
            prefs.linkedWorkspaceOwnerUid
        } else ""
        key("$sessionKey:$workspaceOwnerUid") {
            AuthenticatedCashierApp(
                currentUserId = sessionKey,
                workspaceOwnerUid = workspaceOwnerUid,
                authDisplayName = user?.displayName.orEmpty(),
                userEmail = user?.email.orEmpty(),
                isLocalMode = isLocalMode,
                onRequestSignIn = { skippedAuth = false }
            )
        }
    }
}

@Composable
private fun AuthenticatedCashierApp(
    currentUserId: String,
    workspaceOwnerUid: String,
    authDisplayName: String,
    userEmail: String,
    isLocalMode: Boolean,
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: CashierViewModel = viewModel(
        key = "$currentUserId:$workspaceOwnerUid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = if (!isLocalMode) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    CashierRepository(FirebaseFirestore.getInstance(databaseId))
                } else null
                val localStore = if (isLocalMode) {
                    LocalCashierStore(app.applicationContext)
                } else null
                CashierViewModel(
                    repository = repo,
                    localStore = localStore,
                    backupSettingsStore = BackupSettingsStore(app.applicationContext),
                    backupManager = BackupManager(app.applicationContext),
                    pdfExportManager = PdfExportManager(app.applicationContext),
                    excelExportManager = ExcelExportManager(app.applicationContext),
                    networkSyncMonitor = NetworkSyncMonitor(app.applicationContext),
                    authUserId = currentUserId,
                    workspaceOwnerUid = workspaceOwnerUid,
                    authDisplayName = authDisplayName,
                    authUserEmail = userEmail,
                    isLocalMode = isLocalMode
                )
            }
        }
    )

    val storeState by viewModel.storeSettingsState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoicesState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val backupPrefs by viewModel.backupPrefs.collectAsStateWithLifecycle()
    val windows by viewModel.windows.collectAsStateWithLifecycle()
    val activeWindowIndex by viewModel.activeWindowIndex.collectAsStateWithLifecycle()
    val activeWindow by viewModel.activeWindow.collectAsStateWithLifecycle()
    val saleType by viewModel.saleType.collectAsStateWithLifecycle()
    val invoiceKind by viewModel.invoiceKind.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val selectedCustomerId by viewModel.selectedCustomerId.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val managerUnlockUntilMillis by viewModel.managerUnlockUntilMillis.collectAsStateWithLifecycle()
    val hostActivity = context as? FragmentActivity
    var enrollPromptState by remember { mutableStateOf<Pair<ProtectedScope, () -> Unit>?>(null) }

    val requireManagerFace: (ProtectedScope, () -> Unit) -> Unit = remember(
        hostActivity,
        backupPrefs.managerBiometricEnabled,
        backupPrefs.lockEditingWithFace,
        backupPrefs.lockAppWithFace,
        backupPrefs.lockStoreWithFace,
        backupPrefs.managerUnlockMinutes,
        viewModel
    ) {
        { protectedScope, action ->
            val enforcedByTeamPolicy = viewModel.isJoinedSeller && viewModel.currentMemberRequiresFace()
            val scopeLocked = when (protectedScope) {
                ProtectedScope.EDITING -> backupPrefs.lockEditingWithFace
                ProtectedScope.APP_SETTINGS -> backupPrefs.lockAppWithFace
                ProtectedScope.STORE_SETTINGS -> backupPrefs.lockStoreWithFace
                ProtectedScope.TEAM_PERMISSIONS,
                ProtectedScope.SECURITY_SETTINGS -> true
            }
            val mustAuth = enforcedByTeamPolicy || (backupPrefs.managerBiometricEnabled && scopeLocked)
            if (!mustAuth || viewModel.isManagerUnlocked()) {
                action()
            } else if (hostActivity == null) {
                action()
            } else {
                ManagerBiometricAuth.authenticate(
                    activity = hostActivity,
                    scope = protectedScope,
                    onSuccess = {
                        if (backupPrefs.managerUnlockMinutes > 0) {
                            viewModel.grantManagerUnlock(backupPrefs.managerUnlockMinutes)
                        }
                        action()
                    },
                    onError = { errText ->
                        scope.launch { snackbarHostState.showSnackbar(errText) }
                    },
                    onNotConfigured = {
                        enrollPromptState = protectedScope to action
                    }
                )
            }
        }
    }

    val store = (storeState as? UiState.Success)?.data ?: StoreSettings()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()
    val invoices = (invoicesState as? UiState.Success)?.data ?: emptyList()
    val expenses = (expensesState as? UiState.Success)?.data ?: emptyList()
    val payments = (paymentsState as? UiState.Success)?.data ?: emptyList()

    var currentTab by remember { mutableStateOf(CashierTab.HOME) }
    var secondaryScreen by remember { mutableStateOf(SecondaryScreen.NONE) }
    val setCurrentTab: (CashierTab) -> Unit = { currentTab = it }
    val setSecondaryScreen: (SecondaryScreen) -> Unit = { secondaryScreen = it }
    var activeReceiptInvoice by remember { mutableStateOf<Invoice?>(null) }
    var editingInvoice by remember { mutableStateOf<Invoice?>(null) }
    var activeReceiptPayment by remember { mutableStateOf<CustomerPayment?>(null) }
    var editingReceiptPayment by remember { mutableStateOf<CustomerPayment?>(null) }
    var deletingReceiptPayment by remember { mutableStateOf<CustomerPayment?>(null) }
    var activeExpenseVoucher by remember { mutableStateOf<Expense?>(null) }
    var editingExpenseVoucher by remember { mutableStateOf<Expense?>(null) }
    var deletingExpenseVoucher by remember { mutableStateOf<Expense?>(null) }
    var inspectingGlobalCustomer by remember { mutableStateOf<Customer?>(null) }
    var showTeamSyncSheet by remember { mutableStateOf(false) }
    var showLocalBackupsSheet by remember { mutableStateOf(false) }
    var showDriveBackupsSheet by remember { mutableStateOf(false) }
    var showTelegramRestoreSheet by remember { mutableStateOf(false) }
    var showWhatsappRestoreSheet by remember { mutableStateOf(false) }
    var showSmartAssistantSheet by remember { mutableStateOf(false) }
    var autoStartSmartAssistantVoice by remember { mutableStateOf(false) }
    val smartAssistantViewModel: SmartAssistantViewModel = viewModel()
    var backgroundVoiceState by remember { mutableStateOf<BackgroundVoiceState>(BackgroundVoiceState.Idle) }
    var showCustomerMaintenanceSheet by remember { mutableStateOf(false) }
    var showQuickBulkPricesSheet by remember { mutableStateOf(false) }

    val executeAssistantActions: suspend (
        messageId: String,
        actions: List<com.example.ai.AssistantActionProposal>,
        onProgress: ((String) -> Unit)?
    ) -> Unit = { messageId, actions, onProgress ->
        val enforcedByTeamPolicy = viewModel.isJoinedSeller && viewModel.currentMemberRequiresFace()
        val editingFaceLocked = enforcedByTeamPolicy ||
            (backupPrefs.managerBiometricEnabled && backupPrefs.lockEditingWithFace && !viewModel.isManagerUnlocked())

        val workingProducts = products.toMutableList()
        val workingCustomers = customers.toMutableList()

        for (action in actions) {
            when (action.type) {
                com.example.ai.AssistantActionType.ADD_PRODUCT,
                com.example.ai.AssistantActionType.UPDATE_PRODUCT -> {
                    if (editingFaceLocked) {
                        smartAssistantViewModel.updateActionStatus(
                            messageId = messageId,
                            actionId = action.id,
                            status = com.example.ai.AssistantActionStatus.PENDING,
                            statusMessage = "اضغط «تأكيد وتنفيذ» للتحقق ببصمة المدير."
                        )
                        continue
                    }
                    onProgress?.invoke(
                        if (action.type == com.example.ai.AssistantActionType.ADD_PRODUCT) "جاري إضافة الصنف..."
                        else "جاري تعديل الصنف..."
                    )
                    smartAssistantViewModel.updateActionStatus(
                        messageId = messageId,
                        actionId = action.id,
                        status = com.example.ai.AssistantActionStatus.EXECUTING
                    )
                    val built = smartAssistantViewModel.buildProductFromAction(action, workingProducts)
                    built.onSuccess { product ->
                        viewModel.saveProductImmediate(product)
                            .onSuccess { saved ->
                                val idx = workingProducts.indexOfFirst { it.id == saved.id }
                                if (idx >= 0) workingProducts[idx] = saved else workingProducts.add(saved)
                                smartAssistantViewModel.updateActionStatus(
                                    messageId = messageId,
                                    actionId = action.id,
                                    status = com.example.ai.AssistantActionStatus.EXECUTED,
                                    statusMessage = if (action.type == com.example.ai.AssistantActionType.ADD_PRODUCT) {
                                        "تمت إضافة الصنف «${saved.name}» تلقائياً ✓"
                                    } else {
                                        "تم تعديل الصنف «${saved.name}» تلقائياً ✓"
                                    }
                                )
                            }
                            .onFailure { err ->
                                smartAssistantViewModel.updateActionStatus(
                                    messageId = messageId,
                                    actionId = action.id,
                                    status = com.example.ai.AssistantActionStatus.FAILED,
                                    statusMessage = err.message ?: "تعذر حفظ الصنف."
                                )
                            }
                    }.onFailure { err ->
                        smartAssistantViewModel.updateActionStatus(
                            messageId = messageId,
                            actionId = action.id,
                            status = com.example.ai.AssistantActionStatus.FAILED,
                            statusMessage = err.message ?: "تعذر تجهيز بيانات الصنف."
                        )
                    }
                }

                com.example.ai.AssistantActionType.ADD_CUSTOMER,
                com.example.ai.AssistantActionType.UPDATE_CUSTOMER -> {
                    if (editingFaceLocked) {
                        smartAssistantViewModel.updateActionStatus(
                            messageId = messageId,
                            actionId = action.id,
                            status = com.example.ai.AssistantActionStatus.PENDING,
                            statusMessage = "اضغط «تأكيد وتنفيذ» للتحقق ببصمة المدير."
                        )
                        continue
                    }
                    onProgress?.invoke(
                        if (action.type == com.example.ai.AssistantActionType.ADD_CUSTOMER) "جاري إضافة العميل..."
                        else "جاري تعديل بيانات العميل..."
                    )
                    smartAssistantViewModel.updateActionStatus(
                        messageId = messageId,
                        actionId = action.id,
                        status = com.example.ai.AssistantActionStatus.EXECUTING
                    )
                    val built = smartAssistantViewModel.buildCustomerFromAction(action, workingCustomers)
                    built.onSuccess { customer ->
                        viewModel.saveCustomerImmediate(customer)
                            .onSuccess { saved ->
                                val idx = workingCustomers.indexOfFirst { it.id == saved.id }
                                if (idx >= 0) workingCustomers[idx] = saved else workingCustomers.add(saved)
                                smartAssistantViewModel.updateActionStatus(
                                    messageId = messageId,
                                    actionId = action.id,
                                    status = com.example.ai.AssistantActionStatus.EXECUTED,
                                    statusMessage = if (action.type == com.example.ai.AssistantActionType.ADD_CUSTOMER) {
                                        "تمت إضافة حساب «${saved.name}» تلقائياً ✓"
                                    } else {
                                        "تم تعديل حساب «${saved.name}» تلقائياً ✓"
                                    }
                                )
                            }
                            .onFailure { err ->
                                smartAssistantViewModel.updateActionStatus(
                                    messageId = messageId,
                                    actionId = action.id,
                                    status = com.example.ai.AssistantActionStatus.FAILED,
                                    statusMessage = err.message ?: "تعذر حفظ بيانات العميل."
                                )
                            }
                    }.onFailure { err ->
                        smartAssistantViewModel.updateActionStatus(
                            messageId = messageId,
                            actionId = action.id,
                            status = com.example.ai.AssistantActionStatus.FAILED,
                            statusMessage = err.message ?: "تعذر تجهيز بيانات العميل."
                        )
                    }
                }

                com.example.ai.AssistantActionType.CREATE_INVOICE -> {
                    onProgress?.invoke("جاري تجهيز الفاتورة في الكاشير...")
                    smartAssistantViewModel.updateActionStatus(
                        messageId = messageId,
                        actionId = action.id,
                        status = com.example.ai.AssistantActionStatus.EXECUTING
                    )
                    val itemsRes = smartAssistantViewModel.buildInvoiceCartItems(
                        action = action,
                        products = workingProducts,
                        defaultCrateWeightKg = store.defaultCrateWeightKg
                    )
                    itemsRes.onSuccess { cart ->
                        val matchedCustomer = if (!action.targetId.isBlank() || !action.name.isNullOrBlank()) {
                            smartAssistantViewModel.findMatchingCustomer(
                                targetId = action.targetId,
                                name = action.name,
                                customers = workingCustomers
                            )
                        } else null
                        val kind = com.example.data.InvoiceKind.fromRaw(action.invoiceKind)
                        val sType = com.example.data.SaleType.fromRaw(action.saleType)
                        val payMethod = com.example.data.PaymentMethod.fromRaw(action.paymentMethod)
                        val paidText = action.paidAmount?.takeIf { it >= 0.0 }?.let {
                            com.example.data.formatInputNumber(it)
                        }.orEmpty()
                        val winIdx = viewModel.openPreparedInvoiceInPos(
                            invoiceKind = kind,
                            saleType = sType,
                            cartItems = cart,
                            selectedCustomerId = matchedCustomer?.id,
                            paymentMethod = payMethod,
                            paidStr = paidText,
                            notes = action.notes.orEmpty()
                        )
                        smartAssistantViewModel.updateActionStatus(
                            messageId = messageId,
                            actionId = action.id,
                            status = com.example.ai.AssistantActionStatus.EXECUTED,
                            statusMessage = "تم تجهيز الفاتورة في نافذة ${com.example.data.localizeNumber(winIdx + 1)} — راجعها واضغط حفظ."
                        )
                    }.onFailure { err ->
                        smartAssistantViewModel.updateActionStatus(
                            messageId = messageId,
                            actionId = action.id,
                            status = com.example.ai.AssistantActionStatus.FAILED,
                            statusMessage = err.message ?: "تعذر تجهيز أصناف الفاتورة."
                        )
                    }
                }
            }
        }
    }

    val dispatchBackgroundVoiceQuery: (String) -> Unit = { spokenCommand ->
        val clean = spokenCommand.trim()
        if (clean.isEmpty()) {
            backgroundVoiceState = BackgroundVoiceState.Idle
        } else {
            backgroundVoiceState = BackgroundVoiceState.Processing("جاري تحليل الأمر وتنفيذه...")
            smartAssistantViewModel.askQuestion(
                question = clean,
                store = store,
                products = products,
                customers = customers,
                invoices = invoices,
                expenses = expenses,
                payments = payments,
                context = context.applicationContext,
                customApiKey = backupPrefs.geminiUserApiKey,
                onAutoExecuteActions = { messageId, actions ->
                    executeAssistantActions(messageId, actions) { progress ->
                        backgroundVoiceState = BackgroundVoiceState.Processing(progress)
                    }
                },
                onCompleted = { _ ->
                    backgroundVoiceState = BackgroundVoiceState.Idle
                    autoStartSmartAssistantVoice = false
                    showSmartAssistantSheet = true
                }
            )
        }
    }

    val bgSpeechIntent = remember(backupPrefs.assistantVoiceLocale) {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, backupPrefs.assistantVoiceLocale.ifBlank { "ar-EG" })
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, backupPrefs.assistantVoiceLocale.ifBlank { "ar-EG" })
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث بأمرك الآن...")
        }
    }

    val bgActivitySpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                dispatchBackgroundVoiceQuery(spoken)
            } else {
                backgroundVoiceState = BackgroundVoiceState.Idle
                scope.launch { snackbarHostState.showSnackbar("لم يتم التقاط صوت واضح. حاول مرة أخرى.") }
            }
        } else {
            backgroundVoiceState = BackgroundVoiceState.Idle
        }
    }

    val bgSpeechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    DisposableEffect(bgSpeechRecognizer) {
        bgSpeechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                backgroundVoiceState = BackgroundVoiceState.Listening("")
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (backgroundVoiceState is BackgroundVoiceState.Listening) {
                    backgroundVoiceState = BackgroundVoiceState.Processing("جاري تحويل الصوت إلى أمر...")
                }
            }
            override fun onError(error: Int) {
                backgroundVoiceState = BackgroundVoiceState.Idle
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم أسمع أمراً واضحاً. اضغط الميكروفون وتحدث مجدداً."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى السماح بصلاحية الميكروفون."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "تحقق من اتصال الإنترنت للتعرف على الصوت."
                    SpeechRecognizer.ERROR_CLIENT -> null
                    else -> "تعذر تشغيل التعرف الصوتي الآن."
                }
                if (msg != null) {
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            }
            override fun onResults(results: Bundle?) {
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotEmpty()) {
                    dispatchBackgroundVoiceQuery(spoken)
                } else {
                    backgroundVoiceState = BackgroundVoiceState.Idle
                    scope.launch { snackbarHostState.showSnackbar("لم يتم التقاط كلام واضح.") }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty() && backgroundVoiceState is BackgroundVoiceState.Listening) {
                    backgroundVoiceState = BackgroundVoiceState.Listening(partial)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            runCatching {
                bgSpeechRecognizer?.stopListening()
                bgSpeechRecognizer?.cancel()
                bgSpeechRecognizer?.destroy()
            }
        }
    }

    val startBgSpeechCapture: () -> Unit = {
        if (bgSpeechRecognizer != null) {
            runCatching {
                backgroundVoiceState = BackgroundVoiceState.Listening("")
                bgSpeechRecognizer.startListening(bgSpeechIntent)
            }.onFailure {
                backgroundVoiceState = BackgroundVoiceState.Idle
                runCatching { bgActivitySpeechLauncher.launch(bgSpeechIntent) }
                    .onFailure {
                        scope.launch { snackbarHostState.showSnackbar("التعرف الصوتي غير مدعوم على هذا الجهاز.") }
                    }
            }
        } else {
            runCatching { bgActivitySpeechLauncher.launch(bgSpeechIntent) }
                .onFailure {
                    scope.launch { snackbarHostState.showSnackbar("التعرف الصوتي غير مدعوم على هذا الجهاز.") }
                }
        }
    }

    val bgMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startBgSpeechCapture()
        } else {
            scope.launch { snackbarHostState.showSnackbar("تم رفض صلاحية الميكروفون.") }
        }
    }

    val triggerBackgroundVoice: () -> Unit = {
        when (backgroundVoiceState) {
            is BackgroundVoiceState.Listening -> {
                runCatching { bgSpeechRecognizer?.stopListening() }
            }
            is BackgroundVoiceState.Processing -> Unit
            BackgroundVoiceState.Idle -> {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    startBgSpeechCapture()
                } else {
                    bgMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    val cancelBackgroundVoice: () -> Unit = {
        runCatching {
            bgSpeechRecognizer?.stopListening()
            bgSpeechRecognizer?.cancel()
        }
        backgroundVoiceState = BackgroundVoiceState.Idle
    }
    val isDarkTheme = when (backupPrefs.themeModeEnum()) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AppBannerEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text)
                }
                is AppBannerEvent.OpenInvoiceReceipt -> {
                    activeReceiptInvoice = event.invoice
                    if (event.autoPromptWhatsapp) {
                        viewModel.shareInvoiceOnWhatsapp(event.invoice)
                    }
                }
            }
        }
    }

    // Back returns from secondary screen first, otherwise back to Home dashboard
    BackHandler(enabled = secondaryScreen != SecondaryScreen.NONE || currentTab != CashierTab.HOME) {
        if (secondaryScreen != SecondaryScreen.NONE) {
            secondaryScreen = SecondaryScreen.NONE
        } else {
            currentTab = CashierTab.HOME
        }
    }

    val isTv = remember(context) { isTelevisionDevice(context) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = isTv || maxWidth >= 600.dp
        val isLargeScreen = isTv || maxWidth >= 960.dp
        val useRail = isWideScreen
        val contentMaxWidth = when {
            secondaryScreen == SecondaryScreen.NONE && (currentTab == CashierTab.POS || currentTab == CashierTab.HOME) -> 1480.dp
            else -> 1120.dp
        }
        val tvOuterPaddingH = if (isTv) 28.dp else 0.dp
        val tvOuterPaddingV = if (isTv) 16.dp else 0.dp

        CompositionLocalProvider(
            LocalIsTvDevice provides isTv,
            LocalIsWideScreen provides isWideScreen
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface
                    )
                }
            },
            bottomBar = {
                if (!useRail && secondaryScreen == SecondaryScreen.NONE) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp
                    ) {
                        CashierTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    setSecondaryScreen(SecondaryScreen.NONE)
                                    setCurrentTab(tab)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = tvOuterPaddingH, vertical = tvOuterPaddingV)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        header = if (isLargeScreen) {
                            {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PointOfSale,
                                            contentDescription = stringResource(R.string.app_name),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        CashierTab.entries.forEach { tab ->
                            val selected = secondaryScreen == SecondaryScreen.NONE && currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    setSecondaryScreen(SecondaryScreen.NONE)
                                    setCurrentTab(tab)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier
                                    .tvFocusRing(RoundedCornerShape(16.dp))
                                    .testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = contentMaxWidth)
                            .fillMaxWidth()
                    ) {
                    if (managerUnlockUntilMillis > System.currentTimeMillis()) {
                        ManagerUnlockedBanner(
                            unlockUntilMillis = managerUnlockUntilMillis,
                            onLockNow = { viewModel.lockManagerSession() },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (secondaryScreen != SecondaryScreen.NONE) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    IconButton(
                                        onClick = { setSecondaryScreen(SecondaryScreen.NONE) },
                                        modifier = Modifier
                                            .tvFocusRing(RoundedCornerShape(12.dp))
                                            .testTag("secondary_back_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "رجوع"
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = secondaryScreen.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (secondaryScreen) {
                                    SecondaryScreen.INVENTORY -> InventoryScreen(
                                        store = store,
                                        productsState = productsState,
                                        onSaveProduct = { prod, done ->
                                            requireManagerFace(ProtectedScope.EDITING) {
                                                viewModel.saveProduct(prod, done)
                                            }
                                        },
                                        onDeleteProduct = { id ->
                                            requireManagerFace(ProtectedScope.EDITING) {
                                                viewModel.deleteProduct(id)
                                            }
                                        },
                                        onBulkUpdatePrices = { updates, done ->
                                            requireManagerFace(ProtectedScope.EDITING) {
                                                viewModel.bulkUpdatePrices(updates, done)
                                            }
                                        },
                                        onAddStarterProducts = {
                                            requireManagerFace(ProtectedScope.EDITING) {
                                                viewModel.addStarterProducts()
                                            }
                                        },
                                        onRecordShipment = { p, b, kg, c, done ->
                                            requireManagerFace(ProtectedScope.EDITING) {
                                                viewModel.recordIncomingShipment(p, b, kg, c, done)
                                            }
                                        },
                                        onRecordMortality = { p, b, kg, n, done ->
                                            requireManagerFace(ProtectedScope.EDITING) {
                                                viewModel.recordMortality(p, b, kg, n, done)
                                            }
                                        },
                                        onPrintInventoryPdf = { viewModel.printInventoryPdf(context) }
                                    )

                                    SecondaryScreen.BACKUP -> {
                                        val backupLogsState by viewModel.backupLogsState.collectAsStateWithLifecycle()
                                        val isBackingUp by viewModel.isBackingUp.collectAsStateWithLifecycle()
                                        BackupScreen(
                                            store = store,
                                            userEmail = userEmail,
                                            backupPrefs = backupPrefs,
                                            logsState = backupLogsState,
                                            isBackingUp = isBackingUp,
                                            isLocalMode = isLocalMode,
                                            syncStatus = syncStatus,
                                            localBackupsCount = localBackups.size,
                                            onSaveStoreSettings = { s ->
                                                requireManagerFace(ProtectedScope.STORE_SETTINGS) {
                                                    viewModel.saveStoreSettings(s)
                                                }
                                            },
                                            onUpdateBackupPrefs = { transform ->
                                                requireManagerFace(ProtectedScope.APP_SETTINGS) {
                                                    viewModel.updateBackupPreferences(transform)
                                                }
                                            },
                                            onDriveFolderPicked = viewModel::setDriveFolderUri,
                                            onDriveAccountAuthorized = { token ->
                                                viewModel.onDriveAccountAuthorized(token, runImmediateBackup = true)
                                            },
                                            onRunDriveAccountBackupNow = { onNeedsReauth ->
                                                viewModel.runDriveAccountBackupNow(onNeedsReauth)
                                            },
                                            onDisconnectDriveAccount = {
                                                requireManagerFace(ProtectedScope.APP_SETTINGS) {
                                                    viewModel.disconnectDriveAccount()
                                                }
                                            },
                                            onExportManualPdfToUri = viewModel::exportManualPdfToUri,
                                            onExportManualExcelToUri = viewModel::exportManualExcelToUri,
                                            onExportManualToUri = viewModel::exportManualBackupToUri,
                                            onPrintFullBackupPdf = { viewModel.printFullBackupPdf(context) },
                                            onRestoreFromUri = { uri ->
                                                requireManagerFace(ProtectedScope.APP_SETTINGS) {
                                                    viewModel.restoreFromUri(uri)
                                                }
                                            },
                                            onOpenDriveRestore = {
                                                showDriveBackupsSheet = true
                                                viewModel.loadLatestDriveBackups(20)
                                            },
                                            onRunFullBackupNow = viewModel::runFullBackupNow,
                                            onRunLocalBackupNow = viewModel::runLocalBackupNow,
                                            onOpenLocalBackups = { showLocalBackupsSheet = true },
                                            onOpenTeamSync = { showTeamSyncSheet = true },
                                            onSyncNow = { viewModel.syncNow(silent = false) },
                                            onTestTelegram = viewModel::testTelegramConnection,
                                            onOpenTelegramRestore = {
                                                showTelegramRestoreSheet = true
                                                viewModel.loadLatestTelegramBackups(20)
                                            },
                                            onShareWhatsappBackup = viewModel::shareFullBackupOnWhatsapp,
                                            onOpenWhatsappRestore = {
                                                showWhatsappRestoreSheet = true
                                            },
                                            onRequestSignIn = onRequestSignIn,
                                            onSignOut = {
                                                signOut(context = context, credentialManager = credentialManager, scope = scope)
                                            }
                                        )
                                    }

                                    SecondaryScreen.NONE -> Unit
                                }
                            }
                        }
                    } else {
                        when (currentTab) {
                            CashierTab.HOME -> {
                                val overdueReminders by viewModel.overdueRemindersState.collectAsStateWithLifecycle()
                                HomeScreen(
                                    store = store,
                                    prefs = backupPrefs,
                                    isLocalMode = isLocalMode,
                                    syncStatus = syncStatus,
                                    localBackupsCount = localBackups.size,
                                    products = products,
                                    customers = customers,
                                    invoices = invoices,
                                    expenses = expenses,
                                    payments = payments,
                                    overdueReminders = overdueReminders,
                                    onOpenPos = { setCurrentTab(CashierTab.POS) },
                                    onOpenInventory = { setSecondaryScreen(SecondaryScreen.INVENTORY) },
                                    onOpenCustomers = { setCurrentTab(CashierTab.CUSTOMERS) },
                                    onOpenReports = { setCurrentTab(CashierTab.REPORTS) },
                                    onOpenBackup = { setSecondaryScreen(SecondaryScreen.BACKUP) },
                                    onOpenSettings = { setCurrentTab(CashierTab.SETTINGS) },
                                    onOpenTeamSync = { showTeamSyncSheet = true },
                                    onOpenLocalBackups = { showLocalBackupsSheet = true },
                                    onOpenSmartAssistant = {
                                        autoStartSmartAssistantVoice = false
                                        showSmartAssistantSheet = true
                                    },
                                    onOpenSmartAssistantVoice = {
                                        triggerBackgroundVoice()
                                    },
                                    onToggleTheme = viewModel::toggleThemeMode,
                                    onUpdatePrefs = viewModel::updateBackupPreferences,
                                    onBulkUpdatePrices = { updates, done ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.bulkUpdatePrices(updates, done)
                                        }
                                    },
                                    onAddExpense = viewModel::addExpense,
                                    onUpdateExpense = { e, t, c, a, n, done ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.updateExpense(e, t, c, a, n, done)
                                        }
                                    },
                                    onDeleteExpense = { id ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.deleteExpense(id)
                                        }
                                    },
                                    onRecordReceiptPayment = viewModel::recordPartyPayment,
                                    onDeleteLocalPayment = { pay ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.deleteLocalPayment(pay)
                                        }
                                    },
                                    onPrintPeriodPdf = { label, invs, exps ->
                                        viewModel.printReportPdf(context, label, invs, exps)
                                    },
                                    onShareCustomerPdf = viewModel::shareCustomerStatementOnWhatsapp,
                                    onPrintCustomerPdf = { cust -> viewModel.printCustomerStatementPdf(context, cust) },
                                    onSendCustomerTelegram = viewModel::sendCustomerStatementToTelegram,
                                    onShareExcelWhatsapp = {
                                        viewModel.shareFullBackupOnWhatsapp(BackupFileFormat.EXCEL)
                                    },
                                    onSaveQuickNotes = viewModel::saveQuickNotes,
                                    onSendPaymentReminder = viewModel::sendPaymentReminderOnWhatsapp,
                                    onOpenInvoice = { activeReceiptInvoice = it },
                                    onEditInvoice = { inv ->
                                        requireManagerFace(ProtectedScope.EDITING) { editingInvoice = inv }
                                    },
                                    onOpenPayment = { activeReceiptPayment = it },
                                    onEditPayment = { pay ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            editingReceiptPayment = pay
                                        }
                                    },
                                    onOpenExpense = { activeExpenseVoucher = it }
                                )
                            }

                            CashierTab.POS -> {
                                val isBackingUp by viewModel.isBackingUp.collectAsStateWithLifecycle()
                                PosScreen(
                                    store = store,
                                    productsState = productsState,
                                    customers = customers,
                                    invoices = invoices,
                                    payments = payments,
                                    saleType = saleType,
                                    invoiceKind = invoiceKind,
                                    cartItems = cartItems,
                                    windows = windows,
                                    activeWindowIndex = activeWindowIndex,
                                    activeWindow = activeWindow,
                                    onSelectWindow = viewModel::selectWindow,
                                    onUpdateActiveWindow = viewModel::updateActiveWindow,
                                    selectedCustomerId = selectedCustomerId,
                                    onSelectedCustomerIdChange = viewModel::setSelectedCustomerId,
                                    backupPrefs = backupPrefs,
                                    syncStatus = syncStatus,
                                    isBackingUp = isBackingUp,
                                    isBusy = isBusy,
                                    isLocalMode = isLocalMode,
                                    onSaleTypeChange = viewModel::setSaleType,
                                    onInvoiceKindChange = viewModel::setInvoiceKind,
                                    onAddCartItem = viewModel::addCartItem,
                                    onUpdateCartItem = viewModel::updateCartItem,
                                    onRemoveCartItem = viewModel::removeCartItem,
                                    onClearCart = viewModel::clearCart,
                                    onCompleteSale = viewModel::completeSale,
                                    onSaveProduct = { prod, done ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.saveProduct(prod, done)
                                        }
                                    },
                                    onDeleteProduct = { id ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.deleteProduct(id)
                                        }
                                    },
                                    onBulkUpdatePrices = { updates, done ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.bulkUpdatePrices(updates, done)
                                        }
                                    },
                                    onAddStarterProducts = {
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.addStarterProducts()
                                        }
                                    },
                                    onSaveCustomerAndSelect = viewModel::saveCustomerAndSelect,
                                    onOpenBackupSettings = { setSecondaryScreen(SecondaryScreen.BACKUP) },
                                    onOpenTeamSync = { showTeamSyncSheet = true },
                                    onPrintCustomerPdf = { cust -> viewModel.printCustomerStatementPdf(context, cust) },
                                    onShareCustomerWhatsapp = viewModel::shareCustomerStatementOnWhatsapp,
                                    onSendCustomerTelegram = viewModel::sendCustomerStatementToTelegram,
                                    onOpenInvoice = { activeReceiptInvoice = it },
                                    onEditInvoice = { inv ->
                                        requireManagerFace(ProtectedScope.EDITING) { editingInvoice = inv }
                                    },
                                    onOpenPayment = { activeReceiptPayment = it }
                                )
                            }

                            CashierTab.CUSTOMERS -> {
                                val overdueReminders by viewModel.overdueRemindersState.collectAsStateWithLifecycle()
                                CustomersScreen(
                                    store = store,
                                    customersState = customersState,
                                    invoices = invoices,
                                    payments = payments,
                                    overdueGraceDays = backupPrefs.overdueGraceDays,
                                    overdueReminders = overdueReminders,
                                    onSaveCustomer = { cust, done ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.saveCustomer(cust, done)
                                        }
                                    },
                                    onDeleteCustomer = { id ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.deleteCustomer(id)
                                        }
                                    },
                                    onRecordPartyPayment = viewModel::recordPartyPayment,
                                    onPrintStatementPdf = { cust -> viewModel.printCustomerStatementPdf(context, cust) },
                                    onShareStatementWhatsapp = viewModel::shareCustomerStatementOnWhatsapp,
                                    onSendStatementTelegram = viewModel::sendCustomerStatementToTelegram,
                                    onOpenInvoice = { activeReceiptInvoice = it },
                                    onEditInvoice = { inv ->
                                        requireManagerFace(ProtectedScope.EDITING) { editingInvoice = inv }
                                    },
                                    onOpenPayment = { activeReceiptPayment = it }
                                )
                            }

                            CashierTab.REPORTS -> ReportsScreen(
                                store = store,
                                reportResetEpochMs = backupPrefs.reportResetEpochMs,
                                invoicesState = invoicesState,
                                expensesState = expensesState,
                                customers = customers,
                                payments = payments,
                                products = products,
                                onOpenInvoice = { activeReceiptInvoice = it },
                                onEditInvoice = { inv ->
                                    requireManagerFace(ProtectedScope.EDITING) { editingInvoice = inv }
                                },
                                onOpenPayment = { activeReceiptPayment = it },
                                onEditPayment = { pay ->
                                    requireManagerFace(ProtectedScope.EDITING) {
                                        editingReceiptPayment = pay
                                    }
                                },
                                onOpenExpense = { activeExpenseVoucher = it },
                                onEditExpense = { exp ->
                                    requireManagerFace(ProtectedScope.EDITING) {
                                        editingExpenseVoucher = exp
                                    }
                                },
                                onAddExpense = viewModel::addExpense,
                                onDeleteExpense = { id ->
                                    requireManagerFace(ProtectedScope.EDITING) {
                                        viewModel.deleteExpense(id)
                                    }
                                },
                                onPrintReportPdf = { label, invs, exps ->
                                    viewModel.printReportPdf(context, label, invs, exps)
                                },
                                onShareCustomerPdf = viewModel::shareCustomerStatementOnWhatsapp,
                                onPrintCustomerPdf = { cust -> viewModel.printCustomerStatementPdf(context, cust) },
                                onSendCustomerTelegram = viewModel::sendCustomerStatementToTelegram,
                                onExportExcel = {
                                    viewModel.shareFullBackupOnWhatsapp(BackupFileFormat.EXCEL)
                                }
                            )

                            CashierTab.SETTINGS -> {
                                val duplicateGroupsCount by viewModel.duplicateCustomerGroupsCountState.collectAsStateWithLifecycle()
                                SettingsScreen(
                                    store = store,
                                    prefs = backupPrefs,
                                    products = products,
                                    userEmail = userEmail,
                                    isLocalMode = isLocalMode,
                                    isBusy = isBusy,
                                    syncStatus = syncStatus,
                                    isJoinedSeller = viewModel.isJoinedSeller,
                                    localBackupsCount = localBackups.size,
                                    onSaveStoreSettings = viewModel::saveStoreSettings,
                                    onUpdatePrefs = viewModel::updateBackupPreferences,
                                    onBulkUpdatePrices = { updates, done ->
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.bulkUpdatePrices(updates, done)
                                        }
                                    },
                                    onAddStarterProducts = {
                                        requireManagerFace(ProtectedScope.EDITING) {
                                            viewModel.addStarterProducts()
                                        }
                                    },
                                    onOpenInventory = { setSecondaryScreen(SecondaryScreen.INVENTORY) },
                                    onOpenBackup = { setSecondaryScreen(SecondaryScreen.BACKUP) },
                                    onOpenTeamSync = { showTeamSyncSheet = true },
                                    onOpenLocalBackups = { showLocalBackupsSheet = true },
                                    onOpenDriveRestore = {
                                        showDriveBackupsSheet = true
                                        viewModel.loadLatestDriveBackups(20)
                                    },
                                    onOpenTelegramRestore = {
                                        showTelegramRestoreSheet = true
                                        viewModel.loadLatestTelegramBackups(20)
                                    },
                                    onOpenWhatsappRestore = {
                                        showWhatsappRestoreSheet = true
                                    },
                                    customersCount = customers.size,
                                    duplicateGroupsCount = duplicateGroupsCount,
                                    onOpenCustomerMaintenance = { showCustomerMaintenanceSheet = true },
                                    onExportPdfToUri = viewModel::exportManualPdfToUri,
                                    onExportExcelToUri = viewModel::exportManualExcelToUri,
                                    onRestoreFromUri = { uri ->
                                        requireManagerFace(ProtectedScope.APP_SETTINGS) {
                                            viewModel.restoreFromUri(uri)
                                        }
                                    },
                                    onPrintFullBackupPdf = { viewModel.printFullBackupPdf(context) },
                                    onResetReportPeriod = {
                                        requireManagerFace(ProtectedScope.APP_SETTINGS) {
                                            viewModel.resetReportPeriodToNow()
                                        }
                                    },
                                    onClearLocalInvoices = {
                                        requireManagerFace(ProtectedScope.APP_SETTINGS) {
                                            viewModel.clearLocalInvoicesOnly()
                                        }
                                    },
                                    onRequestSignIn = onRequestSignIn,
                                    onSignOut = {
                                        signOut(context = context, credentialManager = credentialManager, scope = scope)
                                    },
                                    managerUnlockUntilMillis = managerUnlockUntilMillis,
                                    onRequireManagerAuth = requireManagerFace,
                                    onLockManagerNow = { viewModel.lockManagerSession() }
                                )
                            }
                        }
                    }
                    }
                    }
                }
            }

            if (currentTab == CashierTab.HOME && secondaryScreen == SecondaryScreen.NONE && !showSmartAssistantSheet) {
                HomeDockedMicOverlay(
                    state = backgroundVoiceState,
                    useRail = useRail,
                    onMicClick = triggerBackgroundVoice,
                    onCancel = cancelBackgroundVoice,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            }
        }
        }

        if (!isTv) {
            FloatingQuickToolsOverlay(
            isDarkTheme = isDarkTheme,
            sideDockToolsJson = backupPrefs.sideDockToolsJson,
            onUpdateSideDockToolsJson = { json ->
                viewModel.updateBackupPreferences { it.copy(sideDockToolsJson = json) }
            },
            onOpenPos = {
                setSecondaryScreen(SecondaryScreen.NONE)
                setCurrentTab(CashierTab.POS)
            },
            onOpenInventory = {
                setSecondaryScreen(SecondaryScreen.INVENTORY)
            },
            onOpenCustomers = {
                setSecondaryScreen(SecondaryScreen.NONE)
                setCurrentTab(CashierTab.CUSTOMERS)
            },
            onOpenReports = {
                setSecondaryScreen(SecondaryScreen.NONE)
                setCurrentTab(CashierTab.REPORTS)
            },
            onOpenBulkPrices = {
                showQuickBulkPricesSheet = true
            },
            onOpenBackup = {
                setSecondaryScreen(SecondaryScreen.BACKUP)
            },
            onOpenLocalBackups = {
                showLocalBackupsSheet = true
            },
            onOpenTeamSync = {
                showTeamSyncSheet = true
            },
            onPrintFullBackupPdf = {
                viewModel.printFullBackupPdf(context)
            },
            onToggleTheme = viewModel::toggleThemeMode,
            onOpenSettings = {
                setSecondaryScreen(SecondaryScreen.NONE)
                setCurrentTab(CashierTab.SETTINGS)
            },
            onCopyCalculatorResult = { copied ->
                scope.launch {
                    snackbarHostState.showSnackbar("تم نسخ النتيجة ($copied) إلى الحافظة")
                }
            }
        )
        }
    }

    if (showTeamSyncSheet) {
        val teamInvites by viewModel.teamInvitesState.collectAsStateWithLifecycle()
        val teamMembers by viewModel.teamMembersState.collectAsStateWithLifecycle()
        TeamSyncSheet(
            syncStatus = syncStatus,
            isLocalMode = isLocalMode,
            isJoinedSeller = viewModel.isJoinedSeller,
            isBusy = isBusy,
            userEmail = userEmail,
            sellerDisplayName = backupPrefs.sellerDisplayName.ifBlank { authDisplayName },
            invites = teamInvites,
            members = teamMembers,
            onUpdateSellerName = { name ->
                viewModel.updateBackupPreferences { it.copy(sellerDisplayName = name.trim()) }
            },
            onSyncNow = { viewModel.syncNow(silent = false) },
            onCreateInvite = { viewModel.createTeamInviteCode() },
            onDeactivateInvite = { code -> viewModel.deactivateTeamInvite(code) },
            onJoinByCode = { code, name ->
                viewModel.joinWorkspaceByCode(code, name) {
                    showTeamSyncSheet = false
                }
            },
            onLeaveWorkspace = {
                viewModel.leaveTeamWorkspace {
                    showTeamSyncSheet = false
                }
            },
            onUpdateMemberPermissions = viewModel::updateTeamMemberPermissions,
            onRemoveMember = { uid -> viewModel.removeTeamMember(uid) },
            onRequireManagerAuth = requireManagerFace,
            onRequestSignIn = {
                showTeamSyncSheet = false
                onRequestSignIn()
            },
            onDismiss = { showTeamSyncSheet = false }
        )
    }

    if (showLocalBackupsSheet) {
        val isBackingUp by viewModel.isBackingUp.collectAsStateWithLifecycle()
        LocalBackupsManagerSheet(
            backupPrefs = backupPrefs,
            backups = localBackups,
            isBackingUp = isBackingUp,
            isBusy = isBusy,
            onToggleLocalAuto = { enabled ->
                viewModel.updateBackupPreferences { it.copy(localAutoEnabled = enabled) }
            },
            onToggleIncludePdfExcel = { enabled ->
                viewModel.updateBackupPreferences { it.copy(localIncludePdfExcel = enabled) }
            },
            onPickLocalFolder = viewModel::setLocalFolderUri,
            onRunBackupNow = viewModel::runLocalBackupNow,
            onRestoreBackup = viewModel::restoreFromLocalBackup,
            onShareFile = viewModel::shareLocalBackupFile,
            onDeleteBackup = viewModel::deleteLocalBackup,
            onDismiss = { showLocalBackupsSheet = false }
        )
    }

    if (showDriveBackupsSheet) {
        val driveBackups by viewModel.driveBackups.collectAsStateWithLifecycle()
        val isLoadingDriveBackups by viewModel.isLoadingDriveBackups.collectAsStateWithLifecycle()
        val driveBackupsError by viewModel.driveBackupsError.collectAsStateWithLifecycle()
        DriveBackupsRestoreSheet(
            backupPrefs = backupPrefs,
            backups = driveBackups,
            isLoading = isLoadingDriveBackups,
            errorMessage = driveBackupsError,
            isBusy = isBusy,
            onPickDriveFolder = viewModel::setDriveFolderUriAndLoadBackups,
            onDriveAccountAuthorized = { token ->
                viewModel.onDriveAccountAuthorized(token, runImmediateBackup = false)
            },
            onRefresh = { viewModel.loadLatestDriveBackups(20) },
            onRestoreBackup = { entry ->
                viewModel.restoreFromDriveBackup(entry)
                showDriveBackupsSheet = false
            },
            onRestoreManualFile = { uri ->
                viewModel.restoreFromUri(uri)
                showDriveBackupsSheet = false
            },
            onDismiss = { showDriveBackupsSheet = false }
        )
    }

    if (showTelegramRestoreSheet) {
        val telegramBackups by viewModel.telegramBackups.collectAsStateWithLifecycle()
        val isLoadingTelegramBackups by viewModel.isLoadingTelegramBackups.collectAsStateWithLifecycle()
        val telegramBackupsError by viewModel.telegramBackupsError.collectAsStateWithLifecycle()
        MessagingRestoreSheet(
            channel = MessagingRestoreChannel.TELEGRAM,
            backupPrefs = backupPrefs,
            telegramBackups = telegramBackups,
            isLoadingTelegram = isLoadingTelegramBackups,
            telegramError = telegramBackupsError,
            isBusy = isBusy,
            onRefreshTelegram = { viewModel.loadLatestTelegramBackups(20) },
            onRestoreTelegramEntry = { entry ->
                viewModel.restoreFromTelegramBackup(entry)
                showTelegramRestoreSheet = false
            },
            onOpenChannelApp = viewModel::openTelegramApp,
            onRestoreFileUri = { uri ->
                viewModel.restoreFromUri(uri)
                showTelegramRestoreSheet = false
            },
            onDismiss = { showTelegramRestoreSheet = false }
        )
    }

    if (showWhatsappRestoreSheet) {
        MessagingRestoreSheet(
            channel = MessagingRestoreChannel.WHATSAPP,
            backupPrefs = backupPrefs,
            isBusy = isBusy,
            onOpenChannelApp = viewModel::openWhatsappApp,
            onRestoreFileUri = { uri ->
                viewModel.restoreFromUri(uri)
                showWhatsappRestoreSheet = false
            },
            onDismiss = { showWhatsappRestoreSheet = false }
        )
    }

    if (showSmartAssistantSheet) {
        val assistantMessages by smartAssistantViewModel.messages.collectAsStateWithLifecycle()
        val assistantUiState by smartAssistantViewModel.uiState.collectAsStateWithLifecycle()
        SmartAssistantSheet(
            messages = assistantMessages,
            uiState = assistantUiState,
            currency = store.currency,
            hasCustomApiKey = backupPrefs.geminiUserApiKey.isNotBlank(),
            autoStartVoice = autoStartSmartAssistantVoice,
            onAutoStartVoiceConsumed = { autoStartSmartAssistantVoice = false },
            voiceEnabledDefault = backupPrefs.assistantVoiceEnabled,
            voiceLocale = backupPrefs.assistantVoiceLocale,
            voiceName = backupPrefs.assistantVoiceName,
            voiceRate = backupPrefs.assistantVoiceRate,
            voicePitch = backupPrefs.assistantVoicePitch,
            onToggleVoiceEnabled = { enabled ->
                viewModel.updateBackupPreferences { it.copy(assistantVoiceEnabled = enabled) }
            },
            onOpenSettings = {
                autoStartSmartAssistantVoice = false
                showSmartAssistantSheet = false
                setCurrentTab(CashierTab.SETTINGS)
            },
            onSendQuestion = { q ->
                smartAssistantViewModel.askQuestion(
                    question = q,
                    store = store,
                    products = products,
                    customers = customers,
                    invoices = invoices,
                    expenses = expenses,
                    payments = payments,
                    context = context.applicationContext,
                    customApiKey = backupPrefs.geminiUserApiKey,
                    onAutoExecuteActions = { messageId, actions ->
                        executeAssistantActions(messageId, actions, null)
                    }
                )
            },
            onConfirmAction = { messageId, action ->
                when (action.type) {
                    com.example.ai.AssistantActionType.ADD_PRODUCT,
                    com.example.ai.AssistantActionType.UPDATE_PRODUCT -> {
                        val built = smartAssistantViewModel.buildProductFromAction(action, products)
                        built.onSuccess { product ->
                            requireManagerFace(ProtectedScope.EDITING) {
                                viewModel.saveProduct(product) {
                                    smartAssistantViewModel.updateActionStatus(
                                        messageId = messageId,
                                        actionId = action.id,
                                        status = com.example.ai.AssistantActionStatus.EXECUTED,
                                        statusMessage = "تم حفظ الصنف «${product.name}» بنجاح."
                                    )
                                }
                            }
                        }.onFailure { err ->
                            smartAssistantViewModel.updateActionStatus(
                                messageId = messageId,
                                actionId = action.id,
                                status = com.example.ai.AssistantActionStatus.FAILED,
                                statusMessage = err.message ?: "تعذر تجهيز بيانات الصنف."
                            )
                        }
                    }
                    com.example.ai.AssistantActionType.ADD_CUSTOMER,
                    com.example.ai.AssistantActionType.UPDATE_CUSTOMER -> {
                        val built = smartAssistantViewModel.buildCustomerFromAction(action, customers)
                        built.onSuccess { customer ->
                            requireManagerFace(ProtectedScope.EDITING) {
                                viewModel.saveCustomer(customer) {
                                    smartAssistantViewModel.updateActionStatus(
                                        messageId = messageId,
                                        actionId = action.id,
                                        status = com.example.ai.AssistantActionStatus.EXECUTED,
                                        statusMessage = "تم حفظ حساب «${customer.name}» بنجاح."
                                    )
                                }
                            }
                        }.onFailure { err ->
                            smartAssistantViewModel.updateActionStatus(
                                messageId = messageId,
                                actionId = action.id,
                                status = com.example.ai.AssistantActionStatus.FAILED,
                                statusMessage = err.message ?: "تعذر تجهيز بيانات العميل."
                            )
                        }
                    }
                    com.example.ai.AssistantActionType.CREATE_INVOICE -> {
                        val itemsRes = smartAssistantViewModel.buildInvoiceCartItems(
                            action = action,
                            products = products,
                            defaultCrateWeightKg = store.defaultCrateWeightKg
                        )
                        itemsRes.onSuccess { cart ->
                            val matchedCustomer = if (!action.targetId.isBlank() || !action.name.isNullOrBlank()) {
                                smartAssistantViewModel.findMatchingCustomer(action.targetId, action.name, customers)
                            } else null
                            viewModel.openPreparedInvoiceInPos(
                                invoiceKind = com.example.data.InvoiceKind.fromRaw(action.invoiceKind),
                                saleType = com.example.data.SaleType.fromRaw(action.saleType),
                                cartItems = cart,
                                selectedCustomerId = matchedCustomer?.id,
                                paymentMethod = com.example.data.PaymentMethod.fromRaw(action.paymentMethod),
                                paidStr = action.paidAmount?.takeIf { it >= 0.0 }?.let {
                                    com.example.data.formatInputNumber(it)
                                }.orEmpty(),
                                notes = action.notes.orEmpty()
                            )
                            smartAssistantViewModel.updateActionStatus(
                                messageId = messageId,
                                actionId = action.id,
                                status = com.example.ai.AssistantActionStatus.EXECUTED,
                                statusMessage = "تم تجهيز الفاتورة في الكاشير للمراجعة والحفظ."
                            )
                        }.onFailure { err ->
                            smartAssistantViewModel.updateActionStatus(
                                messageId = messageId,
                                actionId = action.id,
                                status = com.example.ai.AssistantActionStatus.FAILED,
                                statusMessage = err.message ?: "تعذر تجهيز الفاتورة."
                            )
                        }
                    }
                }
            },
            onCancelAction = { messageId, actionId ->
                smartAssistantViewModel.updateActionStatus(
                    messageId = messageId,
                    actionId = actionId,
                    status = com.example.ai.AssistantActionStatus.CANCELLED
                )
            },
            onOpenPreparedInvoice = {
                autoStartSmartAssistantVoice = false
                showSmartAssistantSheet = false
                setCurrentTab(CashierTab.POS)
            },
            onClearChat = smartAssistantViewModel::clearConversation,
            onDismiss = {
                autoStartSmartAssistantVoice = false
                showSmartAssistantSheet = false
            }
        )
    }

    if (showCustomerMaintenanceSheet) {
        CustomerMaintenanceSheet(
            customers = customers,
            currency = store.currency,
            isBusy = isBusy,
            onSaveCustomer = { cust, done ->
                requireManagerFace(ProtectedScope.EDITING) {
                    viewModel.saveCustomer(cust, done)
                }
            },
            onMergeCustomers = { primary, duplicates ->
                requireManagerFace(ProtectedScope.EDITING) {
                    viewModel.mergeDuplicateCustomers(primary, duplicates)
                }
            },
            onDeleteCustomersBatch = { ids ->
                requireManagerFace(ProtectedScope.EDITING) {
                    viewModel.deleteCustomersBatch(ids)
                }
            },
            onDismiss = { showCustomerMaintenanceSheet = false }
        )
    }

    activeReceiptInvoice?.let { inv ->
        InvoiceReceiptSheet(
            invoice = inv,
            store = store,
            onPrintPdf = { viewModel.printInvoicePdf(context, inv) },
            onShareWhatsapp = { viewModel.shareInvoiceOnWhatsapp(inv) },
            onSendTelegram = { viewModel.sendInvoiceToTelegram(inv) },
            onEdit = {
                requireManagerFace(ProtectedScope.EDITING) {
                    activeReceiptInvoice = null
                    editingInvoice = inv
                }
            },
            onVoid = {
                requireManagerFace(ProtectedScope.EDITING) {
                    viewModel.voidInvoice(inv) {
                        activeReceiptInvoice = null
                    }
                }
            },
            onDismiss = { activeReceiptInvoice = null }
        )
    }

    activeReceiptPayment?.let { rawPayment ->
        val latestPayment = payments.firstOrNull { it.id == rawPayment.id } ?: rawPayment
        val matchedCust = customers.firstOrNull { latestPayment.customerId.isNotBlank() && it.id == latestPayment.customerId }
            ?: customers.firstOrNull { it.name.trim() == latestPayment.customerName.trim() }
        ReceiptVoucherDetailSheet(
            payment = latestPayment,
            currency = store.currency,
            matchedCustomer = matchedCust,
            onOpenCustomerAccount = matchedCust?.let { cust ->
                {
                    activeReceiptPayment = null
                    inspectingGlobalCustomer = cust
                }
            },
            onEdit = {
                requireManagerFace(ProtectedScope.EDITING) {
                    activeReceiptPayment = null
                    editingReceiptPayment = latestPayment
                }
            },
            onDelete = if (isLocalMode) {
                {
                    requireManagerFace(ProtectedScope.EDITING) {
                        activeReceiptPayment = null
                        deletingReceiptPayment = latestPayment
                    }
                }
            } else null,
            onDismiss = { activeReceiptPayment = null }
        )
    }

    editingReceiptPayment?.let { pay ->
        EditReceiptVoucherSheet(
            payment = pay,
            currency = store.currency,
            isBusy = isBusy,
            onSave = { amount, method, kind, notes ->
                viewModel.updateCustomerPayment(
                    original = pay,
                    newAmount = amount,
                    newMethod = method,
                    newKind = kind,
                    newNotes = notes
                ) {
                    editingReceiptPayment = null
                }
            },
            onDismiss = { editingReceiptPayment = null }
        )
    }

    deletingReceiptPayment?.let { pay ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deletingReceiptPayment = null },
            title = { androidx.compose.material3.Text("حذف سند القبض") },
            text = { androidx.compose.material3.Text("سيتم حذف سند \"${pay.customerName}\" بمبلغ ${formatMoney(pay.amount, store.currency)} وإرجاع المبلغ لرصيد الحساب.") },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        viewModel.deleteLocalPayment(pay)
                        deletingReceiptPayment = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                ) { androidx.compose.material3.Text("حذف") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { deletingReceiptPayment = null }) {
                    androidx.compose.material3.Text("إلغاء")
                }
            }
        )
    }

    activeExpenseVoucher?.let { rawExp ->
        val latestExp = expenses.firstOrNull { it.id == rawExp.id } ?: rawExp
        val matchedCust = customers.firstOrNull { cust ->
            val q = latestExp.title.trim()
            q.isNotBlank() && (cust.name.trim() == q || q.contains(cust.name.trim()))
        }
        PaymentVoucherDetailSheet(
            expense = latestExp,
            currency = store.currency,
            matchedCustomer = matchedCust,
            onOpenCustomerAccount = matchedCust?.let { cust ->
                {
                    activeExpenseVoucher = null
                    inspectingGlobalCustomer = cust
                }
            },
            onEdit = {
                requireManagerFace(ProtectedScope.EDITING) {
                    activeExpenseVoucher = null
                    editingExpenseVoucher = latestExp
                }
            },
            onDelete = {
                requireManagerFace(ProtectedScope.EDITING) {
                    activeExpenseVoucher = null
                    deletingExpenseVoucher = latestExp
                }
            },
            onDismiss = { activeExpenseVoucher = null }
        )
    }

    editingExpenseVoucher?.let { exp ->
        HomeVoucherSheet(
            initialKind = VoucherKind.PAYMENT,
            editingExpense = exp,
            customers = customers,
            currency = store.currency,
            onSaveReceipt = { _, _, _, _ -> },
            onSavePayment = { _, _, _, _ -> },
            onUpdatePayment = { original, title, category, amount, notes ->
                viewModel.updateExpense(original, title, category, amount, notes) {
                    editingExpenseVoucher = null
                }
            },
            onOpenCustomers = {
                editingExpenseVoucher = null
                setCurrentTab(CashierTab.CUSTOMERS)
            },
            onDismiss = { editingExpenseVoucher = null }
        )
    }

    deletingExpenseVoucher?.let { exp ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deletingExpenseVoucher = null },
            title = { androidx.compose.material3.Text("حذف سند الصرف") },
            text = { androidx.compose.material3.Text("هل تريد حذف سند \"${exp.title}\" بمبلغ ${formatMoney(exp.amount, store.currency)}؟") },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        viewModel.deleteExpense(exp.id)
                        deletingExpenseVoucher = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                ) { androidx.compose.material3.Text("حذف") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { deletingExpenseVoucher = null }) {
                    androidx.compose.material3.Text("إلغاء")
                }
            }
        )
    }

    inspectingGlobalCustomer?.let { rawCust ->
        val latestCust = customers.firstOrNull { it.id == rawCust.id }
            ?: customers.firstOrNull { it.name.trim() == rawCust.name.trim() }
            ?: rawCust
        val custInvoices = invoices.filter {
            (latestCust.id.isNotBlank() && it.customerId == latestCust.id) ||
                it.customerName.trim() == latestCust.name.trim()
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        val custPayments = payments.filter {
            (latestCust.id.isNotBlank() && it.customerId == latestCust.id) ||
                it.customerName.trim() == latestCust.name.trim()
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        CustomerAccountDetailSheet(
            customer = latestCust,
            store = store,
            invoices = custInvoices,
            payments = custPayments,
            onPrintPdf = { viewModel.printCustomerStatementPdf(context, latestCust) },
            onSendWhatsappPdf = { viewModel.shareCustomerStatementOnWhatsapp(latestCust) },
            onSendTelegramPdf = { viewModel.sendCustomerStatementToTelegram(latestCust) },
            onOpenInvoice = { inv ->
                inspectingGlobalCustomer = null
                activeReceiptInvoice = inv
            },
            onEditInvoice = { inv ->
                requireManagerFace(ProtectedScope.EDITING) {
                    inspectingGlobalCustomer = null
                    editingInvoice = inv
                }
            },
            onOpenPayment = { p ->
                inspectingGlobalCustomer = null
                activeReceiptPayment = p
            },
            onDismiss = { inspectingGlobalCustomer = null }
        )
    }

    editingInvoice?.let { inv ->
        EditInvoiceSheet(
            invoice = inv,
            store = store,
            isBusy = isBusy,
            onSave = { updatedItems, method, discount, paid, notes ->
                viewModel.updateInvoice(
                    original = inv,
                    updatedItems = updatedItems,
                    paymentMethod = method,
                    discount = discount,
                    paidAmount = paid,
                    notes = notes
                ) { saved ->
                    editingInvoice = null
                    activeReceiptInvoice = saved
                }
            },
            onDismiss = { editingInvoice = null }
        )
    }

    if (showQuickBulkPricesSheet) {
        BulkPriceEditorSheet(
            products = products,
            currency = store.currency,
            onSave = { updated ->
                requireManagerFace(ProtectedScope.EDITING) {
                    viewModel.bulkUpdatePrices(updated) {
                        showQuickBulkPricesSheet = false
                    }
                }
            },
            onDismiss = { showQuickBulkPricesSheet = false }
        )
    }

    enrollPromptState?.let { (missingScope, pendingAction) ->
        ManagerFaceEnrollDialog(
            scope = missingScope,
            isJoinedSeller = viewModel.isJoinedSeller,
            onOpenSecuritySettings = { ManagerBiometricAuth.openSecuritySettings(context) },
            onContinueOnceForOwner = { pendingAction() },
            onDismiss = { enrollPromptState = null }
        )
    }
}
