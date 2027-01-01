package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
import com.example.data.BackupChannel
import com.example.data.BackupChannelResult
import com.example.data.BackupLog
import com.example.data.BackupManager
import com.example.data.BackupPreferences
import com.example.data.BackupSettingsStore
import com.example.data.BackupStatus
import com.example.data.DRIVE_CLOUD_URI_PREFIX
import com.example.data.CartItem
import com.example.data.CashierRepository
import com.example.data.Customer
import com.example.data.CustomerOverdueInfo
import com.example.data.CustomerPayment
import com.example.data.DriveBackupEntry
import com.example.data.ExcelExportManager
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceLineItem
import com.example.data.InvoiceStatus
import com.example.data.LocalBackupEntry
import com.example.data.LocalCashierStore
import com.example.data.NetworkSyncMonitor
import com.example.data.PaymentKind
import com.example.data.PaymentMethod
import com.example.data.PdfExportManager
import com.example.data.PoultryProduct
import com.example.data.SaleType
import com.example.data.StoreInvite
import com.example.data.StoreMember
import com.example.data.StoreSettings
import com.example.data.SyncStatusUi
import com.example.data.TelegramBackupEntry
import com.example.data.UiState
import com.example.data.buildCustomerStatementText
import com.example.data.buildFullSummaryText
import com.example.data.buildInvoiceReceiptText
import com.example.data.buildPaymentReminderWhatsappMessage
import com.example.data.computeOverdueReminders
import com.example.data.formatFileStamp
import com.example.data.friendlyFirestoreMessage
import com.example.ui.screens.findDuplicateCustomerGroups
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class BackupFileFormat { PDF, EXCEL, BOTH }

data class CashierWindowSession(
    val index: Int,
    val saleType: SaleType = SaleType.RETAIL,
    val invoiceKind: InvoiceKind = InvoiceKind.SALE,
    val cartItems: List<CartItem> = emptyList(),
    val selectedCustomerId: String? = null,
    val productSearchQuery: String = "",
    val checkoutOpen: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidStr: String = "",
    val notes: String = "",
    val dueDateMs: Long? = null
) {
    val labelAr: String get() = "نافذة ${index + 1}"
    val hasActiveCart: Boolean get() = cartItems.isNotEmpty()
    val hasPendingEdits: Boolean
        get() = cartItems.isNotEmpty() ||
            !selectedCustomerId.isNullOrBlank() ||
            paidStr.isNotBlank() ||
            notes.isNotBlank() ||
            dueDateMs != null ||
            paymentMethod != PaymentMethod.CASH
}

sealed interface AppBannerEvent {
    data class Message(val text: String, val isError: Boolean = false) : AppBannerEvent
    data class OpenInvoiceReceipt(val invoice: Invoice, val autoPromptWhatsapp: Boolean) : AppBannerEvent
}

class CashierViewModel(
    private val repository: CashierRepository?,
    private val localStore: LocalCashierStore?,
    private val backupSettingsStore: BackupSettingsStore,
    private val backupManager: BackupManager,
    private val pdfExportManager: PdfExportManager,
    private val excelExportManager: ExcelExportManager,
    private val networkSyncMonitor: NetworkSyncMonitor,
    private val authUserId: String,
    private val workspaceOwnerUid: String,
    private val authDisplayName: String,
    private val authUserEmail: String,
    val isLocalMode: Boolean = repository == null
) : ViewModel() {

    private val effectiveWorkspaceUid: String =
        if (!isLocalMode && workspaceOwnerUid.isNotBlank()) workspaceOwnerUid else authUserId

    val isJoinedSeller: Boolean = !isLocalMode && effectiveWorkspaceUid != authUserId

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing Firestore stream", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = initial
            )

    private fun <T> Flow<T>.toLocalUiStateFlow(initial: T): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(initial)
            )

    val storeSettingsState: StateFlow<UiState<StoreSettings>> =
        repository?.observeSettings(effectiveWorkspaceUid)?.toUiStateFlow(UiState.Success(StoreSettings()))
            ?: checkNotNull(localStore).settings.toLocalUiStateFlow(localStore.settings.value)

    val productsState: StateFlow<UiState<List<PoultryProduct>>> =
        repository?.observeProducts(effectiveWorkspaceUid)?.toUiStateFlow()
            ?: checkNotNull(localStore).products.toLocalUiStateFlow(localStore.products.value)

    val customersState: StateFlow<UiState<List<Customer>>> =
        repository?.observeCustomers(effectiveWorkspaceUid)?.toUiStateFlow()
            ?: checkNotNull(localStore).customers.toLocalUiStateFlow(localStore.customers.value)

    val invoicesState: StateFlow<UiState<List<Invoice>>> =
        repository?.observeInvoices(effectiveWorkspaceUid)?.toUiStateFlow()
            ?: checkNotNull(localStore).invoices.toLocalUiStateFlow(localStore.invoices.value)

    val expensesState: StateFlow<UiState<List<Expense>>> =
        repository?.observeExpenses(effectiveWorkspaceUid)?.toUiStateFlow()
            ?: checkNotNull(localStore).expenses.toLocalUiStateFlow(localStore.expenses.value)

    val paymentsState: StateFlow<UiState<List<CustomerPayment>>> =
        repository?.observePayments(effectiveWorkspaceUid)?.toUiStateFlow()
            ?: checkNotNull(localStore).payments.toLocalUiStateFlow(localStore.payments.value)

    val backupLogsState: StateFlow<UiState<List<BackupLog>>> =
        repository?.observeBackupLogs(effectiveWorkspaceUid)?.toUiStateFlow()
            ?: checkNotNull(localStore).backupLogs.toLocalUiStateFlow(localStore.backupLogs.value)

    val teamInvitesState: StateFlow<List<StoreInvite>> =
        if (repository != null && !isJoinedSeller) {
            repository.observeMyInvites()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())
        } else {
            MutableStateFlow<List<StoreInvite>>(emptyList()).asStateFlow()
        }

    val teamMembersState: StateFlow<List<StoreMember>> =
        if (repository != null) {
            repository.observeMembers(effectiveWorkspaceUid)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())
        } else {
            MutableStateFlow<List<StoreMember>>(emptyList()).asStateFlow()
        }

    private fun checkMemberPermission(labelAr: String, predicate: (StoreMember) -> Boolean): Boolean {
        if (!isJoinedSeller || repository == null) return true
        val me = teamMembersState.value.firstOrNull { it.uid == authUserId } ?: return true
        if (!me.active) {
            emitMsg("تم إيقاف حسابك مؤقتاً من قبل صاحب المحل.", true)
            return false
        }
        if (!predicate(me)) {
            emitMsg("لا تملك صلاحية «$labelAr». تواصل مع صاحب المحل لتعديل صلاحياتك.", true)
            return false
        }
        return true
    }

    private val _managerUnlockUntilMillis = MutableStateFlow(0L)
    val managerUnlockUntilMillis: StateFlow<Long> = _managerUnlockUntilMillis.asStateFlow()

    fun isManagerUnlocked(): Boolean = System.currentTimeMillis() < _managerUnlockUntilMillis.value

    fun grantManagerUnlock(durationMinutes: Int) {
        val clamped = durationMinutes.coerceIn(0, 60)
        _managerUnlockUntilMillis.value = if (clamped == 0) {
            0L
        } else {
            System.currentTimeMillis() + clamped * 60_000L
        }
    }

    fun lockManagerSession() {
        _managerUnlockUntilMillis.value = 0L
        emitMsg("تم قفل وضع المدير. ستُطلب بصمة الوجه عند أي تعديل قادم.")
    }

    fun currentMemberRequiresFace(): Boolean {
        if (!isJoinedSeller || repository == null) return true
        val me = teamMembersState.value.firstOrNull { it.uid == authUserId } ?: return true
        return me.requiresManagerFace()
    }

    val backupPrefs: StateFlow<BackupPreferences> = backupSettingsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), BackupPreferences())

    val overdueRemindersState: StateFlow<List<CustomerOverdueInfo>> = combine(
        customersState,
        invoicesState,
        paymentsState,
        backupPrefs.map { it.overdueGraceDays }.distinctUntilChanged()
    ) { custUi, invUi, payUi, graceDays ->
        val custs = (custUi as? UiState.Success)?.data ?: return@combine emptyList()
        val invs = (invUi as? UiState.Success)?.data ?: emptyList()
        val pays = (payUi as? UiState.Success)?.data ?: emptyList()
        computeOverdueReminders(custs, invs, pays, graceDays)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val duplicateCustomerGroupsCountState: StateFlow<Int> = customersState
        .map { custUi ->
            val custs = (custUi as? UiState.Success)?.data ?: return@map 0
            findDuplicateCustomerGroups(custs).size
        }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    private val backupMutex = Mutex()
    private val _localBackups = MutableStateFlow<List<LocalBackupEntry>>(emptyList())
    val localBackups: StateFlow<List<LocalBackupEntry>> = _localBackups.asStateFlow()

    private val _driveBackups = MutableStateFlow<List<DriveBackupEntry>>(emptyList())
    val driveBackups: StateFlow<List<DriveBackupEntry>> = _driveBackups.asStateFlow()

    private val _isLoadingDriveBackups = MutableStateFlow(false)
    val isLoadingDriveBackups: StateFlow<Boolean> = _isLoadingDriveBackups.asStateFlow()

    private val _driveBackupsError = MutableStateFlow<String?>(null)
    val driveBackupsError: StateFlow<String?> = _driveBackupsError.asStateFlow()

    private val _telegramBackups = MutableStateFlow<List<TelegramBackupEntry>>(emptyList())
    val telegramBackups: StateFlow<List<TelegramBackupEntry>> = _telegramBackups.asStateFlow()

    private val _isLoadingTelegramBackups = MutableStateFlow(false)
    val isLoadingTelegramBackups: StateFlow<Boolean> = _isLoadingTelegramBackups.asStateFlow()

    private val _telegramBackupsError = MutableStateFlow<String?>(null)
    val telegramBackupsError: StateFlow<String?> = _telegramBackupsError.asStateFlow()

    private val _lastSyncedAtMillis = MutableStateFlow(System.currentTimeMillis())
    private val _syncingNow = MutableStateFlow(false)

    private val pendingWritesFlow: Flow<Int> =
        repository?.observePendingWritesCount(effectiveWorkspaceUid) ?: flowOf(0)

    val syncStatus: StateFlow<SyncStatusUi> = combine(
        networkSyncMonitor.isOnline,
        pendingWritesFlow,
        _lastSyncedAtMillis,
        _syncingNow,
        combine(backupPrefs, storeSettingsState) { p, s -> p to s }
    ) { online, pending, lastSynced, syncingNow, prefsAndStore ->
        val (prefs, storeState) = prefsAndStore
        val storeName = (storeState as? UiState.Success)?.data?.storeName
            ?.ifBlank { prefs.linkedWorkspaceStoreName }
            ?: prefs.linkedWorkspaceStoreName
        SyncStatusUi(
            online = online,
            pendingWritesCount = pending,
            lastSyncedAtMillis = lastSynced,
            workspaceOwnerUid = effectiveWorkspaceUid,
            workspaceStoreName = storeName,
            joinedAsSeller = isJoinedSeller,
            syncingNow = syncingNow
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SyncStatusUi(
            online = networkSyncMonitor.isOnline.value,
            workspaceOwnerUid = effectiveWorkspaceUid,
            joinedAsSeller = isJoinedSeller
        )
    )

    private val customizedWindowSaleTypes = mutableSetOf<Int>()
    private val _activeWindowIndex = MutableStateFlow(0)
    val activeWindowIndex: StateFlow<Int> = _activeWindowIndex.asStateFlow()

    private val _windows = MutableStateFlow(
        List(MAX_CASHIER_WINDOWS) { CashierWindowSession(index = it) }
    )
    val windows: StateFlow<List<CashierWindowSession>> = _windows.asStateFlow()

    val activeWindow: StateFlow<CashierWindowSession> = combine(_windows, _activeWindowIndex) { list, idx ->
        list.getOrElse(idx) { list.first() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CashierWindowSession(index = 0))

    val saleType: StateFlow<SaleType> = activeWindow
        .map { it.saleType }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, SaleType.RETAIL)

    val invoiceKind: StateFlow<InvoiceKind> = activeWindow
        .map { it.invoiceKind }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, InvoiceKind.SALE)

    val cartItems: StateFlow<List<CartItem>> = activeWindow
        .map { it.cartItems }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val selectedCustomerId: StateFlow<String?> = activeWindow
        .map { it.selectedCustomerId }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isBackingUp = MutableStateFlow(false)
    val isBackingUp: StateFlow<Boolean> = _isBackingUp.asStateFlow()

    private val _events = MutableSharedFlow<AppBannerEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<AppBannerEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val saved = backupSettingsStore.getCurrent().defaultSaleTypeEnum()
            _windows.value = _windows.value.map { session ->
                if (session.index !in customizedWindowSaleTypes && session.cartItems.isEmpty()) {
                    session.copy(saleType = saved)
                } else session
            }
            refreshLocalBackups()
        }

        if (repository != null) {
            if (isJoinedSeller) {
                viewModelScope.launch {
                    val active = repository.verifyMembership(effectiveWorkspaceUid)
                    if (!active) {
                        backupSettingsStore.update {
                            it.copy(
                                linkedWorkspaceOwnerUid = "",
                                linkedWorkspaceStoreName = ""
                            )
                        }
                        emitMsg("تم إيقاف صلاحية البيع في هذا المحل، تم الرجوع لحسابك الخاص.", true)
                    }
                }
            }

            // Auto-sync queued offline operations whenever connectivity resumes
            viewModelScope.launch {
                networkSyncMonitor.isOnline
                    .drop(1)
                    .distinctUntilChanged()
                    .collect { online ->
                        if (online) {
                            syncNow(silent = true)
                        }
                    }
            }
        }
    }

    private fun friendlyError(err: Throwable): String =
        if (isLocalMode) (err.message ?: "حدث خطأ أثناء الحفظ المحلي.") else friendlyFirestoreMessage(err)

    private suspend fun activeSellerName(): String {
        val custom = backupSettingsStore.getCurrent().sellerDisplayName.trim()
        return custom
            .ifBlank { authDisplayName.trim() }
            .ifBlank { authUserEmail.substringBefore('@').trim() }
            .ifBlank { if (isLocalMode) "المستخدم المحلي" else "البائع" }
            .take(80)
    }

    private suspend fun logBackup(
        channel: BackupChannel,
        status: BackupStatus,
        triggerEvent: String,
        summary: String,
        errorMessage: String = ""
    ) {
        if (repository != null) {
            repository.logBackupEvent(channel, status, triggerEvent, summary, errorMessage, effectiveWorkspaceUid)
        } else {
            localStore?.logBackupEvent(channel, status, triggerEvent, summary, errorMessage)
        }
    }

    // Snapshot helpers
    private fun currentStore(): StoreSettings =
        (storeSettingsState.value as? UiState.Success)?.data ?: StoreSettings()

    private fun currentProducts(): List<PoultryProduct> =
        (productsState.value as? UiState.Success)?.data ?: emptyList()

    private fun currentCustomers(): List<Customer> =
        (customersState.value as? UiState.Success)?.data ?: emptyList()

    private fun currentInvoices(): List<Invoice> =
        (invoicesState.value as? UiState.Success)?.data ?: emptyList()

    private fun currentExpenses(): List<Expense> =
        (expensesState.value as? UiState.Success)?.data ?: emptyList()

    private fun currentPayments(): List<CustomerPayment> =
        (paymentsState.value as? UiState.Success)?.data ?: emptyList()

    private fun updateWindow(index: Int, transform: (CashierWindowSession) -> CashierWindowSession) {
        val safeIdx = index.coerceIn(0, MAX_CASHIER_WINDOWS - 1)
        _windows.value = _windows.value.mapIndexed { i, w ->
            if (i == safeIdx) transform(w) else w
        }
    }

    private fun currentWindowSession(): CashierWindowSession {
        val idx = _activeWindowIndex.value.coerceIn(0, MAX_CASHIER_WINDOWS - 1)
        return _windows.value.getOrElse(idx) { _windows.value.first() }
    }

    fun selectWindow(index: Int) {
        _activeWindowIndex.value = index.coerceIn(0, MAX_CASHIER_WINDOWS - 1)
    }

    fun updateActiveWindow(transform: (CashierWindowSession) -> CashierWindowSession) {
        updateWindow(_activeWindowIndex.value, transform)
    }

    fun openPreparedInvoiceInPos(
        invoiceKind: InvoiceKind,
        saleType: SaleType,
        cartItems: List<CartItem>,
        selectedCustomerId: String?,
        paymentMethod: PaymentMethod,
        paidStr: String,
        notes: String
    ): Int {
        val currentIdx = _activeWindowIndex.value.coerceIn(0, MAX_CASHIER_WINDOWS - 1)
        val currentWindows = _windows.value
        val targetIdx = when {
            !currentWindows[currentIdx].hasActiveCart -> currentIdx
            else -> currentWindows.indexOfFirst { !it.hasActiveCart }.takeIf { it >= 0 } ?: currentIdx
        }
        customizedWindowSaleTypes.add(targetIdx)
        updateWindow(targetIdx) { win ->
            win.copy(
                invoiceKind = invoiceKind,
                saleType = saleType,
                cartItems = cartItems,
                selectedCustomerId = selectedCustomerId,
                paymentMethod = paymentMethod,
                paidStr = paidStr,
                notes = notes,
                checkoutOpen = true
            )
        }
        _activeWindowIndex.value = targetIdx
        return targetIdx
    }

    fun setSelectedCustomerId(customerId: String?) {
        updateWindow(_activeWindowIndex.value) { it.copy(selectedCustomerId = customerId) }
    }

    fun setSaleType(type: SaleType) {
        val idx = _activeWindowIndex.value.coerceIn(0, MAX_CASHIER_WINDOWS - 1)
        customizedWindowSaleTypes.add(idx)
        updateWindow(idx) { it.copy(saleType = type) }
    }

    fun setInvoiceKind(kind: InvoiceKind) {
        updateWindow(_activeWindowIndex.value) { it.copy(invoiceKind = kind) }
    }

    fun addCartItem(
        product: PoultryProduct,
        birdCount: Long,
        crateCount: Long,
        tarePerCrateKg: Double,
        grossWeightKg: Double,
        tareWeightKg: Double,
        netWeightKg: Double,
        pricePerKg: Double
    ) {
        if (netWeightKg <= 0.0) {
            emitMsg("الوزن الصافي يجب أن يكون أكبر من صفر.", true)
            return
        }
        val item = CartItem(
            localId = UUID.randomUUID().toString(),
            productId = product.id,
            productName = product.name,
            birdCount = birdCount.coerceAtLeast(0L),
            crateCount = crateCount.coerceAtLeast(0L),
            tarePerCrateKg = tarePerCrateKg.coerceAtLeast(0.0),
            grossWeightKg = grossWeightKg.coerceAtLeast(netWeightKg),
            tareWeightKg = tareWeightKg.coerceAtLeast(0.0),
            netWeightKg = netWeightKg,
            pricePerKg = pricePerKg.coerceAtLeast(0.0),
            costPerKg = product.costPerKg
        )
        val idx = _activeWindowIndex.value
        updateWindow(idx) { it.copy(cartItems = it.cartItems + item) }
        emitMsg("تمت إضافة ${product.name} (${String.format(Locale.US, "%.2f", netWeightKg)} كجم) إلى السلة.")
    }

    fun removeCartItem(localId: String) {
        updateWindow(_activeWindowIndex.value) { win ->
            val updated = win.cartItems.filterNot { it.localId == localId }
            win.copy(
                cartItems = updated,
                checkoutOpen = if (updated.isEmpty()) false else win.checkoutOpen
            )
        }
    }

    fun updateCartItem(updated: CartItem) {
        updateWindow(_activeWindowIndex.value) { win ->
            win.copy(cartItems = win.cartItems.map { if (it.localId == updated.localId) updated else it })
        }
    }

    fun clearCart() {
        updateWindow(_activeWindowIndex.value) {
            it.copy(
                cartItems = emptyList(),
                selectedCustomerId = null,
                checkoutOpen = false,
                paymentMethod = PaymentMethod.CASH,
                paidStr = "",
                notes = "",
                dueDateMs = null
            )
        }
    }

    private fun generateInvoiceNumber(prefix: String, kind: InvoiceKind): String {
        val cleanPrefix = if (kind == InvoiceKind.PURCHASE) {
            "PUR"
        } else {
            prefix.trim().uppercase().take(8).ifEmpty { "INV" }
        }
        val datePart = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
        val seq = (currentInvoices().size + 1).toString().padStart(3, '0')
        val rand = (10..99).random()
        return "$cleanPrefix-$datePart-$seq$rand"
    }

    fun completeSale(
        customer: Customer?,
        paymentMethod: PaymentMethod,
        discount: Double,
        paidAmount: Double,
        notes: String,
        invoiceKind: InvoiceKind = currentWindowSession().invoiceKind,
        onDone: () -> Unit
    ) {
        if (!checkMemberPermission("إنشاء الفواتير") { it.effectiveCanSell() }) return
        val targetWindowIndex = _activeWindowIndex.value.coerceIn(0, MAX_CASHIER_WINDOWS - 1)
        val windowSnapshot = currentWindowSession()
        val items = windowSnapshot.cartItems
        val windowSaleType = windowSnapshot.saleType
        if (items.isEmpty()) {
            emitMsg("السلة فارغة — أضف صنفاً أولاً.", true)
            return
        }
        val subtotal = com.example.data.roundMoney(items.sumOf { it.lineTotal })
        val safeDiscount = com.example.data.roundMoney(discount.coerceIn(0.0, subtotal))
        val totalAmount = com.example.data.roundMoney((subtotal - safeDiscount).coerceAtLeast(0.0))
        val safePaidOnInvoice = com.example.data.roundMoney(paidAmount.coerceIn(0.0, totalAmount))
        val remaining = com.example.data.roundMoney((totalAmount - safePaidOnInvoice).coerceAtLeast(0.0))
        val hasRealCustomer = customer != null && customer.id.isNotBlank()
        if (invoiceKind == InvoiceKind.SALE && !hasRealCustomer && (paymentMethod == PaymentMethod.CREDIT || remaining > 0.009)) {
            emitMsg("لا يمكن استكمال فاتورة بيع أجل دون اختيار عميل حقيقي.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val prefs = backupSettingsStore.getCurrent()
            val invNo = generateInvoiceNumber(prefs.invoicePrefix, invoiceKind)
            val sellerName = activeSellerName()
            val result = if (repository != null) {
                repository.createInvoice(
                    invoiceNumber = invNo,
                    invoiceKind = invoiceKind,
                    saleType = windowSaleType,
                    customer = customer,
                    paymentMethod = paymentMethod,
                    cartItems = items,
                    productsSnapshot = currentProducts(),
                    discount = discount,
                    paidAmount = paidAmount,
                    notes = notes,
                    workspaceOwnerUid = effectiveWorkspaceUid,
                    sellerName = sellerName
                )
            } else {
                checkNotNull(localStore).createInvoice(
                    invoiceNumber = invNo,
                    invoiceKind = invoiceKind,
                    saleType = windowSaleType,
                    customer = customer,
                    paymentMethod = paymentMethod,
                    cartItems = items,
                    discount = discount,
                    paidAmount = paidAmount,
                    notes = notes,
                    sellerName = sellerName
                )
            }
            _isBusy.value = false
            result.onSuccess { savedInvoice ->
                updateWindow(targetWindowIndex) {
                    it.copy(
                        cartItems = emptyList(),
                        selectedCustomerId = null,
                        productSearchQuery = "",
                        checkoutOpen = false,
                        paymentMethod = PaymentMethod.CASH,
                        paidStr = "",
                        notes = "",
                        dueDateMs = null
                    )
                }
                onDone()
                val label = if (invoiceKind == InvoiceKind.PURCHASE) "فاتورة شراء" else "فاتورة بيع"
                val offlineSuffix = if (!isLocalMode && !networkSyncMonitor.isOnline.value) " (ستُزامن تلقائياً عند الاتصال)" else ""
                emitMsg("تم حفظ $label $invNo وجاري النسخ المحلي التلقائي$offlineSuffix")
                triggerAutoBackup(
                    triggerEvent = "$label $invNo",
                    extraInvoice = savedInvoice
                )
                val shouldOpenWa = invoiceKind == InvoiceKind.SALE &&
                    prefs.whatsappAutoOpenOnSale && !prefs.isWhatsappCloudConfigured
                _events.tryEmit(AppBannerEvent.OpenInvoiceReceipt(savedInvoice, autoPromptWhatsapp = shouldOpenWa))
            }.onFailure { err ->
                emitMsg(friendlyError(err), true)
            }
        }
    }

    suspend fun saveProductImmediate(product: PoultryProduct): Result<PoultryProduct> {
        if (!checkMemberPermission("إدارة الأصناف والأسعار") { it.effectiveCanManageProducts() }) {
            return Result.failure(SecurityException("ليس لديك صلاحية إدارة الأصناف."))
        }
        _isBusy.value = true
        val res = repository?.saveProduct(product, effectiveWorkspaceUid)
            ?: checkNotNull(localStore).saveProduct(product)
        _isBusy.value = false
        return res.map { savedId ->
            val saved = if (product.id.isBlank() && savedId.isNotBlank()) product.copy(id = savedId) else product
            emitMsg("تم حفظ الصنف «${saved.name}» تلقائياً.")
            triggerAutoBackup("مساعد ذكي — حفظ صنف: ${saved.name}")
            saved
        }.onFailure { emitMsg(friendlyError(it), true) }
    }

    fun saveProduct(product: PoultryProduct, onDone: () -> Unit) {
        if (!checkMemberPermission("إدارة الأصناف والأسعار") { it.effectiveCanManageProducts() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.saveProduct(product, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).saveProduct(product)
            _isBusy.value = false
            res.onSuccess {
                onDone()
                emitMsg("تم حفظ الصنف ${product.name}.")
                triggerAutoBackup("تحديث صنف: ${product.name}")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun deleteProduct(productId: String) {
        if (!checkMemberPermission("حذف الأصناف") { it.effectiveCanManageProducts() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.deleteProduct(productId, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).deleteProduct(productId)
            _isBusy.value = false
            res.onSuccess {
                emitMsg("تم حذف الصنف.")
                triggerAutoBackup("حذف صنف")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun bulkUpdatePrices(updates: List<PoultryProduct>, onDone: () -> Unit) {
        if (!checkMemberPermission("تعديل أسعار الأصناف") { it.effectiveCanManageProducts() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.bulkUpdatePrices(updates, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).bulkUpdatePrices(updates)
            _isBusy.value = false
            res.onSuccess {
                onDone()
                emitMsg("تم تحديث أسعار اليوم لجميع الأصناف بنجاح.")
                triggerAutoBackup("تحديث أسعار اليوم")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun addStarterProducts() {
        if (!checkMemberPermission("إدارة الأصناف والأسعار") { it.effectiveCanManageProducts() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.addStarterProducts(effectiveWorkspaceUid)
                ?: checkNotNull(localStore).addStarterProducts()
            _isBusy.value = false
            res.onSuccess {
                emitMsg("تمت إضافة أصناف الفراخ والطيور الأساسية بنجاح.")
                triggerAutoBackup("إضافة الأصناف الأساسية")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun recordIncomingShipment(
        product: PoultryProduct,
        addedBirds: Long,
        addedKg: Double,
        newCostPerKg: Double,
        onDone: () -> Unit
    ) {
        if (!checkMemberPermission("إدارة المخزون والوارد") { it.effectiveCanManageProducts() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.recordIncomingShipment(product, addedBirds, addedKg, newCostPerKg, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).recordIncomingShipment(product, addedBirds, addedKg, newCostPerKg)
            _isBusy.value = false
            res.onSuccess {
                onDone()
                emitMsg("تم تسجيل الوارد الجديد لصنف ${product.name}.")
                triggerAutoBackup("وارد جديد: ${product.name} (+$addedBirds طائر)")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun recordMortality(
        product: PoultryProduct,
        deadBirds: Long,
        deadKg: Double,
        notes: String,
        onDone: () -> Unit
    ) {
        if (!checkMemberPermission("تسجيل النافق والمصروفات") { it.effectiveCanManageExpenses() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val sellerName = activeSellerName()
            val res = repository?.recordMortality(product, deadBirds, deadKg, notes, effectiveWorkspaceUid, sellerName)
                ?: checkNotNull(localStore).recordMortality(product, deadBirds, deadKg, notes)
            _isBusy.value = false
            res.onSuccess {
                onDone()
                emitMsg("تم تسجيل النافق وخصمه من المخزون.")
                triggerAutoBackup("تسجيل نافق: ${product.name} (-$deadBirds)")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun saveCustomer(customer: Customer, onDone: () -> Unit) {
        saveCustomerAndSelect(customer) { _ -> onDone() }
    }

    suspend fun saveCustomerImmediate(customer: Customer): Result<Customer> {
        if (!checkMemberPermission("إدارة العملاء والموردين") { it.effectiveCanManageCustomers() }) {
            return Result.failure(SecurityException("ليس لديك صلاحية إدارة العملاء."))
        }
        _isBusy.value = true
        val res = repository?.saveCustomer(customer, effectiveWorkspaceUid)
            ?: checkNotNull(localStore).saveCustomer(customer)
        _isBusy.value = false
        return res.map { savedId ->
            val saved = if (savedId.isNotBlank()) customer.copy(id = savedId) else customer
            emitMsg("تم حفظ حساب «${saved.name}» تلقائياً.")
            triggerAutoBackup("مساعد ذكي — حفظ حساب: ${saved.name}")
            saved
        }.onFailure { emitMsg(friendlyError(it), true) }
    }

    fun saveCustomerAndSelect(customer: Customer, onSavedId: (String) -> Unit) {
        if (!checkMemberPermission("إدارة العملاء والموردين") { it.effectiveCanManageCustomers() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.saveCustomer(customer, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).saveCustomer(customer)
            _isBusy.value = false
            res.onSuccess { savedId ->
                onSavedId(savedId)
                emitMsg("تم حفظ بيانات ${customer.name}.")
                triggerAutoBackup("تحديث حساب: ${customer.name}")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun deleteCustomer(customerId: String) {
        if (!checkMemberPermission("حذف العملاء") { it.effectiveCanManageCustomers() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.deleteCustomer(customerId, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).deleteCustomer(customerId)
            _isBusy.value = false
            res.onSuccess {
                emitMsg("تم حذف الحساب.")
                triggerAutoBackup("حذف حساب عميل/مورد")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun deleteCustomersBatch(customerIds: List<String>, onDone: () -> Unit = {}) {
        if (!checkMemberPermission("حذف العملاء") { it.effectiveCanManageCustomers() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.deleteCustomersBatch(customerIds, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).deleteCustomersBatch(customerIds)
            _isBusy.value = false
            res.onSuccess { count ->
                emitMsg("تم حذف $count حساب عميل بنجاح.")
                triggerAutoBackup("حذف جماعي لحسابات العملاء")
                onDone()
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun mergeDuplicateCustomers(
        primary: Customer,
        duplicates: List<Customer>,
        onDone: () -> Unit = {}
    ) {
        if (!checkMemberPermission("دمج حسابات العملاء") { it.effectiveCanManageCustomers() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.mergeDuplicateCustomers(primary, duplicates, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).mergeDuplicateCustomers(primary, duplicates)
            _isBusy.value = false
            res.onSuccess { mergedCount ->
                emitMsg("تم دمج $mergedCount حساب مكرر في «${primary.name}» بنجاح.")
                triggerAutoBackup("دمج حسابات عملاء مكررة")
                onDone()
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun recordCustomerPayment(
        customer: Customer,
        amount: Double,
        method: PaymentMethod,
        notes: String,
        onDone: () -> Unit
    ) {
        val inferredKind = if (customer.typeEnum() == com.example.data.CustomerType.SUPPLIER || customer.debtBalance < 0.0) {
            PaymentKind.SUPPLIER_PAYOUT
        } else {
            PaymentKind.COLLECTION
        }
        recordPartyPayment(customer, amount, method, inferredKind, notes, onDone)
    }

    fun recordPartyPayment(
        customer: Customer,
        amount: Double,
        method: PaymentMethod,
        paymentKind: PaymentKind,
        notes: String,
        onDone: () -> Unit
    ) {
        if (!checkMemberPermission("تحصيل الدفعات وصرف الموردين") { it.effectiveCanCollectPayments() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val sellerName = activeSellerName()
            val res = repository?.recordCustomerPayment(
                customer = customer,
                amount = amount,
                method = method,
                notes = notes,
                paymentKind = paymentKind,
                workspaceOwnerUid = effectiveWorkspaceUid,
                sellerName = sellerName
            ) ?: checkNotNull(localStore).recordCustomerPayment(
                customer = customer,
                amount = amount,
                method = method,
                notes = notes,
                paymentKind = paymentKind,
                sellerName = sellerName
            )
            _isBusy.value = false
            res.onSuccess {
                onDone()
                val verb = if (paymentKind == PaymentKind.SUPPLIER_PAYOUT) "صرف الدفعة للمورد" else "تحصيل الدفعة"
                emitMsg("تم $verb وتحديث رصيد ${customer.name}.")
                val msg = "💵 *${paymentKind.labelAr} — ${currentStore().storeName}*\n👤 الاسم: ${customer.name}\n💰 المبلغ: $amount ${currentStore().currency}\n💳 الطريقة: ${method.labelAr}"
                triggerAutoBackup("${paymentKind.labelAr}: ${customer.name}", messageOverride = msg)
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun voidInvoice(invoice: Invoice, onDone: () -> Unit) {
        if (!checkMemberPermission("إلغاء الفواتير") { it.effectiveCanEditInvoices() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.voidInvoice(invoice, currentProducts(), effectiveWorkspaceUid)
                ?: checkNotNull(localStore).voidInvoice(invoice)
            _isBusy.value = false
            res.onSuccess {
                onDone()
                emitMsg("تم إلغاء الفاتورة ${invoice.invoiceNumber} وتحديث المخزون والحساب.")
                triggerAutoBackup("إلغاء فاتورة ${invoice.invoiceNumber}")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun updateInvoice(
        original: Invoice,
        updatedItems: List<InvoiceLineItem>,
        paymentMethod: PaymentMethod,
        discount: Double,
        paidAmount: Double,
        notes: String,
        onDone: (Invoice) -> Unit = {}
    ) {
        if (!checkMemberPermission("تعديل الفواتير") { it.effectiveCanEditInvoices() }) return
        val isPurchase = original.invoiceKindEnum() == InvoiceKind.PURCHASE
        val subtotal = com.example.data.roundMoney(updatedItems.sumOf { it.netWeightKg * it.pricePerKg })
        val safeDiscount = com.example.data.roundMoney(discount.coerceIn(0.0, subtotal))
        val totalAmount = com.example.data.roundMoney((subtotal - safeDiscount).coerceAtLeast(0.0))
        val safePaid = com.example.data.roundMoney(paidAmount.coerceIn(0.0, totalAmount))
        val remaining = com.example.data.roundMoney((totalAmount - safePaid).coerceAtLeast(0.0))
        if (!isPurchase && original.customerId.isBlank() && (paymentMethod == PaymentMethod.CREDIT || remaining > 0.009)) {
            emitMsg("لا يمكن تحويل فاتورة بدون عميل حقيقي إلى بيع أجل.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.updateInvoice(
                original = original,
                updatedItems = updatedItems,
                paymentMethod = paymentMethod,
                discount = discount,
                paidAmount = paidAmount,
                notes = notes,
                productsSnapshot = currentProducts(),
                workspaceOwnerUid = effectiveWorkspaceUid
            ) ?: checkNotNull(localStore).updateInvoice(
                original = original,
                updatedItems = updatedItems,
                paymentMethod = paymentMethod,
                discount = discount,
                paidAmount = paidAmount,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess { saved ->
                onDone(saved)
                emitMsg("تم تعديل الفاتورة ${saved.invoiceNumber} وتحديث الرصيد والمخزون بنجاح.")
                triggerAutoBackup("تعديل فاتورة ${saved.invoiceNumber}")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun addExpense(title: String, category: ExpenseCategory, amount: Double, notes: String, onDone: () -> Unit) {
        if (!checkMemberPermission("تسجيل المصروفات") { it.effectiveCanManageExpenses() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val sellerName = activeSellerName()
            val res = repository?.addExpense(title, category, amount, notes, effectiveWorkspaceUid, sellerName)
                ?: checkNotNull(localStore).addExpense(title, category, amount, notes, sellerName)
            _isBusy.value = false
            res.onSuccess {
                onDone()
                emitMsg("تم تسجيل المصروف.")
                triggerAutoBackup("مصروف: $title ($amount)")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun updateExpense(
        existing: Expense,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        notes: String,
        onDone: () -> Unit
    ) {
        if (!checkMemberPermission("تعديل المصروفات") { it.effectiveCanManageExpenses() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.updateExpense(
                expenseId = existing.id,
                title = title,
                category = category,
                amount = amount,
                notes = notes,
                mortalityBirds = existing.mortalityBirds,
                mortalityKg = existing.mortalityKg,
                workspaceOwnerUid = effectiveWorkspaceUid
            ) ?: checkNotNull(localStore).updateExpense(
                expenseId = existing.id,
                title = title,
                category = category,
                amount = amount,
                notes = notes
            )
            _isBusy.value = false
            res.onSuccess {
                onDone()
                emitMsg("تم تعديل سند الصرف بنجاح.")
                triggerAutoBackup("تعديل سند صرف: $title ($amount)")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun deleteExpense(expenseId: String) {
        if (!checkMemberPermission("حذف المصروفات") { it.effectiveCanManageExpenses() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.deleteExpense(expenseId, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).deleteExpense(expenseId)
            _isBusy.value = false
            res.onSuccess {
                emitMsg("تم حذف السند / المصروف.")
                triggerAutoBackup("حذف سند صرف")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun deleteLocalPayment(payment: CustomerPayment) {
        val local = localStore ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = local.deleteLocalPayment(payment)
            _isBusy.value = false
            res.onSuccess {
                emitMsg("تم حذف السند وإرجاع المبلغ إلى رصيد ${payment.customerName}.")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun updateCustomerPayment(
        original: CustomerPayment,
        newAmount: Double,
        newMethod: PaymentMethod,
        newKind: PaymentKind,
        newNotes: String,
        onDone: () -> Unit
    ) {
        if (!checkMemberPermission("تعديل سندات القبض والصرف") { it.effectiveCanCollectPayments() }) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.updateCustomerPayment(
                original = original,
                newAmount = newAmount,
                newMethod = newMethod,
                newKind = newKind,
                newNotes = newNotes,
                workspaceOwnerUid = effectiveWorkspaceUid
            ) ?: checkNotNull(localStore).updateCustomerPayment(
                original = original,
                newAmount = newAmount,
                newMethod = newMethod,
                newKind = newKind,
                newNotes = newNotes
            )
            _isBusy.value = false
            res.onSuccess {
                onDone()
                emitMsg("تم تعديل سند القبض وتحديث الرصيد بنجاح.")
                triggerAutoBackup("تعديل سند قبض: ${original.customerName} ($newAmount)")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun saveStoreSettings(settings: StoreSettings) {
        if (isJoinedSeller) {
            emitMsg("تعديل إعدادات المحل الرئيسية متاح لصاحب المحل فقط.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository?.saveSettings(settings, effectiveWorkspaceUid)
                ?: checkNotNull(localStore).saveSettings(settings)
            _isBusy.value = false
            res.onSuccess { emitMsg("تم حفظ إعدادات المحل.") }
                .onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun updateBackupPreferences(transform: (BackupPreferences) -> BackupPreferences) {
        viewModelScope.launch {
            backupSettingsStore.update(transform)
        }
    }

    fun toggleThemeMode() {
        viewModelScope.launch {
            backupSettingsStore.update { prefs ->
                val next = if (prefs.themeModeEnum() == AppThemeMode.DARK) {
                    AppThemeMode.LIGHT
                } else {
                    AppThemeMode.DARK
                }
                prefs.copy(themeMode = next.name)
            }
        }
    }

    fun saveQuickNotes(notes: String) {
        viewModelScope.launch {
            backupSettingsStore.update { it.copy(quickNotes = notes) }
            emitMsg("تم حفظ المذكرة.")
        }
    }

    fun resetReportPeriodToNow() {
        viewModelScope.launch {
            backupSettingsStore.update { it.copy(reportResetEpochMs = System.currentTimeMillis()) }
            emitMsg("تم بدء فترة تقارير جديدة من الآن.")
        }
    }

    fun clearLocalInvoicesOnly() {
        val local = localStore ?: return
        viewModelScope.launch {
            _isBusy.value = true
            local.clearLocalInvoicesOnly()
            _isBusy.value = false
            emitMsg("تم تصفير الفواتير المحلية مع الاحتفاظ بأرصدة العملاء.")
        }
    }

    fun setDriveFolderUri(uri: Uri) {
        viewModelScope.launch {
            val name = backupManager.resolveFolderDisplayName(uri)
            backupSettingsStore.update {
                it.copy(
                    driveFolderUri = uri.toString(),
                    driveFolderName = name,
                    driveAutoEnabled = true
                )
            }
            emitMsg("تم ربط مجلد قوقل درايف: $name")
        }
    }

    fun setDriveFolderUriAndLoadBackups(uri: Uri) {
        viewModelScope.launch {
            val name = backupManager.resolveFolderDisplayName(uri)
            backupSettingsStore.update {
                it.copy(
                    driveFolderUri = uri.toString(),
                    driveFolderName = name,
                    driveAutoEnabled = true
                )
            }
            emitMsg("تم ربط مجلد قوقل درايف: $name")
            loadLatestDriveBackups(limit = 20)
        }
    }

    fun onDriveAccountAuthorized(
        accessToken: String,
        accountEmail: String = "",
        runImmediateBackup: Boolean = true
    ) {
        viewModelScope.launch {
            _isBackingUp.value = true
            val folderRes = backupManager.ensureDriveCloudFolder(accessToken)
            folderRes.onSuccess { folderId ->
                val resolvedEmail = accountEmail.ifBlank { authUserEmail }
                backupSettingsStore.update {
                    it.copy(
                        driveAccountConnected = true,
                        driveAccountEmail = resolvedEmail,
                        driveCloudFolderId = folderId,
                        driveAutoEnabled = true
                    )
                }
                emitMsg("تم ربط حساب قوقل درايف بنجاح!")
                if (runImmediateBackup) {
                    val uploadRes = runCloudDriveBackupWithToken(accessToken, folderId, "تفعيل النسخ إلى قوقل درايف")
                    if (uploadRes.status == BackupStatus.SUCCESS) {
                        emitMsg("تم رفع أول نسخة احتياطية إلى حساب قوقل درايف بنجاح!")
                    } else {
                        emitMsg(uploadRes.errorMessage.ifBlank { uploadRes.summary }, true)
                    }
                }
                loadLatestDriveBackups(limit = 20)
            }.onFailure { err ->
                emitMsg(err.message ?: "تعذر تهيئة مجلد قوقل درايف.", true)
            }
            _isBackingUp.value = false
        }
    }

    fun disconnectDriveAccount() {
        viewModelScope.launch {
            backupSettingsStore.update {
                it.copy(
                    driveAccountConnected = false,
                    driveAccountEmail = "",
                    driveCloudFolderId = ""
                )
            }
            _driveBackups.value = emptyList()
            _driveBackupsError.value = null
            emitMsg("تم فصل حساب قوقل درايف.")
        }
    }

    fun runDriveAccountBackupNow(onNeedsReauth: () -> Unit = {}) {
        viewModelScope.launch {
            val token = backupManager.tryGetDriveAccessToken()
            if (token.isNullOrBlank()) {
                onNeedsReauth()
                return@launch
            }
            _isBackingUp.value = true
            val prefs = backupSettingsStore.getCurrent()
            val folderId = prefs.driveCloudFolderId.ifBlank {
                backupManager.ensureDriveCloudFolder(token).getOrElse { err ->
                    _isBackingUp.value = false
                    emitMsg(err.message ?: "تعذر إنشاء مجلد قوقل درايف.", true)
                    return@launch
                }.also { newId ->
                    backupSettingsStore.update {
                        it.copy(
                            driveAccountConnected = true,
                            driveCloudFolderId = newId,
                            driveAutoEnabled = true
                        )
                    }
                }
            }
            val res = runCloudDriveBackupWithToken(token, folderId, "نسخ يدوي إلى قوقل درايف")
            _isBackingUp.value = false
            if (res.status == BackupStatus.SUCCESS) {
                emitMsg("تم رفع النسخة الاحتياطية إلى حساب قوقل درايف بنجاح.")
            } else {
                emitMsg(res.errorMessage.ifBlank { res.summary }, true)
            }
        }
    }

    private suspend fun runCloudDriveBackupWithToken(
        accessToken: String,
        folderId: String,
        triggerEvent: String
    ): BackupChannelResult {
        val stamp = formatFileStamp()
        val json = buildCurrentJsonAsync(triggerEvent)
        val jsonFile = runCatching { backupManager.writeLocalBackupFile("cashier_backup_$stamp.json", json) }.getOrNull()
        val pdfFile = runCatching {
            pdfExportManager.generateFullBackupPdf(
                store = currentStore(),
                products = currentProducts(),
                customers = currentCustomers(),
                invoices = currentInvoices(),
                expenses = currentExpenses(),
                payments = currentPayments(),
                triggerEvent = triggerEvent,
                embeddedBackupJson = json
            )
        }.getOrNull()
        val excelFile = runCatching {
            excelExportManager.generateFullBackupExcel(
                store = currentStore(),
                products = currentProducts(),
                customers = currentCustomers(),
                invoices = currentInvoices(),
                expenses = currentExpenses(),
                payments = currentPayments(),
                triggerEvent = triggerEvent,
                embeddedBackupJson = json
            )
        }.getOrNull()
        val files = listOfNotNull(jsonFile, pdfFile, excelFile)
        val res = backupManager.uploadFilesToGoogleDrive(accessToken, folderId, files)
        if (res.status == BackupStatus.SUCCESS) {
            backupSettingsStore.markLastBackup(BackupChannel.GDRIVE, System.currentTimeMillis())
        }
        logBackup(res.channel, res.status, triggerEvent, res.summary, res.errorMessage)
        return res
    }

    fun loadLatestDriveBackups(limit: Int = 20) {
        viewModelScope.launch {
            val prefs = backupSettingsStore.getCurrent()
            if (prefs.isDriveCloudConfigured) {
                _isLoadingDriveBackups.value = true
                _driveBackupsError.value = null
                val token = backupManager.tryGetDriveAccessToken()
                if (token.isNullOrBlank()) {
                    _driveBackups.value = emptyList()
                    _driveBackupsError.value = "يرجى الضغط على «ربط حساب قوقل درايف» لتجديد إذن الوصول وعرض النسخ."
                    _isLoadingDriveBackups.value = false
                    return@launch
                }
                val folderId = prefs.driveCloudFolderId.ifBlank {
                    backupManager.ensureDriveCloudFolder(token).getOrElse { err ->
                        _driveBackups.value = emptyList()
                        _driveBackupsError.value = err.message ?: "تعذر الوصول إلى مجلد النسخ الاحتياطي في قوقل درايف."
                        _isLoadingDriveBackups.value = false
                        return@launch
                    }.also { newId ->
                        backupSettingsStore.update { it.copy(driveCloudFolderId = newId) }
                    }
                }
                val res = backupManager.listDriveAccountBackups(token, folderId, limit = limit)
                res.onSuccess { list ->
                    _driveBackups.value = list
                    _driveBackupsError.value = null
                }.onFailure { err ->
                    _driveBackups.value = emptyList()
                    _driveBackupsError.value = err.message ?: "تعذر جلب النسخ من حساب قوقل درايف."
                }
                _isLoadingDriveBackups.value = false
                return@launch
            }

            val treeUri = prefs.driveFolderUri
            if (treeUri.isBlank()) {
                _driveBackups.value = emptyList()
                _driveBackupsError.value = null
                _isLoadingDriveBackups.value = false
                return@launch
            }
            _isLoadingDriveBackups.value = true
            _driveBackupsError.value = null
            val res = backupManager.listDriveBackupsFromTreeUri(treeUri, limit = limit)
            res.onSuccess { list ->
                _driveBackups.value = list
                _driveBackupsError.value = null
            }.onFailure { err ->
                _driveBackups.value = emptyList()
                _driveBackupsError.value = err.message ?: "تعذر قراءة النسخ من مجلد قوقل درايف. تأكد من الصلاحية وأعد ربط المجلد."
            }
            _isLoadingDriveBackups.value = false
        }
    }

    fun restoreFromDriveBackup(entry: DriveBackupEntry) {
        viewModelScope.launch {
            _isBusy.value = true
            val readRes = if (entry.uriString.startsWith(DRIVE_CLOUD_URI_PREFIX)) {
                val fileId = entry.uriString.removePrefix(DRIVE_CLOUD_URI_PREFIX)
                val token = backupManager.tryGetDriveAccessToken()
                if (token.isNullOrBlank()) {
                    Result.failure(IllegalStateException("يرجى إعادة ربط حساب قوقل درايف لتنزيل النسخة."))
                } else {
                    backupManager.downloadDriveAccountBackup(token, fileId, entry.name)
                }
            } else {
                val uri = Uri.parse(entry.uriString)
                backupManager.readBackupPayloadFromUri(uri)
            }
            readRes.onSuccess { content ->
                val restoreRes = repository?.restoreFromBackupJson(content, effectiveWorkspaceUid)
                    ?: checkNotNull(localStore).restoreFromBackupJson(content)
                restoreRes.onSuccess { count ->
                    emitMsg("تمت استعادة $count سجل من نسخة قوقل درايف (${entry.name}) بنجاح.")
                }.onFailure { err ->
                    emitMsg("فشل الاستعادة من قوقل درايف: ${friendlyError(err)}", true)
                }
            }.onFailure { err ->
                emitMsg("تعذر قراءة ملف النسخة من قوقل درايف: ${err.message}", true)
            }
            _isBusy.value = false
        }
    }

    fun setLocalFolderUri(uri: Uri) {
        viewModelScope.launch {
            val name = backupManager.resolveFolderDisplayName(uri)
            backupSettingsStore.update {
                it.copy(
                    localFolderUri = uri.toString(),
                    localFolderName = name,
                    localAutoEnabled = true
                )
            }
            emitMsg("تم اختيار مجلد النسخ المحلي على الهاتف: $name")
        }
    }

    fun refreshLocalBackups() {
        viewModelScope.launch {
            _localBackups.value = backupManager.listLocalAutoBackups()
        }
    }

    fun runLocalBackupNow() {
        viewModelScope.launch {
            _isBackingUp.value = true
            val prefs = backupSettingsStore.getCurrent()
            val stamp = formatFileStamp()
            val trigger = "نسخ محلي فوري"
            val json = buildCurrentJsonAsync(trigger)
            val extras = mutableListOf<File>()
            if (prefs.localIncludePdfExcel) {
                runCatching {
                    pdfExportManager.generateFullBackupPdf(
                        store = currentStore(),
                        products = currentProducts(),
                        customers = currentCustomers(),
                        invoices = currentInvoices(),
                        expenses = currentExpenses(),
                        payments = currentPayments(),
                        triggerEvent = trigger,
                        fileName = "cashier_backup_$stamp.pdf",
                        embeddedBackupJson = json
                    )
                }.getOrNull()?.let { extras.add(it) }
                runCatching {
                    excelExportManager.generateFullBackupExcel(
                        store = currentStore(),
                        products = currentProducts(),
                        customers = currentCustomers(),
                        invoices = currentInvoices(),
                        expenses = currentExpenses(),
                        payments = currentPayments(),
                        triggerEvent = trigger,
                        fileName = "cashier_backup_$stamp.xlsx",
                        embeddedBackupJson = json
                    )
                }.getOrNull()?.let { extras.add(it) }
            }
            val res = backupManager.saveAutoLocalBackup(
                stamp = stamp,
                jsonContent = json,
                extraFiles = extras,
                customFolderUri = prefs.localFolderUri
            )
            _isBackingUp.value = false
            res.onSuccess {
                backupSettingsStore.markLastBackup(BackupChannel.LOCAL, System.currentTimeMillis())
                _localBackups.value = backupManager.listLocalAutoBackups()
                logBackup(BackupChannel.LOCAL, BackupStatus.SUCCESS, trigger, "تم حفظ نسخة محلية (JSON + PDF + Excel)")
                emitMsg("تم حفظ نسخة محلية جديدة على الهاتف بنجاح.")
            }.onFailure { err ->
                logBackup(BackupChannel.LOCAL, BackupStatus.FAILED, trigger, "فشل النسخ المحلي", err.message.orEmpty())
                emitMsg("فشل النسخ المحلي: ${err.message}", true)
            }
        }
    }

    fun restoreFromLocalBackup(entry: LocalBackupEntry) {
        val candidatePath = entry.jsonFilePath?.takeIf { File(it).exists() }
            ?: entry.excelFilePath?.takeIf { File(it).exists() }
            ?: entry.pdfFilePath?.takeIf { File(it).exists() }
        if (candidatePath.isNullOrBlank()) {
            emitMsg("ملف الاستعادة غير موجود في هذه النسخة.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val candidateFile = File(candidatePath)
            val readRes = runCatching {
                backupManager.parseBackupBytes(
                    bytes = candidateFile.readBytes(),
                    fileNameHint = candidateFile.name
                ).getOrThrow()
            }
            readRes.onSuccess { content ->
                val restoreRes = repository?.restoreFromBackupJson(content, effectiveWorkspaceUid)
                    ?: checkNotNull(localStore).restoreFromBackupJson(content)
                restoreRes.onSuccess { count ->
                    emitMsg("تمت استعادة $count سجل من النسخة المحلية بنجاح.")
                }.onFailure { err ->
                    emitMsg("فشل الاستعادة: ${friendlyError(err)}", true)
                }
            }.onFailure { err ->
                emitMsg("تعذر قراءة ملف النسخة: ${err.message}", true)
            }
            _isBusy.value = false
        }
    }

    fun deleteLocalBackup(entry: LocalBackupEntry) {
        viewModelScope.launch {
            backupManager.deleteLocalAutoBackup(entry)
            _localBackups.value = backupManager.listLocalAutoBackups()
            emitMsg("تم حذف النسخة المحلية.")
        }
    }

    fun shareLocalBackupFile(path: String) {
        val file = File(path)
        if (!file.exists()) {
            emitMsg("الملف غير موجود.", true)
            return
        }
        val ok = backupManager.launchGenericFileShare(
            file = file,
            mimeType = backupManager.mimeTypeForFile(file),
            title = "مشاركة ملف النسخة الاحتياطية"
        )
        if (!ok) emitMsg("تعذر فتح نافذة المشاركة.", true)
    }

    // ---- Multi-Phone Team Sync ----

    fun createTeamInviteCode() {
        val repo = repository ?: run {
            emitMsg("المزامنة بين أكثر من هاتف تتطلب تسجيل الدخول بحساب قوقل.", true)
            return
        }
        if (isJoinedSeller) {
            emitMsg("إنشاء أكواد الدعوة متاح لصاحب المحل فقط.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val seller = activeSellerName()
            val res = repo.createTeamInvite(
                storeName = currentStore().storeName,
                ownerName = seller,
                ownerEmail = authUserEmail
            )
            _isBusy.value = false
            res.onSuccess { invite ->
                emitMsg("تم إنشاء كود الدعوة: ${invite.inviteCode}")
            }.onFailure { err ->
                emitMsg(friendlyError(err), true)
            }
        }
    }

    fun deactivateTeamInvite(inviteCode: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.deactivateInvite(inviteCode)
            _isBusy.value = false
            res.onSuccess { emitMsg("تم إيقاف كود الدعوة $inviteCode.") }
                .onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun joinWorkspaceByCode(inviteCode: String, sellerNameInput: String, onDone: () -> Unit) {
        val repo = repository ?: run {
            emitMsg("سجل الدخول بحساب قوقل أولاً للانضمام إلى فريق المحل.", true)
            return
        }
        if (!networkSyncMonitor.checkNow()) {
            emitMsg("يلزم وجود اتصال بالإنترنت للانضمام لأول مرة بكود الدعوة.", true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val chosenName = sellerNameInput.trim().ifBlank { activeSellerName() }
            val res = repo.joinWorkspaceByCode(inviteCode, chosenName)
            _isBusy.value = false
            res.onSuccess { invite ->
                backupSettingsStore.update {
                    it.copy(
                        linkedAccountUid = authUserId,
                        linkedWorkspaceOwnerUid = invite.ownerUid,
                        linkedWorkspaceStoreName = invite.storeName,
                        sellerDisplayName = chosenName
                    )
                }
                emitMsg("تم الانضمام بنجاح إلى محل: ${invite.storeName}")
                onDone()
            }.onFailure { err ->
                emitMsg(friendlyError(err), true)
            }
        }
    }

    fun leaveTeamWorkspace(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (repository != null && isJoinedSeller) {
                repository.removeMember(effectiveWorkspaceUid, authUserId)
            }
            backupSettingsStore.update {
                it.copy(
                    linkedWorkspaceOwnerUid = "",
                    linkedWorkspaceStoreName = ""
                )
            }
            emitMsg("تمت العودة إلى متجرك الخاص.")
            onDone()
        }
    }

    fun updateTeamMemberPermissions(member: StoreMember) {
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.updateMemberPermissions(effectiveWorkspaceUid, member)
            _isBusy.value = false
            res.onSuccess {
                val statusLabel = if (member.active) member.roleEnum().labelAr else "موقوف مؤقتاً"
                emitMsg("تم حفظ صلاحيات ${member.displayName.ifBlank { "العضو" }} ($statusLabel) بنجاح.")
            }.onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun removeTeamMember(memberUid: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.removeMember(effectiveWorkspaceUid, memberUid)
            _isBusy.value = false
            res.onSuccess { emitMsg("تمت إزالة البائع من الفريق.") }
                .onFailure { emitMsg(friendlyError(it), true) }
        }
    }

    fun syncNow(silent: Boolean = false) {
        val repo = repository
        if (repo == null) {
            if (!silent) emitMsg("أنت تعمل حالياً بالوضع المحلي بدون حساب قوقل.")
            return
        }
        if (!networkSyncMonitor.checkNow()) {
            if (!silent) emitMsg("لا يوجد إنترنت حالياً — العمليات محفوظة محلياً وستُزامن تلقائياً فور الاتصال.")
            return
        }
        viewModelScope.launch {
            val hadPending = syncStatus.value.pendingWritesCount > 0
            _syncingNow.value = true
            val ok = repo.waitForPendingSync(8000L)
            _syncingNow.value = false
            if (ok) {
                _lastSyncedAtMillis.value = System.currentTimeMillis()
                if (!silent || hadPending) {
                    emitMsg("تمت مزامنة جميع البيانات مع السحابة والأجهزة الأخرى.")
                }
            } else if (!silent) {
                emitMsg("جاري إكمال المزامنة في الخلفية...", true)
            }
        }
    }

    fun exportManualBackupToUri(uri: Uri) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val json = buildCurrentJsonAsync("نسخ يدوي JSON للاستعادة")
                val res = backupManager.saveTextToDocumentUri(uri, json)
                res.onSuccess {
                    backupSettingsStore.markLastBackup(BackupChannel.GDRIVE, System.currentTimeMillis())
                    logBackup(BackupChannel.GDRIVE, BackupStatus.SUCCESS, "نسخ يدوي JSON", "تم تصدير ملف الاستعادة بنجاح")
                    emitMsg("تم تصدير ملف الاستعادة JSON بنجاح.")
                }.onFailure { err ->
                    logBackup(BackupChannel.GDRIVE, BackupStatus.FAILED, "نسخ يدوي JSON", "فشل التصدير", err.message.orEmpty())
                    emitMsg("فشل التصدير: ${err.message}", true)
                }
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    fun exportManualPdfToUri(uri: Uri) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val store = currentStore()
                val products = currentProducts()
                val customers = currentCustomers()
                val invoices = currentInvoices()
                val expenses = currentExpenses()
                val payments = currentPayments()
                val res = runCatching {
                    val trigger = "نسخة احتياطية يدوية PDF"
                    val json = withContext(Dispatchers.Default) {
                        backupManager.buildBackupJson(store, products, customers, invoices, expenses, payments, trigger)
                    }
                    val pdfFile = pdfExportManager.generateFullBackupPdf(
                        store = store,
                        products = products,
                        customers = customers,
                        invoices = invoices,
                        expenses = expenses,
                        payments = payments,
                        triggerEvent = trigger,
                        embeddedBackupJson = json
                    )
                    backupManager.saveFileToDocumentUri(uri, pdfFile).getOrThrow()
                }
                res.onSuccess {
                    backupSettingsStore.markLastBackup(BackupChannel.GDRIVE, System.currentTimeMillis())
                    logBackup(BackupChannel.GDRIVE, BackupStatus.SUCCESS, "تصدير PDF", "تم تصدير النسخة الاحتياطية PDF بنجاح")
                    emitMsg("تم حفظ ملف النسخة الاحتياطية PDF بنجاح.")
                }.onFailure { err ->
                    logBackup(BackupChannel.GDRIVE, BackupStatus.FAILED, "تصدير PDF", "فشل تصدير PDF", err.message.orEmpty())
                    emitMsg("فشل تصدير PDF: ${err.message}", true)
                }
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    fun exportManualExcelToUri(uri: Uri) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val store = currentStore()
                val products = currentProducts()
                val customers = currentCustomers()
                val invoices = currentInvoices()
                val expenses = currentExpenses()
                val payments = currentPayments()
                val res = runCatching {
                    val trigger = "نسخة احتياطية يدوية Excel"
                    val json = withContext(Dispatchers.Default) {
                        backupManager.buildBackupJson(store, products, customers, invoices, expenses, payments, trigger)
                    }
                    val xlsxFile = excelExportManager.generateFullBackupExcel(
                        store = store,
                        products = products,
                        customers = customers,
                        invoices = invoices,
                        expenses = expenses,
                        payments = payments,
                        triggerEvent = trigger,
                        embeddedBackupJson = json
                    )
                    backupManager.saveFileToDocumentUri(uri, xlsxFile).getOrThrow()
                }
                res.onSuccess {
                    backupSettingsStore.markLastBackup(BackupChannel.GDRIVE, System.currentTimeMillis())
                    logBackup(BackupChannel.GDRIVE, BackupStatus.SUCCESS, "تصدير Excel", "تم تصدير النسخة الاحتياطية Excel (.xlsx) بنجاح")
                    emitMsg("تم حفظ ملف النسخة الاحتياطية Excel (.xlsx) بنجاح.")
                }.onFailure { err ->
                    logBackup(BackupChannel.GDRIVE, BackupStatus.FAILED, "تصدير Excel", "فشل تصدير Excel", err.message.orEmpty())
                    emitMsg("فشل تصدير Excel: ${err.message}", true)
                }
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    fun restoreFromUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val readRes = backupManager.readBackupPayloadFromUri(uri)
            readRes.onSuccess { content ->
                val restoreRes = repository?.restoreFromBackupJson(content, effectiveWorkspaceUid)
                    ?: checkNotNull(localStore).restoreFromBackupJson(content)
                restoreRes.onSuccess { count ->
                    emitMsg("تمت استعادة $count سجل من النسخة الاحتياطية بنجاح.")
                }.onFailure { err ->
                    emitMsg("فشل الاستعادة: ${friendlyError(err)}", true)
                }
            }.onFailure { err ->
                emitMsg("تعذر قراءة الملف: ${err.message}", true)
            }
            _isBusy.value = false
        }
    }

    fun runFullBackupNow() {
        viewModelScope.launch {
            emitMsg("جاري تجهيز وحفظ ملفات PDF و Excel لكل القنوات...")
            triggerAutoBackup("نسخ احتياطي يدوي شامل", forceAll = true)
        }
    }

    fun testTelegramConnection() {
        viewModelScope.launch {
            val prefs = backupSettingsStore.getCurrent()
            if (!prefs.isTelegramConfigured) {
                emitMsg("يرجى إدخال Bot Token و Chat ID أولاً.", true)
                return@launch
            }
            _isBackingUp.value = true
            val text = "✅ تم ربط بوت تيليجرام بنجاح مع تطبيق *${currentStore().storeName}*!\nستصلك نسخ احتياطية بصيغة PDF و Excel تلقائياً بعد كل عملية."
            val res = backupManager.sendTelegramMessage(prefs.telegramBotToken, prefs.telegramChatId, text)
            _isBackingUp.value = false
            res.onSuccess {
                backupSettingsStore.markLastBackup(BackupChannel.TELEGRAM, System.currentTimeMillis())
                logBackup(BackupChannel.TELEGRAM, BackupStatus.SUCCESS, "اختبار اتصال", "تم إرسال رسالة الاختبار بنجاح")
                emitMsg("تم إرسال رسالة اختبار إلى تيليجرام بنجاح!")
            }.onFailure { err ->
                logBackup(BackupChannel.TELEGRAM, BackupStatus.FAILED, "اختبار اتصال", "فشل الإرسال", err.message.orEmpty())
                emitMsg("فشل الاتصال بتيليجرام: ${err.message}", true)
            }
        }
    }

    fun loadLatestTelegramBackups(limit: Int = 20) {
        viewModelScope.launch {
            val prefs = backupSettingsStore.getCurrent()
            val savedSent = backupSettingsStore.decodeTelegramSentBackups(prefs.telegramSentBackupsJson)
            if (prefs.telegramBotToken.isBlank()) {
                _telegramBackups.value = savedSent
                _telegramBackupsError.value = null
                _isLoadingTelegramBackups.value = false
                return@launch
            }
            if (savedSent.isNotEmpty()) {
                _telegramBackups.value = savedSent.take(limit)
            }
            _isLoadingTelegramBackups.value = true
            _telegramBackupsError.value = null
            val res = backupManager.listTelegramRecentDocuments(
                botToken = prefs.telegramBotToken,
                chatId = prefs.telegramChatId,
                limit = limit
            )
            res.onSuccess { incoming ->
                val merged = (incoming + savedSent)
                    .distinctBy { it.fileId }
                    .sortedWith(
                        compareByDescending<TelegramBackupEntry> { it.dateMillis }
                            .thenBy {
                                when (it.fileName.substringAfterLast('.', "").lowercase()) {
                                    "json" -> 0
                                    "xlsx" -> 1
                                    "pdf" -> 2
                                    else -> 3
                                }
                            }
                    )
                    .take(limit.coerceIn(1, 50))
                _telegramBackups.value = merged
                _telegramBackupsError.value = null
            }.onFailure { err ->
                if (savedSent.isNotEmpty()) {
                    _telegramBackups.value = savedSent.take(limit)
                    _telegramBackupsError.value = null
                } else {
                    _telegramBackups.value = emptyList()
                    _telegramBackupsError.value = err.message ?: "تعذر جلب الملفات من بوت تيليجرام."
                }
            }
            _isLoadingTelegramBackups.value = false
        }
    }

    fun restoreFromTelegramBackup(entry: TelegramBackupEntry) {
        viewModelScope.launch {
            val prefs = backupSettingsStore.getCurrent()
            if (prefs.telegramBotToken.isBlank()) {
                emitMsg("يرجى إدخال Bot Token في إعدادات تيليجرام أولاً.", true)
                return@launch
            }
            _isBusy.value = true
            val readRes = backupManager.downloadTelegramDocument(
                botToken = prefs.telegramBotToken,
                fileId = entry.fileId,
                fileNameHint = entry.fileName
            )
            readRes.onSuccess { content ->
                val restoreRes = repository?.restoreFromBackupJson(content, effectiveWorkspaceUid)
                    ?: checkNotNull(localStore).restoreFromBackupJson(content)
                restoreRes.onSuccess { count ->
                    logBackup(BackupChannel.TELEGRAM, BackupStatus.SUCCESS, "استعادة من تيليجرام", "تمت استعادة $count سجل من ${entry.fileName}")
                    emitMsg("تمت استعادة $count سجل من نسخة تيليجرام (${entry.fileName}) بنجاح.")
                }.onFailure { err ->
                    logBackup(BackupChannel.TELEGRAM, BackupStatus.FAILED, "استعادة من تيليجرام", "فشل الاستعادة", err.message.orEmpty())
                    emitMsg("فشل الاستعادة من تيليجرام: ${friendlyError(err)}", true)
                }
            }.onFailure { err ->
                emitMsg("تعذر قراءة الملف من تيليجرام: ${err.message}", true)
            }
            _isBusy.value = false
        }
    }

    fun openTelegramApp() {
        val ok = backupManager.launchTelegramApp()
        if (!ok) {
            emitMsg("تطبيق تيليجرام غير مثبت على هذا الجهاز.", true)
        }
    }

    fun openWhatsappApp() {
        viewModelScope.launch {
            val prefs = backupSettingsStore.getCurrent()
            val ok = backupManager.launchWhatsappApp(prefs.whatsappBackupPhone)
            if (!ok) {
                emitMsg("تطبيق واتساب غير مثبت على هذا الجهاز.", true)
            }
        }
    }

    fun printInvoicePdf(activityContext: Context, invoice: Invoice) {
        viewModelScope.launch {
            _isBackingUp.value = true
            val res = runCatching { pdfExportManager.generateInvoicePdf(invoice, currentStore()) }
            _isBackingUp.value = false
            res.onSuccess { pdfFile ->
                val ok = pdfExportManager.printPdfFile(activityContext, pdfFile, "فاتورة_${invoice.invoiceNumber}")
                if (!ok) emitMsg("تعذر فتح خدمة الطباعة على هذا الجهاز.", true)
            }.onFailure { err ->
                emitMsg("فشل إنشاء ملف PDF: ${err.message}", true)
            }
        }
    }

    fun shareInvoiceOnWhatsapp(invoice: Invoice) {
        viewModelScope.launch {
            _isBackingUp.value = true
            val store = currentStore()
            val customers = currentCustomers()
            val prefs = backupSettingsStore.getCurrent()
            val text = withContext(Dispatchers.Default) {
                buildInvoiceReceiptText(invoice, store)
            }
            val pdfFile = runCatching { pdfExportManager.generateInvoicePdf(invoice, store) }.getOrNull()
            _isBackingUp.value = false
            val customerPhone = customers.firstOrNull { it.id == invoice.customerId }?.phone.orEmpty()
            val targetPhone = customerPhone.ifBlank { prefs.whatsappBackupPhone }
            val ok = backupManager.launchWhatsappShare(targetPhone, text, pdfFile)
            if (ok) {
                backupSettingsStore.markLastBackup(BackupChannel.WHATSAPP, System.currentTimeMillis())
                logBackup(
                    BackupChannel.WHATSAPP,
                    BackupStatus.TRIGGERED,
                    "مشاركة فاتورة PDF ${invoice.invoiceNumber}",
                    "تم تجهيز وإرسال الفاتورة بصيغة PDF عبر واتساب"
                )
            } else {
                emitMsg("تعذر فتح واتساب على هذا الجهاز.", true)
            }
        }
    }

    fun shareFullBackupOnWhatsapp(format: BackupFileFormat = BackupFileFormat.BOTH) {
        viewModelScope.launch {
            _isBackingUp.value = true
            try {
                val prefs = backupSettingsStore.getCurrent()
                val stamp = formatFileStamp()
                val store = currentStore()
                val products = currentProducts()
                val customers = currentCustomers()
                val invoices = currentInvoices()
                val expenses = currentExpenses()
                val payments = currentPayments()
                val trigger = "نسخة احتياطية عبر واتساب"
                val (summary, embeddedJson) = withContext(Dispatchers.Default) {
                    val sum = buildFullSummaryText(
                        store = store,
                        productsCount = products.size,
                        customersCount = customers.size,
                        invoices = invoices,
                        expenses = expenses,
                        triggerEvent = "نسخة احتياطية PDF / Excel عبر واتساب"
                    )
                    val json = backupManager.buildBackupJson(store, products, customers, invoices, expenses, payments, trigger)
                    sum to json
                }
                val files = mutableListOf<File>()
                if (format == BackupFileFormat.PDF || format == BackupFileFormat.BOTH) {
                    runCatching {
                        pdfExportManager.generateFullBackupPdf(
                            store = store,
                            products = products,
                            customers = customers,
                            invoices = invoices,
                            expenses = expenses,
                            payments = payments,
                            triggerEvent = trigger,
                            fileName = "cashier_backup_$stamp.pdf",
                            embeddedBackupJson = embeddedJson
                        )
                    }.getOrNull()?.let { files.add(it) }
                }
                if (format == BackupFileFormat.EXCEL || format == BackupFileFormat.BOTH) {
                    runCatching {
                        excelExportManager.generateFullBackupExcel(
                            store = store,
                            products = products,
                            customers = customers,
                            invoices = invoices,
                            expenses = expenses,
                            payments = payments,
                            triggerEvent = trigger,
                            fileName = "cashier_backup_$stamp.xlsx",
                            embeddedBackupJson = embeddedJson
                        )
                    }.getOrNull()?.let { files.add(it) }
                }
                val ok = backupManager.launchWhatsappShareMultiple(prefs.whatsappBackupPhone, summary, files)
                if (ok) {
                    backupSettingsStore.markLastBackup(BackupChannel.WHATSAPP, System.currentTimeMillis())
                    val label = when (format) {
                        BackupFileFormat.PDF -> "ملف PDF"
                        BackupFileFormat.EXCEL -> "ملف Excel (.xlsx)"
                        BackupFileFormat.BOTH -> "ملفي PDF و Excel (.xlsx)"
                    }
                    logBackup(
                        BackupChannel.WHATSAPP,
                        BackupStatus.TRIGGERED,
                        "نسخ واتساب",
                        "تم تجهيز $label ومشاركته عبر واتساب"
                    )
                } else {
                    emitMsg("تعذر فتح واتساب.", true)
                }
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    fun printCustomerStatementPdf(activityContext: Context, customer: Customer) {
        viewModelScope.launch {
            _isBackingUp.value = true
            val res = runCatching {
                pdfExportManager.generateCustomerStatementPdf(
                    customer = customer,
                    allInvoices = currentInvoices(),
                    allPayments = currentPayments(),
                    store = currentStore()
                )
            }
            _isBackingUp.value = false
            res.onSuccess { pdfFile ->
                val ok = pdfExportManager.printPdfFile(activityContext, pdfFile, "كشف_حساب_${customer.name}")
                if (!ok) emitMsg("تعذر فتح خدمة الطباعة على هذا الجهاز.", true)
            }.onFailure { err ->
                emitMsg("فشل إنشاء كشف الحساب PDF: ${err.message}", true)
            }
        }
    }

    fun shareCustomerStatementOnWhatsapp(customer: Customer) {
        viewModelScope.launch {
            _isBackingUp.value = true
            val pdfFile = runCatching {
                pdfExportManager.generateCustomerStatementPdf(
                    customer = customer,
                    allInvoices = currentInvoices(),
                    allPayments = currentPayments(),
                    store = currentStore()
                )
            }.getOrNull()
            _isBackingUp.value = false
            val text = buildCustomerStatementText(customer, currentStore()) +
                "\n📎 مرفق كشف الحساب التفصيلي بصيغة PDF شامل جميع الفواتير والأوزان والدفعات."
            if (pdfFile != null) {
                val ok = backupManager.launchWhatsappShare(customer.phone, text, pdfFile)
                if (ok) {
                    logBackup(
                        BackupChannel.WHATSAPP,
                        BackupStatus.TRIGGERED,
                        "كشف حساب PDF: ${customer.name}",
                        "تم إرسال كشف الحساب التفصيلي PDF لصاحب الحساب"
                    )
                } else {
                    emitMsg("تعذر فتح واتساب.", true)
                }
            } else {
                emitMsg("تعذر إنشاء ملف كشف الحساب PDF.", true)
            }
        }
    }

    fun sendPaymentReminderOnWhatsapp(info: CustomerOverdueInfo) {
        viewModelScope.launch {
            val message = buildPaymentReminderWhatsappMessage(currentStore(), info)
            val ok = backupManager.launchWhatsappShare(info.customer.phone, message, null)
            if (ok) {
                logBackup(
                    BackupChannel.WHATSAPP,
                    BackupStatus.TRIGGERED,
                    "تذكير سداد: ${info.customer.name}",
                    "تم تجهيز رسالة تذكير سداد بمبلغ ${info.customer.debtBalance}"
                )
            } else {
                emitMsg("تعذر فتح واتساب على هذا الجهاز.", true)
            }
        }
    }

    fun sendCustomerStatementToTelegram(customer: Customer) {
        viewModelScope.launch {
            val prefs = backupSettingsStore.getCurrent()
            if (!prefs.isTelegramConfigured) {
                emitMsg("فعّل تيليجرام وأدخل Token و Chat ID من شاشة النسخ الاحتياطي.", true)
                return@launch
            }
            _isBackingUp.value = true
            val pdfFile = runCatching {
                pdfExportManager.generateCustomerStatementPdf(
                    customer = customer,
                    allInvoices = currentInvoices(),
                    allPayments = currentPayments(),
                    store = currentStore()
                )
            }.getOrNull()
            if (pdfFile == null) {
                _isBackingUp.value = false
                emitMsg("تعذر إنشاء ملف كشف الحساب PDF.", true)
                return@launch
            }
            val caption = buildCustomerStatementText(customer, currentStore())
            val res = backupManager.sendTelegramDocument(prefs.telegramBotToken, prefs.telegramChatId, pdfFile, caption)
            _isBackingUp.value = false
            res.onSuccess {
                logBackup(BackupChannel.TELEGRAM, BackupStatus.SUCCESS, "كشف حساب PDF", customer.name)
                emitMsg("تم إرسال كشف حساب ${customer.name} PDF إلى تيليجرام بنجاح.")
            }.onFailure { err ->
                logBackup(BackupChannel.TELEGRAM, BackupStatus.FAILED, "كشف حساب PDF", "فشل الإرسال", err.message.orEmpty())
                emitMsg("فشل الإرسال: ${err.message}", true)
            }
        }
    }

    fun printReportPdf(
        activityContext: Context,
        periodLabel: String,
        invoices: List<Invoice>,
        expenses: List<Expense>
    ) {
        viewModelScope.launch {
            _isBackingUp.value = true
            val res = runCatching {
                pdfExportManager.generateReportPdf(currentStore(), periodLabel, invoices, expenses)
            }
            _isBackingUp.value = false
            res.onSuccess { pdfFile ->
                val ok = pdfExportManager.printPdfFile(activityContext, pdfFile, "تقرير_$periodLabel")
                if (!ok) emitMsg("تعذر فتح خدمة الطباعة على هذا الجهاز.", true)
            }.onFailure { err ->
                emitMsg("فشل إنشاء التقرير PDF: ${err.message}", true)
            }
        }
    }

    fun printInventoryPdf(activityContext: Context) {
        viewModelScope.launch {
            _isBackingUp.value = true
            val res = runCatching {
                pdfExportManager.generateInventoryPdf(currentStore(), currentProducts())
            }
            _isBackingUp.value = false
            res.onSuccess { pdfFile ->
                val ok = pdfExportManager.printPdfFile(activityContext, pdfFile, "جرد_المخزون")
                if (!ok) emitMsg("تعذر فتح خدمة الطباعة على هذا الجهاز.", true)
            }.onFailure { err ->
                emitMsg("فشل إنشاء ملف الجرد PDF: ${err.message}", true)
            }
        }
    }

    fun printFullBackupPdf(activityContext: Context) {
        viewModelScope.launch {
            _isBackingUp.value = true
            val res = runCatching {
                pdfExportManager.generateFullBackupPdf(
                    store = currentStore(),
                    products = currentProducts(),
                    customers = currentCustomers(),
                    invoices = currentInvoices(),
                    expenses = currentExpenses(),
                    payments = currentPayments(),
                    triggerEvent = "طباعة نسخة احتياطية كاملة"
                )
            }
            _isBackingUp.value = false
            res.onSuccess { pdfFile ->
                val ok = pdfExportManager.printPdfFile(activityContext, pdfFile, "نسخة_كاشير_بلس")
                if (!ok) emitMsg("تعذر فتح خدمة الطباعة على هذا الجهاز.", true)
            }.onFailure { err ->
                emitMsg("فشل إنشاء ملف PDF: ${err.message}", true)
            }
        }
    }

    fun sendInvoiceToTelegram(invoice: Invoice) {
        viewModelScope.launch {
            val prefs = backupSettingsStore.getCurrent()
            if (!prefs.isTelegramConfigured) {
                emitMsg("فعّل تيليجرام وأدخل Token و Chat ID من شاشة النسخ الاحتياطي.", true)
                return@launch
            }
            _isBackingUp.value = true
            try {
                val store = currentStore()
                val text = withContext(Dispatchers.Default) { buildInvoiceReceiptText(invoice, store) }
                val pdfFile = runCatching { pdfExportManager.generateInvoicePdf(invoice, store) }.getOrNull()
                val res = if (pdfFile != null) {
                    backupManager.sendTelegramDocument(prefs.telegramBotToken, prefs.telegramChatId, pdfFile, text)
                } else {
                    backupManager.sendTelegramMessage(prefs.telegramBotToken, prefs.telegramChatId, text)
                }
                res.onSuccess {
                    logBackup(BackupChannel.TELEGRAM, BackupStatus.SUCCESS, "إرسال فاتورة PDF", "فاتورة ${invoice.invoiceNumber}")
                    emitMsg("تم إرسال الفاتورة PDF إلى تيليجرام بنجاح.")
                }.onFailure { err ->
                    logBackup(BackupChannel.TELEGRAM, BackupStatus.FAILED, "إرسال فاتورة PDF", "فشل الإرسال", err.message.orEmpty())
                    emitMsg("فشل الإرسال: ${err.message}", true)
                }
            } finally {
                _isBackingUp.value = false
            }
        }
    }

    private suspend fun buildCurrentJsonAsync(triggerEvent: String, extraInvoice: Invoice? = null): String {
        val store = currentStore()
        val products = currentProducts()
        val customers = currentCustomers()
        val invoices = currentInvoices().let { list ->
            if (extraInvoice != null && list.none { it.id == extraInvoice.id }) {
                listOf(extraInvoice) + list
            } else list
        }
        val expenses = currentExpenses()
        val payments = currentPayments()
        return withContext(Dispatchers.Default) {
            backupManager.buildBackupJson(
                store = store,
                products = products,
                customers = customers,
                invoices = invoices,
                expenses = expenses,
                payments = payments,
                triggerEvent = triggerEvent
            )
        }
    }

    private fun triggerAutoBackup(
        triggerEvent: String,
        messageOverride: String? = null,
        extraInvoice: Invoice? = null,
        forceAll: Boolean = false
    ) {
        viewModelScope.launch {
            backupMutex.withLock {
                _isBackingUp.value = true
                try {
                    val prefs = backupSettingsStore.getCurrent()
                    val stamp = formatFileStamp()
                    val store = currentStore()
                    val products = currentProducts()
                    val customers = currentCustomers()
                    val expenses = currentExpenses()
                    val payments = currentPayments()
                    val invoicesSnapshot = currentInvoices().let { list ->
                        if (extraInvoice != null && list.none { it.id == extraInvoice.id }) {
                            listOf(extraInvoice) + list
                        } else list
                    }

                    // 1. Serialize JSON & summary off the main thread
                    val (summaryText, json) = withContext(Dispatchers.Default) {
                        val sum = messageOverride ?: if (extraInvoice != null) {
                            buildInvoiceReceiptText(extraInvoice, store)
                        } else {
                            buildFullSummaryText(
                                store = store,
                                productsCount = products.size,
                                customersCount = customers.size,
                                invoices = invoicesSnapshot,
                                expenses = expenses,
                                triggerEvent = triggerEvent
                            )
                        }
                        val payloadJson = backupManager.buildBackupJson(
                            store = store,
                            products = products,
                            customers = customers,
                            invoices = invoicesSnapshot,
                            expenses = expenses,
                            payments = payments,
                            triggerEvent = triggerEvent
                        )
                        sum to payloadJson
                    }

                    val generateFiles = prefs.localIncludePdfExcel ||
                        prefs.driveAutoEnabled ||
                        (prefs.telegramAutoEnabled && prefs.telegramSendDocument) ||
                        forceAll

                    val jsonFile = runCatching {
                        backupManager.writeLocalBackupFile("cashier_restore_$stamp.json", json)
                    }.getOrNull()

                    val pdfBackupFile = if (generateFiles) {
                        runCatching {
                            pdfExportManager.generateFullBackupPdf(
                                store = store,
                                products = products,
                                customers = customers,
                                invoices = invoicesSnapshot,
                                expenses = expenses,
                                payments = payments,
                                triggerEvent = triggerEvent,
                                fileName = "cashier_backup_$stamp.pdf",
                                embeddedBackupJson = json
                            )
                        }.getOrNull()
                    } else null

                    val excelBackupFile = if (generateFiles) {
                        runCatching {
                            excelExportManager.generateFullBackupExcel(
                                store = store,
                                products = products,
                                customers = customers,
                                invoices = invoicesSnapshot,
                                expenses = expenses,
                                payments = payments,
                                triggerEvent = triggerEvent,
                                fileName = "cashier_backup_$stamp.xlsx",
                                embeddedBackupJson = json
                            )
                        }.getOrNull()
                    } else null

                    val receiptPdfFile = if (extraInvoice != null) {
                        runCatching {
                            pdfExportManager.generateInvoicePdf(extraInvoice, store)
                        }.getOrNull()
                    } else null

            val driveFiles = buildList {
                jsonFile?.let { add(it) }
                pdfBackupFile?.let { add(it) }
                excelBackupFile?.let { add(it) }
                receiptPdfFile?.let { add(it) }
            }

            // 2. Auto Local Backup (durable snapshot in filesDir + optional SAF device folder)
            if (prefs.localAutoEnabled || forceAll) {
                val localExtras = if (prefs.localIncludePdfExcel || forceAll) {
                    listOfNotNull(pdfBackupFile, excelBackupFile, receiptPdfFile)
                } else {
                    emptyList()
                }
                val localRes = backupManager.saveAutoLocalBackup(
                    stamp = stamp,
                    jsonContent = json,
                    extraFiles = localExtras,
                    customFolderUri = prefs.localFolderUri
                )
                localRes.onSuccess {
                    backupSettingsStore.markLastBackup(BackupChannel.LOCAL, System.currentTimeMillis())
                    _localBackups.value = backupManager.listLocalAutoBackups()
                }
            }

            // 3. Log Cloud sync when online
            val isOnline = networkSyncMonitor.isOnline.value
            if (!isLocalMode) {
                logBackup(
                    channel = BackupChannel.CLOUD,
                    status = if (isOnline) BackupStatus.SUCCESS else BackupStatus.TRIGGERED,
                    triggerEvent = triggerEvent,
                    summary = if (isOnline) "تمت المزامنة السحابية الفورية" else "محفوظ أوفلاين وسيتم المزامنة عند توفر الإنترنت"
                )
            }

            // 4. Google Drive Auto-Backup (direct Google Drive account when connected, otherwise SAF folder)
            if (prefs.driveAutoEnabled || forceAll) {
                if (prefs.isDriveCloudConfigured && isOnline) {
                    val token = backupManager.tryGetDriveAccessToken()
                    if (!token.isNullOrBlank()) {
                        val folderId = prefs.driveCloudFolderId.ifBlank {
                            backupManager.ensureDriveCloudFolder(token).getOrNull().orEmpty().also { newId ->
                                if (newId.isNotBlank()) {
                                    backupSettingsStore.update { it.copy(driveCloudFolderId = newId) }
                                }
                            }
                        }
                        if (folderId.isNotBlank()) {
                            val res = backupManager.uploadFilesToGoogleDrive(
                                accessToken = token,
                                folderId = folderId,
                                files = if (driveFiles.isNotEmpty()) driveFiles else listOfNotNull(jsonFile)
                            )
                            if (res.status == BackupStatus.SUCCESS) {
                                backupSettingsStore.markLastBackup(BackupChannel.GDRIVE, System.currentTimeMillis())
                            }
                            logBackup(res.channel, res.status, triggerEvent, res.summary, res.errorMessage)
                        }
                    } else if (forceAll) {
                        logBackup(
                            BackupChannel.GDRIVE,
                            BackupStatus.FAILED,
                            triggerEvent,
                            "انتهت صلاحية إذن قوقل درايف — اضغط ربط الحساب مجدداً"
                        )
                    }
                } else if (prefs.isDriveFolderConfigured) {
                    val res = backupManager.backupFilesToDriveTreeUri(
                        treeUriString = prefs.driveFolderUri,
                        files = if (driveFiles.isNotEmpty()) driveFiles else listOfNotNull(jsonFile)
                    )
                    if (res.status == BackupStatus.SUCCESS) {
                        backupSettingsStore.markLastBackup(BackupChannel.GDRIVE, System.currentTimeMillis())
                    }
                    logBackup(res.channel, res.status, triggerEvent, res.summary, res.errorMessage)
                }
            }

            // 5. Network-dependent channels (Telegram & WhatsApp Cloud) only when online
            if (isOnline) {
                if ((prefs.telegramAutoEnabled || forceAll) && prefs.isTelegramConfigured) {
                    if (prefs.telegramSendDocument && (pdfBackupFile != null || excelBackupFile != null)) {
                        var okCount = 0
                        var lastErr = ""
                        val docsToSend = listOfNotNull(receiptPdfFile, pdfBackupFile, excelBackupFile)
                        for (doc in docsToSend) {
                            val tgDocRes = backupManager.sendTelegramDocument(
                                botToken = prefs.telegramBotToken,
                                chatId = prefs.telegramChatId,
                                file = doc,
                                caption = if (doc == docsToSend.first()) summaryText else "ملف نسخة احتياطية: ${doc.name}"
                            )
                            tgDocRes.onSuccess { entry ->
                                okCount++
                                val isFullBackupDoc = !doc.name.startsWith("invoice_") && !doc.name.startsWith("receipt_")
                                if (entry != null && isFullBackupDoc) {
                                    backupSettingsStore.recordTelegramSentBackup(entry)
                                }
                            }.onFailure { lastErr = it.message.orEmpty() }
                        }
                        if (okCount > 0) {
                            backupSettingsStore.markLastBackup(BackupChannel.TELEGRAM, System.currentTimeMillis())
                            logBackup(
                                BackupChannel.TELEGRAM,
                                BackupStatus.SUCCESS,
                                triggerEvent,
                                "تم إرسال $okCount ملف (PDF / Excel) إلى تيليجرام"
                            )
                        } else {
                            logBackup(
                                BackupChannel.TELEGRAM,
                                BackupStatus.FAILED,
                                triggerEvent,
                                "تعذر الإرسال إلى تيليجرام",
                                lastErr
                            )
                        }
                    } else {
                        val tgResult = backupManager.sendTelegramMessage(
                            botToken = prefs.telegramBotToken,
                            chatId = prefs.telegramChatId,
                            message = summaryText
                        )
                        tgResult.onSuccess {
                            backupSettingsStore.markLastBackup(BackupChannel.TELEGRAM, System.currentTimeMillis())
                            logBackup(
                                BackupChannel.TELEGRAM,
                                BackupStatus.SUCCESS,
                                triggerEvent,
                                "تم إرسال الملخص إلى تيليجرام"
                            )
                        }.onFailure { err ->
                            logBackup(
                                BackupChannel.TELEGRAM,
                                BackupStatus.FAILED,
                                triggerEvent,
                                "تعذر الإرسال إلى تيليجرام",
                                err.message.orEmpty()
                            )
                        }
                    }
                }

                if (prefs.isWhatsappCloudConfigured) {
                    val waRes = backupManager.sendWhatsappCloudText(
                        phoneNumberId = prefs.whatsappPhoneNumberId,
                        accessToken = prefs.whatsappCloudAccessToken,
                        recipientPhone = prefs.whatsappBackupPhone,
                        message = summaryText
                    )
                    waRes.onSuccess {
                        backupSettingsStore.markLastBackup(BackupChannel.WHATSAPP, System.currentTimeMillis())
                        logBackup(
                            BackupChannel.WHATSAPP,
                            BackupStatus.SUCCESS,
                            triggerEvent,
                            "تم إرسال النسخة تلقائياً عبر WhatsApp Cloud API"
                        )
                    }.onFailure { err ->
                        logBackup(
                            BackupChannel.WHATSAPP,
                            BackupStatus.FAILED,
                            triggerEvent,
                            "فشل إرسال WhatsApp Cloud API",
                            err.message.orEmpty()
                        )
                    }
                }
            }
                } finally {
                    _isBackingUp.value = false
                }
            }
        }
    }

    private fun emitMsg(text: String, isError: Boolean = false) {
        _events.tryEmit(AppBannerEvent.Message(text, isError))
    }

    override fun onCleared() {
        super.onCleared()
        networkSyncMonitor.unregister()
    }

    companion object {
        const val MAX_CASHIER_WINDOWS = 4
        private const val TAG = "CashierVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
