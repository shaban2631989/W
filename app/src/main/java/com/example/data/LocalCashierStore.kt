package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

/**
 * Device-local JSON-backed store used when the user taps "Skip & Continue"
 * on the sign-in screen. Allows full offline POS usage without issuing any
 * unauthenticated Firestore requests.
 */
class LocalCashierStore(private val context: Context) {

    private val file = File(context.applicationContext.filesDir, "local_cashier_data.json")
    private val mutex = Mutex()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _settings = MutableStateFlow(StoreSettings())
    val settings: StateFlow<StoreSettings> = _settings.asStateFlow()

    private val _products = MutableStateFlow<List<PoultryProduct>>(emptyList())
    val products: StateFlow<List<PoultryProduct>> = _products.asStateFlow()

    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers: StateFlow<List<Customer>> = _customers.asStateFlow()

    private val _invoices = MutableStateFlow<List<Invoice>>(emptyList())
    val invoices: StateFlow<List<Invoice>> = _invoices.asStateFlow()

    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _payments = MutableStateFlow<List<CustomerPayment>>(emptyList())
    val payments: StateFlow<List<CustomerPayment>> = _payments.asStateFlow()

    private val _backupLogs = MutableStateFlow<List<BackupLog>>(emptyList())
    val backupLogs: StateFlow<List<BackupLog>> = _backupLogs.asStateFlow()

    init {
        ioScope.launch {
            mutex.withLock {
                loadFromDiskSync()
            }
        }
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(20)
    private fun nowTs(): Timestamp = Timestamp(Date())

    private fun loadFromDiskSync() {
        if (!file.exists()) return
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))

            root.optJSONObject("store")?.let { s ->
                _settings.value = StoreSettings(
                    id = "store",
                    storeName = s.optString("storeName", "كاشير بلس للدواجن"),
                    phone = s.optString("phone", ""),
                    currency = s.optString("currency", "ج.م"),
                    defaultCrateWeightKg = s.optDouble("defaultCrateWeightKg", 5.5),
                    createdAt = tsFromMs(s.optLong("createdAtMs", 0L)),
                    updatedAt = tsFromMs(s.optLong("updatedAtMs", 0L))
                )
            }

            root.optJSONArray("products")?.let { arr ->
                val list = mutableListOf<PoultryProduct>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        PoultryProduct(
                            id = o.optString("id", newId()),
                            name = o.optString("name"),
                            category = o.optString("category", PoultryCategory.OTHER.name),
                            retailPricePerKg = o.optDouble("retailPricePerKg", 0.0),
                            wholesalePricePerKg = o.optDouble("wholesalePricePerKg", 0.0),
                            costPerKg = o.optDouble("costPerKg", 0.0),
                            stockBirds = o.optLong("stockBirds", 0L),
                            stockKg = o.optDouble("stockKg", 0.0),
                            lowStockBirds = o.optLong("lowStockBirds", 10L),
                            notes = o.optString("notes", ""),
                            createdAt = tsFromMs(o.optLong("createdAtMs", 0L)),
                            updatedAt = tsFromMs(o.optLong("updatedAtMs", 0L))
                        )
                    )
                }
                _products.value = list.sortedBy { it.name }
            }

            root.optJSONArray("customers")?.let { arr ->
                val list = mutableListOf<Customer>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        Customer(
                            id = o.optString("id", newId()),
                            name = o.optString("name"),
                            phone = o.optString("phone", ""),
                            customerType = CustomerType.fromRaw(o.optString("customerType")).name,
                            debtBalance = o.optDouble("debtBalance", 0.0),
                            totalPurchases = o.optDouble("totalPurchases", 0.0),
                            notes = o.optString("notes", ""),
                            createdAt = tsFromMs(o.optLong("createdAtMs", 0L)),
                            updatedAt = tsFromMs(o.optLong("updatedAtMs", 0L))
                        )
                    )
                }
                _customers.value = list.sortedByDescending { it.debtBalance }
            }

            root.optJSONArray("invoices")?.let { arr ->
                val list = mutableListOf<Invoice>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val itemsArr = o.optJSONArray("items") ?: JSONArray()
                    val items = mutableListOf<InvoiceLineItem>()
                    for (j in 0 until itemsArr.length()) {
                        val io = itemsArr.getJSONObject(j)
                        items.add(
                            InvoiceLineItem(
                                productId = io.optString("productId"),
                                productName = io.optString("productName"),
                                birdCount = io.optLong("birdCount", 0L),
                                crateCount = io.optLong("crateCount", 0L),
                                tarePerCrateKg = io.optDouble("tarePerCrateKg", 0.0),
                                grossWeightKg = io.optDouble("grossWeightKg", 0.0),
                                tareWeightKg = io.optDouble("tareWeightKg", 0.0),
                                netWeightKg = io.optDouble("netWeightKg", 0.0),
                                pricePerKg = io.optDouble("pricePerKg", 0.0),
                                costPerKg = io.optDouble("costPerKg", 0.0),
                                lineTotal = io.optDouble("lineTotal", 0.0)
                            )
                        )
                    }
                    list.add(
                        Invoice(
                            id = o.optString("id", newId()),
                            invoiceNumber = o.optString("invoiceNumber"),
                            invoiceKind = InvoiceKind.fromRaw(o.optString("invoiceKind")).name,
                            saleType = o.optString("saleType", SaleType.RETAIL.name),
                            customerId = o.optString("customerId", ""),
                            customerName = o.optString("customerName", "عميل نقدي"),
                            paymentMethod = o.optString("paymentMethod", PaymentMethod.CASH.name),
                            status = o.optString("status", InvoiceStatus.COMPLETED.name),
                            items = items,
                            totalBirds = o.optLong("totalBirds", 0L),
                            totalGrossKg = o.optDouble("totalGrossKg", 0.0),
                            totalTareKg = o.optDouble("totalTareKg", 0.0),
                            totalNetKg = o.optDouble("totalNetKg", 0.0),
                            subtotal = o.optDouble("subtotal", 0.0),
                            discount = o.optDouble("discount", 0.0),
                            totalAmount = o.optDouble("totalAmount", 0.0),
                            paidAmount = o.optDouble("paidAmount", 0.0),
                            remainingAmount = o.optDouble("remainingAmount", 0.0),
                            previousDebt = o.optDouble("previousDebt", 0.0),
                            oldDebtPaid = o.optDouble("oldDebtPaid", 0.0),
                            estimatedCost = o.optDouble("estimatedCost", 0.0),
                            sellerUid = o.optString("sellerUid", ""),
                            sellerName = o.optString("sellerName", ""),
                            notes = o.optString("notes", ""),
                            createdAt = tsFromMs(o.optLong("createdAtMs", 0L)),
                            updatedAt = tsFromMs(o.optLong("updatedAtMs", 0L))
                        )
                    )
                }
                _invoices.value = list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

            root.optJSONArray("expenses")?.let { arr ->
                val list = mutableListOf<Expense>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        Expense(
                            id = o.optString("id", newId()),
                            title = o.optString("title"),
                            category = o.optString("category", ExpenseCategory.OTHER.name),
                            amount = o.optDouble("amount", 0.0),
                            mortalityBirds = o.optLong("mortalityBirds", 0L),
                            mortalityKg = o.optDouble("mortalityKg", 0.0),
                            sellerUid = o.optString("sellerUid", ""),
                            sellerName = o.optString("sellerName", ""),
                            notes = o.optString("notes", ""),
                            createdAt = tsFromMs(o.optLong("createdAtMs", 0L)),
                            updatedAt = tsFromMs(o.optLong("updatedAtMs", 0L))
                        )
                    )
                }
                _expenses.value = list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

            root.optJSONArray("payments")?.let { arr ->
                val list = mutableListOf<CustomerPayment>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        CustomerPayment(
                            id = o.optString("id", newId()),
                            customerId = o.optString("customerId"),
                            customerName = o.optString("customerName"),
                            amount = o.optDouble("amount", 0.0),
                            paymentMethod = o.optString("paymentMethod", PaymentMethod.CASH.name),
                            paymentKind = PaymentKind.fromRaw(o.optString("paymentKind")).name,
                            sellerUid = o.optString("sellerUid", ""),
                            sellerName = o.optString("sellerName", ""),
                            notes = o.optString("notes", ""),
                            createdAt = tsFromMs(o.optLong("createdAtMs", 0L))
                        )
                    )
                }
                _payments.value = list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

            root.optJSONArray("backupLogs")?.let { arr ->
                val list = mutableListOf<BackupLog>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        BackupLog(
                            id = o.optString("id", newId()),
                            channel = o.optString("channel", BackupChannel.GDRIVE.name),
                            status = o.optString("status", BackupStatus.SUCCESS.name),
                            triggerEvent = o.optString("triggerEvent"),
                            summary = o.optString("summary"),
                            errorMessage = o.optString("errorMessage", ""),
                            createdAt = tsFromMs(o.optLong("createdAtMs", 0L))
                        )
                    )
                }
                _backupLogs.value = list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
        }
    }

    private fun tsFromMs(ms: Long): Timestamp? = if (ms > 0L) Timestamp(Date(ms)) else null
    private fun Timestamp?.toMs(): Long = this?.toDate()?.time ?: System.currentTimeMillis()

    private suspend fun persist() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val root = JSONObject()
            val s = _settings.value
            root.put("store", JSONObject().apply {
                put("storeName", s.storeName)
                put("phone", s.phone)
                put("currency", s.currency)
                put("defaultCrateWeightKg", s.defaultCrateWeightKg)
                put("createdAtMs", s.createdAt.toMs())
                put("updatedAtMs", s.updatedAt.toMs())
            })
            root.put("products", JSONArray().apply {
                _products.value.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("category", p.category)
                        put("retailPricePerKg", p.retailPricePerKg)
                        put("wholesalePricePerKg", p.wholesalePricePerKg)
                        put("costPerKg", p.costPerKg)
                        put("stockBirds", p.stockBirds)
                        put("stockKg", p.stockKg)
                        put("lowStockBirds", p.lowStockBirds)
                        put("notes", p.notes)
                        put("createdAtMs", p.createdAt.toMs())
                        put("updatedAtMs", p.updatedAt.toMs())
                    })
                }
            })
            root.put("customers", JSONArray().apply {
                _customers.value.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("customerType", c.customerType)
                        put("debtBalance", c.debtBalance)
                        put("totalPurchases", c.totalPurchases)
                        put("notes", c.notes)
                        put("createdAtMs", c.createdAt.toMs())
                        put("updatedAtMs", c.updatedAt.toMs())
                    })
                }
            })
            root.put("invoices", JSONArray().apply {
                _invoices.value.forEach { inv ->
                    put(JSONObject().apply {
                        put("id", inv.id)
                        put("invoiceNumber", inv.invoiceNumber)
                        put("invoiceKind", inv.invoiceKind)
                        put("saleType", inv.saleType)
                        put("customerId", inv.customerId)
                        put("customerName", inv.customerName)
                        put("paymentMethod", inv.paymentMethod)
                        put("status", inv.status)
                        put("totalBirds", inv.totalBirds)
                        put("totalGrossKg", inv.totalGrossKg)
                        put("totalTareKg", inv.totalTareKg)
                        put("totalNetKg", inv.totalNetKg)
                        put("subtotal", inv.subtotal)
                        put("discount", inv.discount)
                        put("totalAmount", inv.totalAmount)
                        put("paidAmount", inv.paidAmount)
                        put("remainingAmount", inv.remainingAmount)
                        put("previousDebt", inv.previousDebt)
                        put("oldDebtPaid", inv.oldDebtPaid)
                        put("estimatedCost", inv.estimatedCost)
                        put("sellerUid", inv.sellerUid)
                        put("sellerName", inv.sellerName)
                        put("notes", inv.notes)
                        put("createdAtMs", inv.createdAt.toMs())
                        put("updatedAtMs", inv.updatedAt.toMs())
                        put("items", JSONArray().apply {
                            inv.items.forEach { itObj ->
                                put(JSONObject().apply {
                                    put("productId", itObj.productId)
                                    put("productName", itObj.productName)
                                    put("birdCount", itObj.birdCount)
                                    put("crateCount", itObj.crateCount)
                                    put("tarePerCrateKg", itObj.tarePerCrateKg)
                                    put("grossWeightKg", itObj.grossWeightKg)
                                    put("tareWeightKg", itObj.tareWeightKg)
                                    put("netWeightKg", itObj.netWeightKg)
                                    put("pricePerKg", itObj.pricePerKg)
                                    put("costPerKg", itObj.costPerKg)
                                    put("lineTotal", itObj.lineTotal)
                                })
                            }
                        })
                    })
                }
            })
            root.put("expenses", JSONArray().apply {
                _expenses.value.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("title", e.title)
                        put("category", e.category)
                        put("amount", e.amount)
                        put("mortalityBirds", e.mortalityBirds)
                        put("mortalityKg", e.mortalityKg)
                        put("sellerUid", e.sellerUid)
                        put("sellerName", e.sellerName)
                        put("notes", e.notes)
                        put("createdAtMs", e.createdAt.toMs())
                        put("updatedAtMs", e.updatedAt.toMs())
                    })
                }
            })
            root.put("payments", JSONArray().apply {
                _payments.value.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("customerId", p.customerId)
                        put("customerName", p.customerName)
                        put("amount", p.amount)
                        put("paymentMethod", p.paymentMethod)
                        put("paymentKind", p.paymentKind)
                        put("sellerUid", p.sellerUid)
                        put("sellerName", p.sellerName)
                        put("notes", p.notes)
                        put("createdAtMs", p.createdAt.toMs())
                    })
                }
            })
            root.put("backupLogs", JSONArray().apply {
                _backupLogs.value.take(80).forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("channel", l.channel)
                        put("status", l.status)
                        put("triggerEvent", l.triggerEvent)
                        put("summary", l.summary)
                        put("errorMessage", l.errorMessage)
                        put("createdAtMs", l.createdAt.toMs())
                    })
                }
            })
            file.writeText(root.toString(), Charsets.UTF_8)
        }
    }

    suspend fun saveSettings(settings: StoreSettings): Result<Unit> {
        val name = settings.storeName.trim().take(80)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("يرجى إدخال اسم المحل."))
        val now = nowTs()
        _settings.value = settings.copy(
            storeName = name,
            phone = settings.phone.trim().take(30),
            currency = settings.currency.trim().take(10).ifEmpty { "ج.م" },
            defaultCrateWeightKg = roundWeight(settings.defaultCrateWeightKg.coerceIn(0.0, 50.0)),
            createdAt = _settings.value.createdAt ?: now,
            updatedAt = now
        )
        persist()
        return Result.success(Unit)
    }

    suspend fun saveProduct(product: PoultryProduct): Result<String> {
        val name = product.name.trim().take(80)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("يرجى إدخال اسم الصنف."))
        val now = nowTs()
        val id = product.id.ifBlank { newId() }
        val clean = product.copy(
            id = id,
            name = name,
            category = PoultryCategory.fromRaw(product.category).name,
            retailPricePerKg = roundMoney(product.retailPricePerKg.coerceIn(0.0, 100000.0)),
            wholesalePricePerKg = roundMoney(product.wholesalePricePerKg.coerceIn(0.0, 100000.0)),
            costPerKg = roundMoney(product.costPerKg.coerceIn(0.0, 100000.0)),
            stockBirds = product.stockBirds.coerceIn(0L, 1_000_000L),
            stockKg = roundWeight(product.stockKg.coerceIn(0.0, 10_000_000.0)),
            lowStockBirds = product.lowStockBirds.coerceIn(0L, 1_000_000L),
            notes = product.notes.trim().take(200),
            createdAt = product.createdAt ?: now,
            updatedAt = now
        )
        val mutable = _products.value.toMutableList()
        val idx = mutable.indexOfFirst { it.id == id }
        if (idx >= 0) mutable[idx] = clean else mutable.add(clean)
        _products.value = mutable.sortedBy { it.name }
        persist()
        return Result.success(id)
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        _products.value = _products.value.filterNot { it.id == productId }
        persist()
        return Result.success(Unit)
    }

    suspend fun bulkUpdatePrices(updates: List<PoultryProduct>): Result<Unit> {
        val now = nowTs()
        val map = updates.associateBy { it.id }
        _products.value = _products.value.map { p ->
            val u = map[p.id] ?: return@map p
            p.copy(
                retailPricePerKg = roundMoney(u.retailPricePerKg.coerceIn(0.0, 100000.0)),
                wholesalePricePerKg = roundMoney(u.wholesalePricePerKg.coerceIn(0.0, 100000.0)),
                costPerKg = roundMoney(u.costPerKg.coerceIn(0.0, 100000.0)),
                updatedAt = now
            )
        }
        persist()
        return Result.success(Unit)
    }

    suspend fun addStarterProducts(): Result<Unit> {
        val now = nowTs()
        val starters = listOf(
            PoultryProduct(id = newId(), name = "فراخ بيضاء", category = PoultryCategory.WHITE.name, retailPricePerKg = 92.0, wholesalePricePerKg = 84.0, costPerKg = 79.0, stockBirds = 120, stockKg = 264.0, lowStockBirds = 20, createdAt = now, updatedAt = now),
            PoultryProduct(id = newId(), name = "فراخ ساسو", category = PoultryCategory.SASSO.name, retailPricePerKg = 112.0, wholesalePricePerKg = 104.0, costPerKg = 96.0, stockBirds = 60, stockKg = 120.0, lowStockBirds = 15, createdAt = now, updatedAt = now),
            PoultryProduct(id = newId(), name = "فراخ بلدي", category = PoultryCategory.BALADI.name, retailPricePerKg = 128.0, wholesalePricePerKg = 118.0, costPerKg = 108.0, stockBirds = 45, stockKg = 76.5, lowStockBirds = 10, createdAt = now, updatedAt = now),
            PoultryProduct(id = newId(), name = "أمهات بيضاء", category = PoultryCategory.MOTHERS.name, retailPricePerKg = 76.0, wholesalePricePerKg = 68.0, costPerKg = 62.0, stockBirds = 35, stockKg = 122.5, lowStockBirds = 10, createdAt = now, updatedAt = now),
            PoultryProduct(id = newId(), name = "بط مسكوفي", category = PoultryCategory.DUCK.name, retailPricePerKg = 135.0, wholesalePricePerKg = 122.0, costPerKg = 112.0, stockBirds = 20, stockKg = 74.0, lowStockBirds = 6, createdAt = now, updatedAt = now),
            PoultryProduct(id = newId(), name = "كتاكيت بلدي", category = PoultryCategory.CHICKS.name, retailPricePerKg = 45.0, wholesalePricePerKg = 38.0, costPerKg = 32.0, stockBirds = 80, stockKg = 24.0, lowStockBirds = 20, createdAt = now, updatedAt = now)
        )
        _products.value = (_products.value + starters).sortedBy { it.name }
        persist()
        return Result.success(Unit)
    }

    suspend fun recordIncomingShipment(
        product: PoultryProduct,
        addedBirds: Long,
        addedKg: Double,
        newCostPerKg: Double
    ): Result<Unit> {
        val now = nowTs()
        _products.value = _products.value.map { p ->
            if (p.id != product.id) p
            else p.copy(
                stockBirds = (p.stockBirds + addedBirds.coerceAtLeast(0L)).coerceAtMost(1_000_000L),
                stockKg = roundWeight((p.stockKg + addedKg.coerceAtLeast(0.0)).coerceAtMost(10_000_000.0)),
                costPerKg = roundMoney(newCostPerKg.coerceIn(0.0, 100000.0)),
                updatedAt = now
            )
        }
        persist()
        return Result.success(Unit)
    }

    suspend fun recordMortality(
        product: PoultryProduct,
        deadBirds: Long,
        deadKg: Double,
        notes: String
    ): Result<Unit> {
        val now = nowTs()
        _products.value = _products.value.map { p ->
            if (p.id != product.id) p
            else p.copy(
                stockBirds = (p.stockBirds - deadBirds.coerceAtLeast(0L)).coerceAtLeast(0L),
                stockKg = roundWeight((p.stockKg - deadKg.coerceAtLeast(0.0)).coerceAtLeast(0.0)),
                updatedAt = now
            )
        }
        val loss = roundMoney(deadKg.coerceAtLeast(0.0) * product.costPerKg)
        _expenses.value = listOf(
            Expense(
                id = newId(),
                title = "نافق: ${product.name}",
                category = ExpenseCategory.MORTALITY.name,
                amount = loss,
                mortalityBirds = deadBirds.coerceAtLeast(0L),
                mortalityKg = roundWeight(deadKg.coerceAtLeast(0.0)),
                notes = notes.trim().take(300),
                createdAt = now,
                updatedAt = now
            )
        ) + _expenses.value
        persist()
        return Result.success(Unit)
    }

    suspend fun saveCustomer(customer: Customer): Result<String> {
        val name = customer.name.trim().take(80)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("يرجى إدخال اسم العميل أو التاجر أو المورد."))
        val now = nowTs()
        val id = customer.id.ifBlank { newId() }
        val existing = _customers.value.firstOrNull { it.id == id }
        val clean = customer.copy(
            id = id,
            name = name,
            phone = customer.phone.trim().take(30),
            customerType = CustomerType.fromRaw(customer.customerType).name,
            debtBalance = roundMoney(
                (existing?.debtBalance ?: customer.debtBalance).coerceIn(-100_000_000.0, 100_000_000.0)
            ),
            totalPurchases = roundMoney(
                (existing?.totalPurchases ?: customer.totalPurchases).coerceAtLeast(0.0)
            ),
            notes = customer.notes.trim().take(300),
            createdAt = existing?.createdAt ?: customer.createdAt ?: now,
            updatedAt = now
        )
        val mutable = _customers.value.toMutableList()
        val idx = mutable.indexOfFirst { it.id == id }
        if (idx >= 0) mutable[idx] = clean else mutable.add(clean)
        _customers.value = mutable.sortedByDescending { it.debtBalance }
        persist()
        return Result.success(id)
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> {
        _customers.value = _customers.value.filterNot { it.id == customerId }
        persist()
        return Result.success(Unit)
    }

    suspend fun deleteCustomersBatch(customerIds: List<String>): Result<Int> {
        val idSet = customerIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        if (idSet.isEmpty()) return Result.success(0)
        val before = _customers.value.size
        _customers.value = _customers.value.filterNot { it.id in idSet }
        persist()
        return Result.success(before - _customers.value.size)
    }

    suspend fun mergeDuplicateCustomers(primary: Customer, duplicates: List<Customer>): Result<Int> {
        val validDups = duplicates.filter { it.id.isNotBlank() && it.id != primary.id }.distinctBy { it.id }
        if (primary.id.isBlank() || validDups.isEmpty()) {
            return Result.failure(IllegalArgumentException("يرجى اختيار حساب أساسي وحساب مكرر واحد على الأقل."))
        }
        val dupIds = validDups.map { it.id }.toSet()
        val livePrimary = _customers.value.firstOrNull { it.id == primary.id } ?: primary
        val liveDups = _customers.value.filter { it.id in dupIds }
        if (liveDups.isEmpty()) return Result.success(0)

        val mergedDebt = roundMoney(
            (livePrimary.debtBalance + liveDups.sumOf { it.debtBalance })
                .coerceIn(-100_000_000.0, 100_000_000.0)
        )
        val mergedPurchases = roundMoney(
            (livePrimary.totalPurchases + liveDups.sumOf { it.totalPurchases })
                .coerceIn(0.0, 100_000_000.0)
        )
        val mergedPhone = livePrimary.phone.trim()
            .ifBlank { liveDups.firstNotNullOfOrNull { d -> d.phone.trim().takeIf { it.isNotBlank() } }.orEmpty() }
            .take(30)
        val extraNotes = liveDups.mapNotNull { d -> d.notes.trim().takeIf { it.isNotBlank() } }.distinct()
        val dupNames = liveDups.joinToString("، ") { it.name.trim() }
        val mergedNotes = buildString {
            if (livePrimary.notes.isNotBlank()) append(livePrimary.notes.trim())
            if (extraNotes.isNotEmpty()) {
                if (isNotEmpty()) append(" | ")
                append(extraNotes.joinToString(" | "))
            }
            if (isNotEmpty()) append(" | ")
            append("دمج (${liveDups.size}): $dupNames")
        }.take(300)

        val updatedPrimary = livePrimary.copy(
            phone = mergedPhone,
            debtBalance = mergedDebt,
            totalPurchases = mergedPurchases,
            notes = mergedNotes,
            updatedAt = nowTs()
        )
        _customers.value = _customers.value
            .filterNot { it.id in dupIds }
            .map { if (it.id == livePrimary.id) updatedPrimary else it }
            .sortedByDescending { it.debtBalance }

        // Also relink invoices and payments locally so full history stays attached to the kept account
        _invoices.value = _invoices.value.map { inv ->
            if (inv.customerId in dupIds) {
                inv.copy(customerId = updatedPrimary.id, customerName = updatedPrimary.name)
            } else inv
        }
        _payments.value = _payments.value.map { pay ->
            if (pay.customerId in dupIds) {
                pay.copy(customerId = updatedPrimary.id, customerName = updatedPrimary.name)
            } else pay
        }
        persist()
        return Result.success(liveDups.size)
    }

    suspend fun recordCustomerPayment(
        customer: Customer,
        amount: Double,
        method: PaymentMethod,
        notes: String,
        paymentKind: PaymentKind = if (customer.typeEnum() == CustomerType.SUPPLIER || customer.debtBalance < 0.0) {
            PaymentKind.SUPPLIER_PAYOUT
        } else {
            PaymentKind.COLLECTION
        },
        sellerName: String = ""
    ): Result<Unit> {
        val safeAmount = roundMoney(amount)
        if (safeAmount <= 0.0) return Result.failure(IllegalArgumentException("أدخل مبلغاً أكبر من صفر."))
        val now = nowTs()
        val delta = if (paymentKind == PaymentKind.SUPPLIER_PAYOUT) safeAmount else -safeAmount
        _customers.value = _customers.value.map { c ->
            if (c.id != customer.id) c
            else c.copy(
                debtBalance = roundMoney((c.debtBalance + delta).coerceIn(-100_000_000.0, 100_000_000.0)),
                updatedAt = now
            )
        }.sortedByDescending { it.debtBalance }
        _payments.value = listOf(
            CustomerPayment(
                id = newId(),
                customerId = customer.id,
                customerName = customer.name,
                amount = safeAmount,
                paymentMethod = if (method == PaymentMethod.TRANSFER) PaymentMethod.TRANSFER.name else PaymentMethod.CASH.name,
                paymentKind = paymentKind.name,
                sellerName = sellerName.trim().take(80),
                notes = notes.trim().take(200),
                createdAt = now
            )
        ) + _payments.value
        persist()
        return Result.success(Unit)
    }

    suspend fun createInvoice(
        invoiceNumber: String,
        invoiceKind: InvoiceKind,
        saleType: SaleType,
        customer: Customer?,
        paymentMethod: PaymentMethod,
        cartItems: List<CartItem>,
        discount: Double,
        paidAmount: Double,
        notes: String,
        sellerName: String = ""
    ): Result<Invoice> {
        if (cartItems.isEmpty()) return Result.failure(IllegalArgumentException("السلة فارغة."))
        val now = nowTs()
        val cleanSellerName = sellerName.trim().take(80)
        val lineItems = cartItems.map { it.toInvoiceLineItem() }
        val subtotal = roundMoney(lineItems.sumOf { it.lineTotal })
        val safeDiscount = roundMoney(discount.coerceIn(0.0, subtotal))
        val totalAmount = roundMoney((subtotal - safeDiscount).coerceAtLeast(0.0))
        val previousDebt = roundMoney((customer?.debtBalance ?: 0.0).coerceIn(-100_000_000.0, 100_000_000.0))
        val hasCustomer = customer != null && customer.id.isNotBlank()
        val payableOldBalance = if (invoiceKind == InvoiceKind.PURCHASE) {
            roundMoney((-previousDebt).coerceAtLeast(0.0))
        } else {
            roundMoney(previousDebt.coerceAtLeast(0.0))
        }
        val maxPayable = if (hasCustomer) roundMoney(totalAmount + payableOldBalance) else totalAmount
        val safeTotalCollected = roundMoney(paidAmount.coerceIn(0.0, maxPayable))
        val safePaid = roundMoney(safeTotalCollected.coerceAtMost(totalAmount))
        val remaining = roundMoney((totalAmount - safePaid).coerceAtLeast(0.0))
        if (invoiceKind == InvoiceKind.SALE && !hasCustomer && (paymentMethod == PaymentMethod.CREDIT || remaining > 0.009)) {
            return Result.failure(IllegalArgumentException("لا يمكن استكمال فاتورة بيع أجل دون اختيار عميل حقيقي."))
        }
        val oldDebtPaid = if (hasCustomer) roundMoney((safeTotalCollected - safePaid).coerceIn(0.0, payableOldBalance)) else 0.0
        val defaultPartyName = when {
            invoiceKind == InvoiceKind.PURCHASE -> "مورد نقدي"
            saleType == SaleType.WHOLESALE -> "تاجر نقدي"
            else -> "عميل نقدي"
        }
        val customerName = customer?.name ?: defaultPartyName
        val estimatedCost = if (invoiceKind == InvoiceKind.PURCHASE) totalAmount else roundMoney(lineItems.sumOf { it.netWeightKg * it.costPerKg })

        val inv = Invoice(
            id = newId(),
            invoiceNumber = invoiceNumber,
            invoiceKind = invoiceKind.name,
            saleType = saleType.name,
            customerId = customer?.id.orEmpty(),
            customerName = customerName,
            paymentMethod = paymentMethod.name,
            status = InvoiceStatus.COMPLETED.name,
            items = lineItems,
            totalBirds = lineItems.sumOf { it.birdCount },
            totalGrossKg = roundWeight(lineItems.sumOf { it.grossWeightKg }),
            totalTareKg = roundWeight(lineItems.sumOf { it.tareWeightKg }),
            totalNetKg = roundWeight(lineItems.sumOf { it.netWeightKg }),
            subtotal = subtotal,
            discount = safeDiscount,
            totalAmount = totalAmount,
            paidAmount = safePaid,
            remainingAmount = remaining,
            previousDebt = previousDebt,
            oldDebtPaid = oldDebtPaid,
            estimatedCost = estimatedCost,
            sellerName = cleanSellerName,
            notes = notes.trim().take(300),
            createdAt = now,
            updatedAt = now
        )
        _invoices.value = listOf(inv) + _invoices.value

        // Update stock (SALE subtracts, PURCHASE adds & updates costPerKg)
        val birdsMap = lineItems.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.birdCount } }
        val kgMap = lineItems.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.netWeightKg } }
        val lastCostMap = if (invoiceKind == InvoiceKind.PURCHASE) {
            lineItems.filter { it.pricePerKg > 0.0 }.associate { it.productId to it.pricePerKg }
        } else emptyMap()
        _products.value = _products.value.map { p ->
            val b = birdsMap[p.id] ?: return@map p
            val k = kgMap[p.id] ?: 0.0
            if (invoiceKind == InvoiceKind.PURCHASE) {
                p.copy(
                    stockBirds = (p.stockBirds + b).coerceAtMost(1_000_000L),
                    stockKg = roundWeight((p.stockKg + k).coerceAtMost(10_000_000.0)),
                    costPerKg = lastCostMap[p.id]?.let { roundMoney(it) } ?: p.costPerKg,
                    updatedAt = now
                )
            } else {
                p.copy(
                    stockBirds = (p.stockBirds - b).coerceAtLeast(0L),
                    stockKg = roundWeight((p.stockKg - k).coerceAtLeast(0.0)),
                    updatedAt = now
                )
            }
        }

        // Update customer/supplier ledger
        if (hasCustomer) {
            val safeCustomer = customer!!
            val debtDelta = if (invoiceKind == InvoiceKind.PURCHASE) {
                roundMoney(oldDebtPaid - remaining)
            } else {
                roundMoney(remaining - oldDebtPaid)
            }
            _customers.value = _customers.value.map { c ->
                if (c.id != safeCustomer.id) c
                else c.copy(
                    debtBalance = roundMoney((c.debtBalance + debtDelta).coerceIn(-100_000_000.0, 100_000_000.0)),
                    totalPurchases = roundMoney(c.totalPurchases + totalAmount),
                    updatedAt = now
                )
            }.sortedByDescending { it.debtBalance }

            if (oldDebtPaid > 0.0) {
                val ledgerMethod = if (paymentMethod == PaymentMethod.TRANSFER) PaymentMethod.TRANSFER.name else PaymentMethod.CASH.name
                val payKind = if (invoiceKind == InvoiceKind.PURCHASE) PaymentKind.SUPPLIER_PAYOUT else PaymentKind.COLLECTION
                _payments.value = listOf(
                    CustomerPayment(
                        id = newId(),
                        customerId = safeCustomer.id,
                        customerName = customerName,
                        amount = oldDebtPaid,
                        paymentMethod = ledgerMethod,
                        paymentKind = payKind.name,
                        sellerName = cleanSellerName,
                        notes = "سداد من الرصيد القديم مع فاتورة $invoiceNumber".take(200),
                        createdAt = now
                    )
                ) + _payments.value
            }
        }
        persist()
        return Result.success(inv)
    }

    suspend fun voidInvoice(invoice: Invoice): Result<Unit> {
        val now = nowTs()
        val isPurchase = invoice.invoiceKindEnum() == InvoiceKind.PURCHASE
        _invoices.value = _invoices.value.map { inv ->
            if (inv.id == invoice.id) inv.copy(status = InvoiceStatus.VOIDED.name, updatedAt = now)
            else inv
        }
        val restoredBirds = invoice.items.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.birdCount } }
        val restoredKg = invoice.items.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.netWeightKg } }
        _products.value = _products.value.map { p ->
            val b = restoredBirds[p.id] ?: return@map p
            val k = restoredKg[p.id] ?: 0.0
            if (isPurchase) {
                p.copy(
                    stockBirds = (p.stockBirds - b).coerceAtLeast(0L),
                    stockKg = roundWeight((p.stockKg - k).coerceAtLeast(0.0)),
                    updatedAt = now
                )
            } else {
                p.copy(stockBirds = p.stockBirds + b, stockKg = roundWeight(p.stockKg + k), updatedAt = now)
            }
        }
        if (invoice.customerId.isNotBlank()) {
            val debtRevert = if (isPurchase) invoice.remainingAmount else -invoice.remainingAmount
            _customers.value = _customers.value.map { c ->
                if (c.id != invoice.customerId) c
                else c.copy(
                    debtBalance = roundMoney((c.debtBalance + debtRevert).coerceIn(-100_000_000.0, 100_000_000.0)),
                    totalPurchases = roundMoney((c.totalPurchases - invoice.totalAmount).coerceAtLeast(0.0)),
                    updatedAt = now
                )
            }
        }
        persist()
        return Result.success(Unit)
    }

    suspend fun updateInvoice(
        original: Invoice,
        updatedItems: List<InvoiceLineItem>,
        paymentMethod: PaymentMethod,
        discount: Double,
        paidAmount: Double,
        notes: String
    ): Result<Invoice> {
        if (original.statusEnum() != InvoiceStatus.COMPLETED) {
            return Result.failure(IllegalStateException("لا يمكن تعديل فاتورة ملغاة."))
        }
        if (updatedItems.isEmpty()) {
            return Result.failure(IllegalArgumentException("يجب أن تحتوي الفاتورة على صنف واحد على الأقل."))
        }
        val now = nowTs()
        val isPurchase = original.invoiceKindEnum() == InvoiceKind.PURCHASE
        val cleanItems = updatedItems.map { item ->
            val safeBirds = item.birdCount.coerceIn(0L, 1_000_000L)
            val safeNet = roundWeight(item.netWeightKg.coerceIn(0.0, 1_000_000.0))
            val safeTare = roundWeight(item.tareWeightKg.coerceIn(0.0, 1_000_000.0))
            val safeGross = roundWeight(maxOf(item.grossWeightKg, safeNet + safeTare).coerceIn(0.0, 1_000_000.0))
            val safePrice = roundMoney(item.pricePerKg.coerceIn(0.0, 100_000.0))
            item.copy(
                birdCount = safeBirds,
                grossWeightKg = safeGross,
                tareWeightKg = safeTare,
                netWeightKg = safeNet,
                pricePerKg = safePrice,
                lineTotal = roundMoney(safeNet * safePrice)
            )
        }

        val totalBirds = cleanItems.sumOf { it.birdCount }
        val totalGrossKg = roundWeight(cleanItems.sumOf { it.grossWeightKg })
        val totalTareKg = roundWeight(cleanItems.sumOf { it.tareWeightKg })
        val totalNetKg = roundWeight(cleanItems.sumOf { it.netWeightKg })
        val subtotal = roundMoney(cleanItems.sumOf { it.lineTotal })
        val safeDiscount = roundMoney(discount.coerceIn(0.0, subtotal))
        val totalAmount = roundMoney((subtotal - safeDiscount).coerceAtLeast(0.0))
        val safePaid = roundMoney(paidAmount.coerceIn(0.0, totalAmount))
        val remaining = roundMoney((totalAmount - safePaid).coerceAtLeast(0.0))
        if (!isPurchase && original.customerId.isBlank() && (paymentMethod == PaymentMethod.CREDIT || remaining > 0.009)) {
            return Result.failure(IllegalArgumentException("لا يمكن تحويل فاتورة بدون عميل حقيقي إلى بيع أجل."))
        }
        val estimatedCost = if (isPurchase) {
            totalAmount
        } else {
            roundMoney(cleanItems.sumOf { it.netWeightKg * it.costPerKg })
        }
        val safeNotes = notes.trim().take(300)

        val updatedInvoice = original.copy(
            paymentMethod = paymentMethod.name,
            items = cleanItems,
            totalBirds = totalBirds,
            totalGrossKg = totalGrossKg,
            totalTareKg = totalTareKg,
            totalNetKg = totalNetKg,
            subtotal = subtotal,
            discount = safeDiscount,
            totalAmount = totalAmount,
            paidAmount = safePaid,
            remainingAmount = remaining,
            estimatedCost = estimatedCost,
            notes = safeNotes,
            updatedAt = now
        )

        _invoices.value = _invoices.value.map { inv ->
            if (inv.id == original.id) updatedInvoice else inv
        }

        // Reconcile product stock deltas
        val oldBirdsByProd = original.items.filter { it.productId.isNotBlank() }
            .groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.birdCount } }
        val newBirdsByProd = cleanItems.filter { it.productId.isNotBlank() }
            .groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.birdCount } }
        val oldKgByProd = original.items.filter { it.productId.isNotBlank() }
            .groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.netWeightKg } }
        val newKgByProd = cleanItems.filter { it.productId.isNotBlank() }
            .groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.netWeightKg } }
        val sign = if (isPurchase) 1L else -1L
        _products.value = _products.value.map { p ->
            val birdsDiff = (newBirdsByProd[p.id] ?: 0L) - (oldBirdsByProd[p.id] ?: 0L)
            val kgDiff = roundWeight((newKgByProd[p.id] ?: 0.0) - (oldKgByProd[p.id] ?: 0.0))
            if (birdsDiff == 0L && kgDiff == 0.0) p
            else p.copy(
                stockBirds = (p.stockBirds + sign * birdsDiff).coerceIn(0L, 1_000_000L),
                stockKg = roundWeight((p.stockKg + sign * kgDiff).coerceIn(0.0, 10_000_000.0)),
                updatedAt = now
            )
        }

        // Reconcile customer / supplier balance & totalPurchases deltas
        if (original.customerId.isNotBlank()) {
            val remainingDelta = roundMoney(remaining - original.remainingAmount)
            val debtDelta = if (isPurchase) -remainingDelta else remainingDelta
            val totalDelta = roundMoney(totalAmount - original.totalAmount)
            if (debtDelta != 0.0 || totalDelta != 0.0) {
                _customers.value = _customers.value.map { c ->
                    if (c.id != original.customerId) c
                    else c.copy(
                        debtBalance = roundMoney((c.debtBalance + debtDelta).coerceIn(-100_000_000.0, 100_000_000.0)),
                        totalPurchases = roundMoney((c.totalPurchases + totalDelta).coerceAtLeast(0.0)),
                        updatedAt = now
                    )
                }.sortedByDescending { it.debtBalance }
            }
        }

        persist()
        return Result.success(updatedInvoice)
    }

    suspend fun clearLocalInvoicesOnly(): Result<Unit> {
        _invoices.value = emptyList()
        persist()
        return Result.success(Unit)
    }

    suspend fun addExpense(
        title: String,
        category: ExpenseCategory,
        amount: Double,
        notes: String,
        sellerName: String = ""
    ): Result<Unit> {
        val now = nowTs()
        _expenses.value = listOf(
            Expense(
                id = newId(),
                title = title.trim().take(100),
                category = category.name,
                amount = roundMoney(amount.coerceAtLeast(0.0)),
                sellerName = sellerName.trim().take(80),
                notes = notes.trim().take(300),
                createdAt = now,
                updatedAt = now
            )
        ) + _expenses.value
        persist()
        return Result.success(Unit)
    }

    suspend fun updateExpense(
        expenseId: String,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        notes: String
    ): Result<Unit> {
        val now = nowTs()
        _expenses.value = _expenses.value.map { e ->
            if (e.id != expenseId) e
            else e.copy(
                title = title.trim().take(100),
                category = category.name,
                amount = roundMoney(amount.coerceAtLeast(0.0)),
                notes = notes.trim().take(300),
                updatedAt = now
            )
        }
        persist()
        return Result.success(Unit)
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        _expenses.value = _expenses.value.filterNot { it.id == expenseId }
        persist()
        return Result.success(Unit)
    }

    suspend fun deleteLocalPayment(payment: CustomerPayment): Result<Unit> {
        val now = nowTs()
        _payments.value = _payments.value.filterNot { it.id == payment.id }
        if (payment.customerId.isNotBlank()) {
            val delta = if (payment.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT) {
                -payment.amount
            } else {
                payment.amount
            }
            _customers.value = _customers.value.map { c ->
                if (c.id != payment.customerId) c
                else c.copy(
                    debtBalance = roundMoney((c.debtBalance + delta).coerceIn(-100_000_000.0, 100_000_000.0)),
                    updatedAt = now
                )
            }.sortedByDescending { it.debtBalance }
        }
        persist()
        return Result.success(Unit)
    }

    suspend fun updateCustomerPayment(
        original: CustomerPayment,
        newAmount: Double,
        newMethod: PaymentMethod,
        newKind: PaymentKind,
        newNotes: String
    ): Result<Unit> {
        val safeAmount = roundMoney(newAmount)
        if (safeAmount <= 0.0) return Result.failure(IllegalArgumentException("أدخل مبلغاً أكبر من صفر."))
        val safeMethod = if (newMethod == PaymentMethod.TRANSFER) PaymentMethod.TRANSFER else PaymentMethod.CASH
        val now = nowTs()
        val oldDelta = if (original.paymentKindEnum() == PaymentKind.SUPPLIER_PAYOUT) original.amount else -original.amount
        val newDelta = if (newKind == PaymentKind.SUPPLIER_PAYOUT) safeAmount else -safeAmount
        val netDelta = roundMoney(newDelta - oldDelta)

        _payments.value = _payments.value.map { p ->
            if (p.id != original.id) p
            else p.copy(
                amount = safeAmount,
                paymentMethod = safeMethod.name,
                paymentKind = newKind.name,
                notes = newNotes.trim().take(250)
            )
        }
        if (original.customerId.isNotBlank() && kotlin.math.abs(netDelta) > 0.0001) {
            _customers.value = _customers.value.map { c ->
                if (c.id != original.customerId) c
                else c.copy(
                    debtBalance = roundMoney((c.debtBalance + netDelta).coerceIn(-100_000_000.0, 100_000_000.0)),
                    updatedAt = now
                )
            }.sortedByDescending { it.debtBalance }
        }
        persist()
        return Result.success(Unit)
    }

    suspend fun logBackupEvent(
        channel: BackupChannel,
        status: BackupStatus,
        triggerEvent: String,
        summary: String,
        errorMessage: String = ""
    ) {
        _backupLogs.value = (listOf(
            BackupLog(
                id = newId(),
                channel = channel.name,
                status = status.name,
                triggerEvent = triggerEvent.take(80),
                summary = summary.take(250),
                errorMessage = errorMessage.take(300),
                createdAt = nowTs()
            )
        ) + _backupLogs.value).take(80)
        persist()
    }

    suspend fun restoreFromBackupJson(jsonContent: String): Result<Int> {
        return runCatching {
            val root = JSONObject(jsonContent)
            val now = nowTs()
            var count = 0
            root.optJSONObject("store")?.let { s ->
                _settings.value = StoreSettings(
                    storeName = s.optString("storeName", "كاشير بلس للدواجن").take(80),
                    phone = s.optString("phone", "").take(30),
                    currency = s.optString("currency", "ج.م").take(10),
                    defaultCrateWeightKg = roundWeight(s.optDouble("defaultCrateWeightKg", 5.5).coerceIn(0.0, 50.0)),
                    createdAt = now,
                    updatedAt = now
                )
            }
            val prodList = _products.value.toMutableList()
            root.optJSONArray("products")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rawId = o.optString("id").trim()
                    val cleanName = o.optString("name", "صنف").trim().take(80)
                    val existingIdx = when {
                        rawId.isNotBlank() -> prodList.indexOfFirst { it.id == rawId }
                        else -> prodList.indexOfFirst { it.name.trim().equals(cleanName, ignoreCase = true) }
                    }
                    val id = if (existingIdx >= 0) prodList[existingIdx].id else rawId.ifBlank { newId() }
                    val prod = PoultryProduct(
                        id = id,
                        name = cleanName,
                        category = PoultryCategory.fromRaw(o.optString("category")).name,
                        retailPricePerKg = roundMoney(o.optDouble("retailPricePerKg", 0.0).coerceAtLeast(0.0)),
                        wholesalePricePerKg = roundMoney(o.optDouble("wholesalePricePerKg", 0.0).coerceAtLeast(0.0)),
                        costPerKg = roundMoney(o.optDouble("costPerKg", 0.0).coerceAtLeast(0.0)),
                        stockBirds = o.optLong("stockBirds", 0L).coerceAtLeast(0L),
                        stockKg = roundWeight(o.optDouble("stockKg", 0.0).coerceAtLeast(0.0)),
                        lowStockBirds = o.optLong("lowStockBirds", 10L).coerceAtLeast(0L),
                        notes = o.optString("notes", "").take(200),
                        createdAt = if (existingIdx >= 0) prodList[existingIdx].createdAt ?: now else now,
                        updatedAt = now
                    )
                    if (existingIdx >= 0) prodList[existingIdx] = prod else prodList.add(prod)
                    count++
                }
                _products.value = prodList.sortedBy { it.name }
            }
            val custList = _customers.value.toMutableList()
            root.optJSONArray("customers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rawId = o.optString("id").trim()
                    val cleanName = o.optString("name", "عميل").trim().take(80)
                    val existingIdx = when {
                        rawId.isNotBlank() -> custList.indexOfFirst { it.id == rawId }
                        else -> custList.indexOfFirst { it.name.trim().equals(cleanName, ignoreCase = true) }
                    }
                    val id = if (existingIdx >= 0) custList[existingIdx].id else rawId.ifBlank { newId() }
                    val cust = Customer(
                        id = id,
                        name = cleanName,
                        phone = o.optString("phone", "").take(30),
                        customerType = CustomerType.fromRaw(o.optString("customerType")).name,
                        debtBalance = roundMoney(o.optDouble("debtBalance", 0.0).coerceIn(-100_000_000.0, 100_000_000.0)),
                        totalPurchases = roundMoney(o.optDouble("totalPurchases", 0.0).coerceAtLeast(0.0)),
                        notes = o.optString("notes", "").take(300),
                        createdAt = if (existingIdx >= 0) custList[existingIdx].createdAt ?: now else now,
                        updatedAt = now
                    )
                    if (existingIdx >= 0) custList[existingIdx] = cust else custList.add(cust)
                    count++
                }
                _customers.value = custList.sortedByDescending { it.debtBalance }
            }
            root.optJSONArray("invoices")?.let { arr ->
                val invList = _invoices.value.toMutableList()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rawId = o.optString("id").trim()
                    val invNum = o.optString("invoiceNumber").trim().take(40)
                    if (invNum.isBlank()) continue
                    val itemsArr = o.optJSONArray("items") ?: JSONArray()
                    val items = mutableListOf<InvoiceLineItem>()
                    for (j in 0 until itemsArr.length().coerceAtMost(50)) {
                        val io = itemsArr.getJSONObject(j)
                        val pName = io.optString("productName").trim()
                        if (pName.isBlank()) continue
                        val pId = io.optString("productId").trim().ifBlank {
                            prodList.firstOrNull { it.name.trim().equals(pName, ignoreCase = true) }?.id.orEmpty()
                        }
                        items.add(
                            InvoiceLineItem(
                                productId = pId,
                                productName = pName,
                                birdCount = io.optLong("birdCount", 0L).coerceAtLeast(0L),
                                crateCount = io.optLong("crateCount", 0L).coerceAtLeast(0L),
                                tarePerCrateKg = roundWeight(io.optDouble("tarePerCrateKg", 0.0).coerceAtLeast(0.0)),
                                grossWeightKg = roundWeight(io.optDouble("grossWeightKg", 0.0).coerceAtLeast(0.0)),
                                tareWeightKg = roundWeight(io.optDouble("tareWeightKg", 0.0).coerceAtLeast(0.0)),
                                netWeightKg = roundWeight(io.optDouble("netWeightKg", 0.0).coerceAtLeast(0.0)),
                                pricePerKg = roundMoney(io.optDouble("pricePerKg", 0.0).coerceAtLeast(0.0)),
                                costPerKg = roundMoney(io.optDouble("costPerKg", 0.0).coerceAtLeast(0.0)),
                                lineTotal = roundMoney(io.optDouble("lineTotal", 0.0).coerceAtLeast(0.0))
                            )
                        )
                    }
                    if (items.isEmpty()) continue
                    val custName = o.optString("customerName", "عميل نقدي").trim().take(80)
                    val custId = o.optString("customerId").trim().ifBlank {
                        custList.firstOrNull { it.name.trim().equals(custName, ignoreCase = true) }?.id.orEmpty()
                    }
                    val existingIdx = when {
                        rawId.isNotBlank() -> invList.indexOfFirst { it.id == rawId }
                        else -> invList.indexOfFirst { it.invoiceNumber.equals(invNum, ignoreCase = true) }
                    }
                    val id = if (existingIdx >= 0) invList[existingIdx].id else rawId.ifBlank { newId() }
                    val createdTs = tsFromMs(o.optLong("createdAtMs", 0L)) ?: now
                    val inv = Invoice(
                        id = id,
                        invoiceNumber = invNum,
                        invoiceKind = InvoiceKind.fromRaw(o.optString("invoiceKind")).name,
                        saleType = SaleType.fromRaw(o.optString("saleType")).name,
                        customerId = custId,
                        customerName = custName,
                        paymentMethod = PaymentMethod.fromRaw(o.optString("paymentMethod")).name,
                        status = InvoiceStatus.fromRaw(o.optString("status")).name,
                        items = items,
                        totalBirds = o.optLong("totalBirds", 0L).coerceAtLeast(0L),
                        totalGrossKg = roundWeight(o.optDouble("totalGrossKg", 0.0).coerceAtLeast(0.0)),
                        totalTareKg = roundWeight(o.optDouble("totalTareKg", 0.0).coerceAtLeast(0.0)),
                        totalNetKg = roundWeight(o.optDouble("totalNetKg", 0.0).coerceAtLeast(0.0)),
                        subtotal = roundMoney(o.optDouble("subtotal", 0.0).coerceAtLeast(0.0)),
                        discount = roundMoney(o.optDouble("discount", 0.0).coerceAtLeast(0.0)),
                        totalAmount = roundMoney(o.optDouble("totalAmount", 0.0).coerceAtLeast(0.0)),
                        paidAmount = roundMoney(o.optDouble("paidAmount", 0.0).coerceAtLeast(0.0)),
                        remainingAmount = roundMoney(o.optDouble("remainingAmount", 0.0).coerceAtLeast(0.0)),
                        previousDebt = roundMoney(o.optDouble("previousDebt", 0.0)),
                        oldDebtPaid = roundMoney(o.optDouble("oldDebtPaid", 0.0).coerceAtLeast(0.0)),
                        estimatedCost = roundMoney(o.optDouble("estimatedCost", 0.0).coerceAtLeast(0.0)),
                        sellerUid = o.optString("sellerUid", ""),
                        sellerName = o.optString("sellerName", ""),
                        notes = o.optString("notes", "").take(300),
                        createdAt = createdTs,
                        updatedAt = now
                    )
                    if (existingIdx >= 0) invList[existingIdx] = inv else invList.add(inv)
                    count++
                }
                _invoices.value = invList.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            root.optJSONArray("expenses")?.let { arr ->
                val expList = _expenses.value.toMutableList()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rawId = o.optString("id").trim()
                    val title = o.optString("title").trim().take(100)
                    if (title.isBlank()) continue
                    val createdMs = o.optLong("createdAtMs", 0L)
                    val amount = roundMoney(o.optDouble("amount", 0.0).coerceAtLeast(0.0))
                    val existingIdx = when {
                        rawId.isNotBlank() -> expList.indexOfFirst { it.id == rawId }
                        else -> expList.indexOfFirst {
                            it.title.trim().equals(title, ignoreCase = true) &&
                                kotlin.math.abs(it.amount - amount) < 0.01 &&
                                (createdMs == 0L || kotlin.math.abs((it.createdAt?.toDate()?.time ?: 0L) - createdMs) < 120_000L)
                        }
                    }
                    val id = if (existingIdx >= 0) expList[existingIdx].id else rawId.ifBlank { newId() }
                    val exp = Expense(
                        id = id,
                        title = title,
                        category = ExpenseCategory.fromRaw(o.optString("category")).name,
                        amount = amount,
                        mortalityBirds = o.optLong("mortalityBirds", 0L).coerceAtLeast(0L),
                        mortalityKg = roundWeight(o.optDouble("mortalityKg", 0.0).coerceAtLeast(0.0)),
                        sellerUid = o.optString("sellerUid", ""),
                        sellerName = o.optString("sellerName", ""),
                        notes = o.optString("notes", "").take(300),
                        createdAt = tsFromMs(createdMs) ?: now,
                        updatedAt = now
                    )
                    if (existingIdx >= 0) expList[existingIdx] = exp else expList.add(exp)
                    count++
                }
                _expenses.value = expList.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            root.optJSONArray("payments")?.let { arr ->
                val payList = _payments.value.toMutableList()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rawId = o.optString("id").trim()
                    val custName = o.optString("customerName").trim().take(80)
                    val amount = roundMoney(o.optDouble("amount", 0.0))
                    if (custName.isBlank() || amount <= 0.0) continue
                    val createdMs = o.optLong("createdAtMs", 0L)
                    val custId = o.optString("customerId").trim().ifBlank {
                        custList.firstOrNull { it.name.trim().equals(custName, ignoreCase = true) }?.id.orEmpty()
                    }
                    val existingIdx = when {
                        rawId.isNotBlank() -> payList.indexOfFirst { it.id == rawId }
                        else -> payList.indexOfFirst {
                            it.customerName.trim().equals(custName, ignoreCase = true) &&
                                kotlin.math.abs(it.amount - amount) < 0.01 &&
                                (createdMs == 0L || kotlin.math.abs((it.createdAt?.toDate()?.time ?: 0L) - createdMs) < 120_000L)
                        }
                    }
                    val id = if (existingIdx >= 0) payList[existingIdx].id else rawId.ifBlank { newId() }
                    val pay = CustomerPayment(
                        id = id,
                        customerId = custId,
                        customerName = custName,
                        amount = amount,
                        paymentMethod = PaymentMethod.fromRaw(o.optString("paymentMethod")).let {
                            if (it == PaymentMethod.CREDIT) PaymentMethod.CASH else it
                        }.name,
                        paymentKind = PaymentKind.fromRaw(o.optString("paymentKind")).name,
                        sellerUid = o.optString("sellerUid", ""),
                        sellerName = o.optString("sellerName", ""),
                        notes = o.optString("notes", "").take(200),
                        createdAt = tsFromMs(createdMs) ?: now
                    )
                    if (existingIdx >= 0) payList[existingIdx] = pay else payList.add(pay)
                    count++
                }
                _payments.value = payList.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            persist()
            count
        }
    }
}
