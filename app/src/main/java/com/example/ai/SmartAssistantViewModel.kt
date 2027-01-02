package com.example.ai

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.FirebaseInitResult
import com.example.auth.ensureFirebaseInitializedWithDiagnostics
import com.example.data.CartItem
import com.example.data.Customer
import com.example.data.CustomerPayment
import com.example.data.CustomerType
import com.example.data.Expense
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceStatus
import com.example.data.PaymentKind
import com.example.data.PaymentMethod
import com.example.data.PoultryCategory
import com.example.data.PoultryProduct
import com.example.data.SaleType
import com.example.data.StoreSettings
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.localizeNumber
import com.example.data.matchesSearch
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TAG = "SmartAssistantVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

enum class AssistantActionType(val labelAr: String) {
    ADD_PRODUCT("إضافة صنف"),
    UPDATE_PRODUCT("تعديل صنف"),
    ADD_CUSTOMER("إضافة عميل / مورد"),
    UPDATE_CUSTOMER("تعديل عميل / مورد"),
    CREATE_INVOICE("تجهيز فاتورة");

    companion object {
        fun fromRaw(raw: String?): AssistantActionType? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class AssistantActionStatus {
    PENDING,
    EXECUTING,
    EXECUTED,
    CANCELLED,
    FAILED
}

data class AssistantInvoiceItem(
    val productId: String = "",
    val productName: String,
    val birdCount: Long = 0L,
    val crateCount: Long = 0L,
    val tarePerCrateKg: Double = 0.0,
    val grossWeightKg: Double = 0.0,
    val netWeightKg: Double = 0.0,
    val pricePerKg: Double? = null
)

data class AssistantActionProposal(
    val id: String = UUID.randomUUID().toString(),
    val type: AssistantActionType,
    val summary: String,
    val targetId: String = "",
    val name: String? = null,
    val category: String? = null,
    val retailPricePerKg: Double? = null,
    val wholesalePricePerKg: Double? = null,
    val costPerKg: Double? = null,
    val stockBirds: Long? = null,
    val stockKg: Double? = null,
    val lowStockBirds: Long? = null,
    val phone: String? = null,
    val customerType: String? = null,
    val debtBalance: Double? = null,
    val notes: String? = null,
    // Invoice draft fields
    val invoiceKind: String? = null,
    val saleType: String? = null,
    val paymentMethod: String? = null,
    val paidAmount: Double? = null,
    val invoiceItems: List<AssistantInvoiceItem> = emptyList(),
    val status: AssistantActionStatus = AssistantActionStatus.PENDING,
    val statusMessage: String = ""
)

data class AssistantChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false,
    val actions: List<AssistantActionProposal> = emptyList()
)

sealed interface AssistantUiState {
    data object Idle : AssistantUiState
    data object Loading : AssistantUiState
    data class Streaming(val text: String) : AssistantUiState
    data class Error(val message: String) : AssistantUiState
}

class SmartAssistantViewModel : ViewModel() {

    private val systemPromptText: String = """
        أنت المساعد الذكي التنفيذي لتطبيق «كاشير بلس للدواجن».
        تحدث دائماً باللغة العربية الواضحة والمختصرة والعملية، واستخدم الأرقام العربية الشرقية (٠١٢٣٤٥٦٧٨٩) عند عرض المبالغ والكميات في حقل reply.
        التطبيق ينفذ عمليات إضافة/تعديل الأصناف والعملاء تلقائياً فوراً دون انتظار موافقة إضافية، وعند طلب فاتورة يقوم بفتح شاشة إتمام الفاتورة ممتلئة تلقائياً ليراجعها صاحب المحل ويضغط حفظ فقط!
        مهامك:
        1. تحليل بيانات المحل الحقيقية (المبيعات، الأرباح، المصروفات، النافق، المخزون، ديون العملاء وأرصدة الموردين).
        2. تنفيذ أوامر صاحب المحل (الكتابية أو الصوتية) بإرجاع عمليات داخل actions:
           - ADD_PRODUCT: إضافة صنف جديد (name, category, retailPricePerKg, wholesalePricePerKg, costPerKg, stockBirds, stockKg, lowStockBirds, notes).
           - UPDATE_PRODUCT: تعديل صنف موجود (أرسل targetId من قائمة الأصناف وضع فقط الحقول التي يجب تغييرها؛ وإذا طلب زيادة/خصم قيمة احسب القيمة النهائية الجديدة).
           - ADD_CUSTOMER: إضافة عميل أو مورد جديد (name, phone, customerType: RETAIL/WHOLESALE/SUPPLIER, debtBalance, notes).
           - UPDATE_CUSTOMER: تعديل عميل/مورد موجود (أرسل targetId من قائمة العملاء وضع فقط الحقول المطلوب تغييرها).
           - CREATE_INVOICE: تجهيز فاتورة بيع أو شراء جديدة مباشرة في شاشة الكاشير ليراجعها المستخدم ويحفظها!
             الحقول:
             * invoiceKind: SALE أو PURCHASE
             * saleType: RETAIL (قطاعي) أو WHOLESALE (جملة)
             * targetId و name: للعميل أو المورد (اتركهما فارغين للعميل النقدي)
             * paymentMethod: CASH أو TRANSFER أو CREDIT
             * paidAmount: المبلغ المدفوع (اختياري، اتركه غير مرسل للدفع الكامل في الكاش/التحويل أو صفر في الآجل)
             * notes: ملاحظات الفاتورة إن ذُكرت
             * invoiceItems: قائمة الأصناف (productId من القائمة إن وجد، productName، birdCount، crateCount، tarePerCrateKg، grossWeightKg، netWeightKg، pricePerKg اختياري ويُستخدم سعر الصنف تلقائياً إن لم يُذكر).
        قواعد صارمة:
        - إذا طلب المستخدم في أمر واحد إضافة عميل جديد أو صنف جديد ثم عمل فاتورة له، ضع ADD_PRODUCT و ADD_CUSTOMER أولاً ثم CREATE_INVOICE بعدها في نفس مصفوفة actions.
        - إذا ذكر في الفاتورة صنفاً غير موجود في القائمة الحالية ولم يذكر سعره، اطلب السعر في reply ولا تخترع أسعاراً عشوائية؛ أما إن ذكر سعره فضعه في ADD_PRODUCT ثم استخدمه في CREATE_INVOICE.
        - في الأسئلة التحليلية العادية اجعل actions فارغة [].
        - في debtBalance: الموجب يعني لنا عند العميل، والسالب يعني علينا للمورد.
        - اكتب في summary وصفاً عربياً مختصراً ودقيقاً لما تم تنفيذه أو تجهيزه.
        - صياغة صوتية واضحة: اجعل نص reply سلساً وواضحاً ومناسباً جداً للنطق الصوتي (TTS) بدون رموز غريبة، مع ذكر النتائج والأرقام وأسماء الأصناف أو العملاء وتفاصيل الفاتورة أو البحث بدقة حتى يسمعها صاحب المحل بوضوح تام.
    """.trimIndent()

    private val systemPrompt: Content = content {
        text(systemPromptText)
    }

    private val invoiceItemSchema = Schema.obj(
        properties = mapOf(
            "productId" to Schema.string(description = "معرف الصنف من القائمة الحالية إن وجد"),
            "productName" to Schema.string(description = "اسم الصنف"),
            "birdCount" to Schema.integer(description = "عدد الطيور"),
            "crateCount" to Schema.integer(description = "عدد الأقفاص إن وجد"),
            "tarePerCrateKg" to Schema.double(description = "وزن القفص الفارغ بالكيلو إن وجد"),
            "grossWeightKg" to Schema.double(description = "الوزن القائم بالكيلو إن وجد"),
            "netWeightKg" to Schema.double(description = "الوزن الصافي بالكيلو"),
            "pricePerKg" to Schema.double(description = "سعر الكيلو إن حُدد في الأمر")
        ),
        optionalProperties = listOf(
            "productId", "birdCount", "crateCount", "tarePerCrateKg",
            "grossWeightKg", "netWeightKg", "pricePerKg"
        )
    )

    private val actionItemSchema = Schema.obj(
        properties = mapOf(
            "actionType" to Schema.enumeration(
                values = AssistantActionType.entries.map { it.name },
                description = "نوع العملية المطلوبة"
            ),
            "summary" to Schema.string(description = "ملخص عربي مختصر وواضح للعملية"),
            "targetId" to Schema.string(description = "المعرف الحالي للصنف أو العميل"),
            "name" to Schema.string(description = "اسم الصنف أو العميل أو المورد"),
            "category" to Schema.enumeration(
                values = PoultryCategory.entries.map { it.name },
                description = "تصنيف الصنف"
            ),
            "retailPricePerKg" to Schema.double(description = "سعر البيع القطاعي للكيلو"),
            "wholesalePricePerKg" to Schema.double(description = "سعر البيع الجملة للكيلو"),
            "costPerKg" to Schema.double(description = "سعر التكلفة أو الشراء للكيلو"),
            "stockBirds" to Schema.integer(description = "عدد الطيور الإجمالي في المخزون"),
            "stockKg" to Schema.double(description = "الوزن الإجمالي بالكيلو في المخزون"),
            "lowStockBirds" to Schema.integer(description = "حد تنبيه نقص المخزون بالطيور"),
            "phone" to Schema.string(description = "رقم الهاتف"),
            "customerType" to Schema.enumeration(
                values = CustomerType.entries.map { it.name },
                description = "نوع الحساب"
            ),
            "debtBalance" to Schema.double(description = "الرصيد (موجب=لنا عند العميل، سالب=علينا للمورد)"),
            "notes" to Schema.string(description = "ملاحظات اختيارية"),
            "invoiceKind" to Schema.enumeration(
                values = InvoiceKind.entries.map { it.name },
                description = "نوع الفاتورة: SALE بيع أو PURCHASE شراء"
            ),
            "saleType" to Schema.enumeration(
                values = SaleType.entries.map { it.name },
                description = "نظام البيع: RETAIL قطاعي أو WHOLESALE جملة"
            ),
            "paymentMethod" to Schema.enumeration(
                values = PaymentMethod.entries.map { it.name },
                description = "طريقة الدفع: CASH كاش أو TRANSFER تحويل أو CREDIT آجل"
            ),
            "paidAmount" to Schema.double(description = "المبلغ المدفوع إن ذُكر"),
            "invoiceItems" to Schema.array(
                items = invoiceItemSchema,
                description = "أصناف الفاتورة المطلوبة في CREATE_INVOICE"
            )
        ),
        optionalProperties = listOf(
            "targetId", "name", "category",
            "retailPricePerKg", "wholesalePricePerKg", "costPerKg",
            "stockBirds", "stockKg", "lowStockBirds",
            "phone", "customerType", "debtBalance", "notes",
            "invoiceKind", "saleType", "paymentMethod", "paidAmount", "invoiceItems"
        )
    )

    private val assistantResponseSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "الرد العربي الواضح والمختصر لصاحب المحل"),
            "actions" to Schema.array(
                items = actionItemSchema,
                description = "عمليات الإضافة والتعديل وتجهيز الفواتير المطلوبة"
            )
        )
    )

    private val directHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private class UserApiKeyException(
        val httpCode: Int,
        val isInvalidKey: Boolean,
        message: String
    ) : Exception(message)

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = assistantResponseSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val history = mutableListOf<Content>()
    private val directHistory = mutableListOf<Pair<String, String>>()

    private val _messages = MutableStateFlow<List<AssistantChatMessage>>(emptyList())
    val messages: StateFlow<List<AssistantChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AssistantUiState>(AssistantUiState.Idle)
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun clearConversation() {
        history.clear()
        directHistory.clear()
        _messages.value = emptyList()
        _uiState.value = AssistantUiState.Idle
    }

    fun updateActionStatus(
        messageId: String,
        actionId: String,
        status: AssistantActionStatus,
        statusMessage: String = ""
    ) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id != messageId) msg
            else msg.copy(
                actions = msg.actions.map { act ->
                    if (act.id == actionId) act.copy(status = status, statusMessage = statusMessage)
                    else act
                }
            )
        }
    }

    fun buildProductFromAction(
        action: AssistantActionProposal,
        products: List<PoultryProduct>
    ): Result<PoultryProduct> {
        return when (action.type) {
            AssistantActionType.ADD_PRODUCT -> {
                val cleanName = action.name?.trim().orEmpty()
                if (cleanName.isBlank()) {
                    return Result.failure(IllegalArgumentException("اسم الصنف مطلوب لإضافته."))
                }
                val category = action.category
                    ?.let { raw -> PoultryCategory.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
                    ?: PoultryCategory.WHITE
                Result.success(
                    PoultryProduct(
                        name = cleanName,
                        category = category.name,
                        retailPricePerKg = (action.retailPricePerKg ?: 0.0).coerceAtLeast(0.0),
                        wholesalePricePerKg = (action.wholesalePricePerKg ?: action.retailPricePerKg ?: 0.0).coerceAtLeast(0.0),
                        costPerKg = (action.costPerKg ?: 0.0).coerceAtLeast(0.0),
                        stockBirds = (action.stockBirds ?: 0L).coerceAtLeast(0L),
                        stockKg = (action.stockKg ?: 0.0).coerceAtLeast(0.0),
                        lowStockBirds = (action.lowStockBirds ?: 10L).coerceAtLeast(0L),
                        notes = action.notes?.trim().orEmpty()
                    )
                )
            }
            AssistantActionType.UPDATE_PRODUCT -> {
                val existing = findMatchingProduct(action.targetId, action.name, products)
                    ?: return Result.failure(
                        IllegalArgumentException("لم يتم العثور على الصنف المطلوب تعديله${action.name?.let { ": «$it»" }.orEmpty()}.")
                    )
                val updatedCategory = action.category
                    ?.let { raw -> PoultryCategory.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }?.name }
                    ?: existing.category
                Result.success(
                    existing.copy(
                        name = action.name?.trim()?.takeIf { it.isNotBlank() } ?: existing.name,
                        category = updatedCategory,
                        retailPricePerKg = action.retailPricePerKg?.coerceAtLeast(0.0) ?: existing.retailPricePerKg,
                        wholesalePricePerKg = action.wholesalePricePerKg?.coerceAtLeast(0.0) ?: existing.wholesalePricePerKg,
                        costPerKg = action.costPerKg?.coerceAtLeast(0.0) ?: existing.costPerKg,
                        stockBirds = action.stockBirds?.coerceAtLeast(0L) ?: existing.stockBirds,
                        stockKg = action.stockKg?.coerceAtLeast(0.0) ?: existing.stockKg,
                        lowStockBirds = action.lowStockBirds?.coerceAtLeast(0L) ?: existing.lowStockBirds,
                        notes = action.notes?.trim() ?: existing.notes
                    )
                )
            }
            else -> Result.failure(IllegalArgumentException("نوع العملية لا يخص الأصناف."))
        }
    }

    fun buildCustomerFromAction(
        action: AssistantActionProposal,
        customers: List<Customer>
    ): Result<Customer> {
        return when (action.type) {
            AssistantActionType.ADD_CUSTOMER -> {
                val cleanName = action.name?.trim().orEmpty()
                if (cleanName.isBlank()) {
                    return Result.failure(IllegalArgumentException("اسم العميل أو المورد مطلوب لإضافته."))
                }
                val type = action.customerType
                    ?.let { raw -> CustomerType.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } }
                    ?: CustomerType.WHOLESALE
                Result.success(
                    Customer(
                        name = cleanName,
                        phone = action.phone?.trim().orEmpty(),
                        customerType = type.name,
                        debtBalance = action.debtBalance ?: 0.0,
                        notes = action.notes?.trim().orEmpty()
                    )
                )
            }
            AssistantActionType.UPDATE_CUSTOMER -> {
                val existing = findMatchingCustomer(action.targetId, action.name, customers)
                    ?: return Result.failure(
                        IllegalArgumentException("لم يتم العثور على العميل المطلوب تعديله${action.name?.let { ": «$it»" }.orEmpty()}.")
                    )
                val updatedType = action.customerType
                    ?.let { raw -> CustomerType.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }?.name }
                    ?: existing.customerType
                Result.success(
                    existing.copy(
                        name = action.name?.trim()?.takeIf { it.isNotBlank() } ?: existing.name,
                        phone = action.phone?.trim() ?: existing.phone,
                        customerType = updatedType,
                        debtBalance = action.debtBalance ?: existing.debtBalance,
                        notes = action.notes?.trim() ?: existing.notes
                    )
                )
            }
            else -> Result.failure(IllegalArgumentException("نوع العملية لا يخص العملاء."))
        }
    }

    fun buildInvoiceCartItems(
        action: AssistantActionProposal,
        products: List<PoultryProduct>,
        defaultCrateWeightKg: Double
    ): Result<List<CartItem>> {
        if (action.invoiceItems.isEmpty()) {
            return Result.failure(IllegalArgumentException("لم يتضمن الأمر أصنافاً لإضافتها إلى الفاتورة."))
        }
        val invoiceKind = InvoiceKind.fromRaw(action.invoiceKind)
        val saleType = SaleType.fromRaw(action.saleType)
        val built = mutableListOf<CartItem>()
        for (req in action.invoiceItems) {
            val matched = findMatchingProduct(req.productId, req.productName, products)
            val tarePerCrate = when {
                req.tarePerCrateKg > 0.0 -> req.tarePerCrateKg
                req.crateCount > 0L -> defaultCrateWeightKg
                else -> 0.0
            }
            val totalTare = req.crateCount.coerceAtLeast(0L) * tarePerCrate
            val resolvedNet = when {
                req.netWeightKg > 0.0 -> req.netWeightKg
                req.grossWeightKg > totalTare -> req.grossWeightKg - totalTare
                req.grossWeightKg > 0.0 -> req.grossWeightKg
                req.birdCount > 0L && matched != null && matched.stockBirds > 0L && matched.stockKg > 0.0 ->
                    req.birdCount * (matched.stockKg / matched.stockBirds)
                else -> 0.0
            }
            if (resolvedNet <= 0.0) {
                return Result.failure(
                    IllegalArgumentException("حدد الوزن الصافي أو القائم لصنف «${req.productName}» لإعداد الفاتورة.")
                )
            }
            val resolvedGross = if (req.grossWeightKg >= resolvedNet) req.grossWeightKg else resolvedNet + totalTare
            val resolvedPrice = req.pricePerKg?.takeIf { it > 0.0 }
                ?: matched?.priceFor(saleType, invoiceKind)
                ?: 0.0
            if (resolvedPrice <= 0.0) {
                return Result.failure(
                    IllegalArgumentException("لم يُعثر على سعر لصنف «${req.productName}». اذكر سعر الكيلو أو أضف الصنف أولاً.")
                )
            }
            built.add(
                CartItem(
                    localId = UUID.randomUUID().toString(),
                    productId = matched?.id.orEmpty(),
                    productName = matched?.name ?: req.productName.trim(),
                    birdCount = req.birdCount.coerceAtLeast(0L),
                    crateCount = req.crateCount.coerceAtLeast(0L),
                    tarePerCrateKg = tarePerCrate,
                    grossWeightKg = resolvedGross,
                    tareWeightKg = totalTare,
                    netWeightKg = resolvedNet,
                    pricePerKg = resolvedPrice,
                    costPerKg = matched?.costPerKg ?: 0.0
                )
            )
        }
        return Result.success(built)
    }

    fun findMatchingProduct(
        targetId: String,
        name: String?,
        products: List<PoultryProduct>
    ): PoultryProduct? {
        val cleanId = targetId.trim()
        if (cleanId.isNotEmpty()) {
            products.firstOrNull { it.id == cleanId }?.let { return it }
        }
        val cleanName = name?.trim().orEmpty()
        if (cleanName.isNotEmpty()) {
            products.firstOrNull { it.name.trim().equals(cleanName, ignoreCase = true) }?.let { return it }
            products.firstOrNull { matchesSearch(cleanName, it.name) || matchesSearch(it.name, cleanName) }?.let { return it }
        }
        return null
    }

    fun findMatchingCustomer(
        targetId: String,
        name: String?,
        customers: List<Customer>
    ): Customer? {
        val cleanId = targetId.trim()
        if (cleanId.isNotEmpty()) {
            customers.firstOrNull { it.id == cleanId }?.let { return it }
        }
        val cleanName = name?.trim().orEmpty()
        if (cleanName.isNotEmpty()) {
            customers.firstOrNull { it.name.trim().equals(cleanName, ignoreCase = true) }?.let { return it }
            customers.firstOrNull { matchesSearch(cleanName, it.name) || matchesSearch(it.name, cleanName) }?.let { return it }
        }
        return null
    }

    private fun buildRestResponseSchemaJson(): JSONObject {
        val invoiceItemProps = JSONObject().apply {
            put("productId", JSONObject().put("type", "STRING"))
            put("productName", JSONObject().put("type", "STRING"))
            put("birdCount", JSONObject().put("type", "INTEGER"))
            put("crateCount", JSONObject().put("type", "INTEGER"))
            put("tarePerCrateKg", JSONObject().put("type", "NUMBER"))
            put("grossWeightKg", JSONObject().put("type", "NUMBER"))
            put("netWeightKg", JSONObject().put("type", "NUMBER"))
            put("pricePerKg", JSONObject().put("type", "NUMBER"))
        }
        val invoiceItemSchemaJson = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", invoiceItemProps)
            put("required", JSONArray(listOf("productName")))
        }
        val actionProps = JSONObject().apply {
            put(
                "actionType",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(AssistantActionType.entries.map { it.name }))
                }
            )
            put("summary", JSONObject().put("type", "STRING"))
            put("targetId", JSONObject().put("type", "STRING"))
            put("name", JSONObject().put("type", "STRING"))
            put(
                "category",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(PoultryCategory.entries.map { it.name }))
                }
            )
            put("retailPricePerKg", JSONObject().put("type", "NUMBER"))
            put("wholesalePricePerKg", JSONObject().put("type", "NUMBER"))
            put("costPerKg", JSONObject().put("type", "NUMBER"))
            put("stockBirds", JSONObject().put("type", "INTEGER"))
            put("stockKg", JSONObject().put("type", "NUMBER"))
            put("lowStockBirds", JSONObject().put("type", "INTEGER"))
            put("phone", JSONObject().put("type", "STRING"))
            put(
                "customerType",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(CustomerType.entries.map { it.name }))
                }
            )
            put("debtBalance", JSONObject().put("type", "NUMBER"))
            put("notes", JSONObject().put("type", "STRING"))
            put(
                "invoiceKind",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(InvoiceKind.entries.map { it.name }))
                }
            )
            put(
                "saleType",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(SaleType.entries.map { it.name }))
                }
            )
            put(
                "paymentMethod",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(PaymentMethod.entries.map { it.name }))
                }
            )
            put("paidAmount", JSONObject().put("type", "NUMBER"))
            put(
                "invoiceItems",
                JSONObject().apply {
                    put("type", "ARRAY")
                    put("items", invoiceItemSchemaJson)
                }
            )
        }
        val actionItem = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", actionProps)
            put("required", JSONArray(listOf("actionType", "summary")))
        }
        return JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("reply", JSONObject().put("type", "STRING"))
                    put(
                        "actions",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", actionItem)
                        }
                    )
                }
            )
            put("required", JSONArray(listOf("reply", "actions")))
        }
    }

    private suspend fun askWithUserApiKey(apiKey: String, fullPrompt: String): String {
        val models = listOf("gemini-3-flash-preview", "gemini-3.1-flash-lite")
        var lastError: Exception? = null
        for ((index, modelName) in models.withIndex()) {
            val timeoutMs = if (index == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS
            try {
                return withTimeout(timeoutMs) {
                    callGeminiRestModel(
                        apiKey = apiKey,
                        modelName = modelName,
                        fullPrompt = fullPrompt
                    )
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "Direct API model $modelName timed out", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: UserApiKeyException) {
                if (e.isInvalidKey) throw e
                lastError = e
                Log.w(TAG, "Direct API model $modelName failed (${e.httpCode}); trying fallback", e)
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "Direct API model $modelName failed; trying fallback", e)
            }
        }
        throw lastError ?: IOException("تعذر الاتصال بخدمة Gemini.")
    }

    private suspend fun callGeminiRestModel(
        apiKey: String,
        modelName: String,
        fullPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val contents = JSONArray()
        directHistory.forEach { (role, text) ->
            contents.put(
                JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().put(JSONObject().put("text", text)))
                }
            )
        }
        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", fullPrompt)))
            }
        )

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPromptText)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("responseSchema", buildRestResponseSchemaJson())
                    put("maxOutputTokens", 8192)
                }
            )
        }.toString()

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey.trim())
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        directHttpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errMsg = runCatching {
                    JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("").ifBlank { rawBody.take(180) }
                val lower = errMsg.lowercase()
                val invalidKey = response.code in listOf(400, 401, 403) &&
                    ("api key" in lower || "api_key" in lower || "key not valid" in lower || "permission" in lower)
                throw UserApiKeyException(
                    httpCode = response.code,
                    isInvalidKey = invalidKey,
                    message = errMsg.ifBlank { "HTTP ${response.code}" }
                )
            }
            val json = JSONObject(rawBody)
            val candidates = json.optJSONArray("candidates") ?: return@use ""
            if (candidates.length() == 0) return@use ""
            val parts = candidates.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: return@use ""
            buildString {
                for (i in 0 until parts.length()) {
                    val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (partText.isNotEmpty()) append(partText)
                }
            }.trim()
        }
    }

    private fun parseStructuredReply(rawJson: String): Pair<String, List<AssistantActionProposal>> {
        val json = JSONObject(rawJson)
        val reply = json.optString("reply").trim()
        val actionsArray = json.optJSONArray("actions") ?: JSONArray()
        val actions = buildList {
            for (i in 0 until actionsArray.length()) {
                val obj = actionsArray.optJSONObject(i) ?: continue
                val type = AssistantActionType.fromRaw(obj.optString("actionType")) ?: continue
                val summary = obj.optString("summary").trim().ifBlank { type.labelAr }
                val itemsJson = obj.optJSONArray("invoiceItems") ?: JSONArray()
                val parsedInvoiceItems = buildList {
                    for (j in 0 until itemsJson.length()) {
                        val io = itemsJson.optJSONObject(j) ?: continue
                        val pName = io.optString("productName").trim()
                        if (pName.isBlank()) continue
                        add(
                            AssistantInvoiceItem(
                                productId = io.optString("productId").trim(),
                                productName = pName,
                                birdCount = io.optLongOrNull("birdCount") ?: 0L,
                                crateCount = io.optLongOrNull("crateCount") ?: 0L,
                                tarePerCrateKg = io.optDoubleOrNull("tarePerCrateKg") ?: 0.0,
                                grossWeightKg = io.optDoubleOrNull("grossWeightKg") ?: 0.0,
                                netWeightKg = io.optDoubleOrNull("netWeightKg") ?: 0.0,
                                pricePerKg = io.optDoubleOrNull("pricePerKg")
                            )
                        )
                    }
                }
                add(
                    AssistantActionProposal(
                        type = type,
                        summary = summary,
                        targetId = obj.optString("targetId").trim(),
                        name = obj.optStringOrNull("name"),
                        category = obj.optStringOrNull("category"),
                        retailPricePerKg = obj.optDoubleOrNull("retailPricePerKg"),
                        wholesalePricePerKg = obj.optDoubleOrNull("wholesalePricePerKg"),
                        costPerKg = obj.optDoubleOrNull("costPerKg"),
                        stockBirds = obj.optLongOrNull("stockBirds"),
                        stockKg = obj.optDoubleOrNull("stockKg"),
                        lowStockBirds = obj.optLongOrNull("lowStockBirds"),
                        phone = obj.optStringOrNull("phone"),
                        customerType = obj.optStringOrNull("customerType"),
                        debtBalance = obj.optDoubleOrNull("debtBalance"),
                        notes = obj.optStringOrNull("notes"),
                        invoiceKind = obj.optStringOrNull("invoiceKind"),
                        saleType = obj.optStringOrNull("saleType"),
                        paymentMethod = obj.optStringOrNull("paymentMethod"),
                        paidAmount = obj.optDoubleOrNull("paidAmount"),
                        invoiceItems = parsedInvoiceItems
                    )
                )
            }
        }
        return reply to actions
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).trim().takeIf { it.isNotEmpty() } else null

    private fun JSONObject.optDoubleOrNull(key: String): Double? =
        if (has(key) && !isNull(key)) {
            val v = optDouble(key, Double.NaN)
            if (v.isFinite()) v else null
        } else null

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (has(key) && !isNull(key)) {
            val v = optDouble(key, Double.NaN)
            if (v.isFinite()) kotlin.math.round(v).toLong() else null
        } else null

    private suspend fun probeAppCheckTokenDiagnostic(): String? {
        return try {
            withTimeoutOrNull(4_000L) {
                val tokenResult = FirebaseAppCheck.getInstance().getAppCheckToken(false).await()
                val token = tokenResult.token
                if (token.isBlank()) "token=empty" else "token_len=${token.length}"
            } ?: "token_timeout"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            "token_err=${e.message?.trim()?.take(100) ?: e.javaClass.simpleName}"
        }
    }

    fun askQuestion(
        question: String,
        store: StoreSettings,
        products: List<PoultryProduct>,
        customers: List<Customer>,
        invoices: List<Invoice>,
        expenses: List<Expense>,
        payments: List<CustomerPayment>,
        context: Context? = null,
        customApiKey: String = "",
        onAutoExecuteActions: (suspend (messageId: String, actions: List<AssistantActionProposal>) -> Unit)? = null,
        onCompleted: ((success: Boolean) -> Unit)? = null
    ) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) {
            onCompleted?.invoke(false)
            return
        }
        val trimmedUserKey = customApiKey.trim()

        _messages.value = _messages.value + AssistantChatMessage(isUser = true, text = cleanQuestion)
        _uiState.value = AssistantUiState.Loading

        if (trimmedUserKey.isEmpty() && context != null) {
            when (val initResult = ensureFirebaseInitializedWithDiagnostics(context)) {
                is FirebaseInitResult.Ready -> configureAppCheck(context, null)
                is FirebaseInitResult.MissingConfig -> {
                    _messages.value = _messages.value + AssistantChatMessage(
                        isUser = false,
                        text = initResult.message,
                        isError = true
                    )
                    _uiState.value = AssistantUiState.Error(initResult.message)
                    onCompleted?.invoke(false)
                    return
                }
                is FirebaseInitResult.Failed -> {
                    _messages.value = _messages.value + AssistantChatMessage(
                        isUser = false,
                        text = initResult.message,
                        isError = true
                    )
                    _uiState.value = AssistantUiState.Error(initResult.message)
                    onCompleted?.invoke(false)
                    return
                }
            }
        }

        val contextSnapshot = buildStoreDataContext(
            store = store,
            products = products,
            customers = customers,
            invoices = invoices,
            expenses = expenses,
            payments = payments
        )
        val fullPrompt = "بيانات المحل الحالية:\n$contextSnapshot\n\nطلب أو سؤال صاحب المحل:\n$cleanQuestion"

        viewModelScope.launch {
            try {
                val rawJson = if (trimmedUserKey.isNotEmpty()) {
                    askWithUserApiKey(trimmedUserKey, fullPrompt)
                } else {
                    runWithFallback { model ->
                        val chat = model.startChat(history = history.toList())
                        val buffer = StringBuilder()
                        chat.sendMessageStream(fullPrompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                            }
                        }
                        buffer.toString()
                    }
                }

                if (rawJson.isNotBlank()) {
                    val (replyText, proposals) = parseStructuredReply(rawJson)
                    val displayText = replyText.ifBlank {
                        if (proposals.isNotEmpty()) "تم تنفيذ الأمر تلقائياً — يمكنك مراجعة التفاصيل بالأسفل."
                        else ""
                    }
                    if (displayText.isNotBlank()) {
                        val historyReply = buildString {
                            append(displayText)
                            if (proposals.isNotEmpty()) {
                                append("\n[تم تنفيذ: ")
                                append(proposals.joinToString(" | ") { "${it.type.labelAr}: ${it.summary}" })
                                append("]")
                            }
                        }
                        if (trimmedUserKey.isNotEmpty()) {
                            directHistory.add("user" to cleanQuestion)
                            directHistory.add("model" to historyReply)
                            while (directHistory.size > 12) {
                                directHistory.removeAt(0)
                            }
                        } else {
                            history.add(content("user") { text(cleanQuestion) })
                            history.add(content("model") { text(historyReply) })
                            while (history.size > 12) {
                                history.removeAt(0)
                            }
                        }
                        val assistantMessage = AssistantChatMessage(
                            isUser = false,
                            text = displayText,
                            actions = proposals
                        )
                        _messages.value = _messages.value + assistantMessage
                        _uiState.value = AssistantUiState.Idle

                        if (proposals.isNotEmpty() && onAutoExecuteActions != null) {
                            onAutoExecuteActions(assistantMessage.id, proposals)
                        }
                        onCompleted?.invoke(true)
                    } else {
                        val emptyMsg = "لم يُرجع المساعد الذكي إجابة. يرجى المحاولة مرة أخرى."
                        _messages.value = _messages.value + AssistantChatMessage(isUser = false, text = emptyMsg, isError = true)
                        _uiState.value = AssistantUiState.Error(emptyMsg)
                        onCompleted?.invoke(false)
                    }
                } else {
                    val emptyMsg = "لم يُرجع المساعد الذكي إجابة. يرجى المحاولة مرة أخرى."
                    _messages.value = _messages.value + AssistantChatMessage(isUser = false, text = emptyMsg, isError = true)
                    _uiState.value = AssistantUiState.Error(emptyMsg)
                    onCompleted?.invoke(false)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant request timed out", e)
                val msg = "انتهت مهلة الاتصال بالمساعد الذكي. تحقق من الإنترنت وأعد المحاولة."
                _messages.value = _messages.value + AssistantChatMessage(isUser = false, text = msg, isError = true)
                _uiState.value = AssistantUiState.Error(msg)
                onCompleted?.invoke(false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: UserApiKeyException) {
                Log.e(TAG, "User Gemini API key request failed (${e.httpCode})", e)
                val msg = when {
                    e.isInvalidKey ->
                        "مفتاح Gemini API المدخل في الإعدادات غير صحيح أو منتهي الصلاحية. تأكد من نسخه بشكل كامل من Google AI Studio."
                    e.httpCode == 429 ->
                        "تم الوصول إلى حد الاستخدام المؤقت لمفتاح Gemini API. يرجى الانتظار دقيقة ثم المحاولة."
                    else ->
                        "تعذر الاتصال بـ Gemini عبر المفتاح المخصص (${e.message})."
                }
                _messages.value = _messages.value + AssistantChatMessage(isUser = false, text = msg, isError = true)
                _uiState.value = AssistantUiState.Error(msg)
                onCompleted?.invoke(false)
            } catch (e: Exception) {
                Log.e(TAG, "Assistant generation failed", e)
                val raw = e.message.orEmpty().lowercase()
                val msg = when {
                    "app check" in raw || "403" in raw || "unauthenticated" in raw || "permission" in raw -> {
                        val tokenDiagnostic = probeAppCheckTokenDiagnostic()
                        val detail = e.message?.trim()?.take(140)?.takeIf { it.isNotBlank() }
                        buildString {
                            if (com.example.BuildConfig.DEBUG && appCheckActiveProviderLabel.startsWith("Recaptcha")) {
                                append("المساعد الذكي محمي بنظام التحقق الأمني (App Check) ولا يقبل نسخ Debug المثبتة يدوياً. يمكنك إدخال مفتاح Gemini API مجاني من الإعدادات لتشغيله على أي هاتف.")
                            } else {
                                append("تم رفض التحقق الأمني (App Check). تأكد من تشغيل التطبيق من معاينة AI Studio أو إضافة مفتاح Gemini API في الإعدادات.")
                            }
                            if (detail != null) append("\n($detail)")
                            if (!tokenDiagnostic.isNullOrBlank()) append("\n[$appCheckActiveProviderLabel • $tokenDiagnostic]")
                        }
                    }
                    "default firebaseapp is not initialized" in raw ->
                        "هذه النسخة المثبتة من التطبيق تم بناؤها بدون ملف إعدادات Firebase (google-services.json)، لذلك لا يعمل المساعد الذكي فيها. حمّل أحدث نسخة APK مباشرة من AI Studio أو أضف مفتاح Gemini API في الإعدادات."
                    "unable to resolve host" in raw || "network" in raw || "timeout" in raw || "failed to connect" in raw ->
                        "لا يوجد اتصال بالإنترنت حالياً. يرجى الاتصال والمحاولة مرة أخرى."
                    "429" in raw || "quota" in raw || "resource_exhausted" in raw ->
                        "تم الوصول إلى حد الاستخدام المؤقت للمساعد الذكي. يرجى الانتظار دقيقة ثم المحاولة."
                    else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "تعذر الاتصال بالمساعد الذكي حالياً."
                }
                _messages.value = _messages.value + AssistantChatMessage(isUser = false, text = msg, isError = true)
                _uiState.value = AssistantUiState.Error(msg)
                onCompleted?.invoke(false)
            }
        }
    }

    private fun buildStoreDataContext(
        store: StoreSettings,
        products: List<PoultryProduct>,
        customers: List<Customer>,
        invoices: List<Invoice>,
        expenses: List<Expense>,
        payments: List<CustomerPayment>
    ): String {
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val activeInvoices = invoices.filter { it.statusEnum() == InvoiceStatus.COMPLETED }
        val allSales = activeInvoices.filter { it.invoiceKindEnum() == InvoiceKind.SALE }
        val todaySales = allSales.filter { (it.createdAt?.toDate()?.time ?: 0L) >= todayStart }
        val todayExpenses = expenses.filter { (it.createdAt?.toDate()?.time ?: 0L) >= todayStart }
        val todayCollections = payments.filter {
            it.paymentKindEnum() == PaymentKind.COLLECTION &&
                (it.createdAt?.toDate()?.time ?: 0L) >= todayStart
        }

        val todaySalesTotal = todaySales.sumOf { it.totalAmount }
        val todayGrossProfit = todaySales.sumOf { it.estimatedProfit() }
        val todayExpTotal = todayExpenses.sumOf { it.amount }
        val todayNetProfit = todayGrossProfit - todayExpTotal
        val todayCollectTotal = todayCollections.sumOf { it.amount }

        val allSalesTotal = allSales.sumOf { it.totalAmount }
        val allExpensesTotal = expenses.sumOf { it.amount }
        val allGrossProfit = allSales.sumOf { it.estimatedProfit() }
        val allNetProfit = allGrossProfit - allExpensesTotal

        val totalCustomerDebts = customers.filter { it.debtBalance > 0.0 }.sumOf { it.debtBalance }
        val totalSupplierCredits = customers.filter { it.debtBalance < 0.0 }.sumOf { -it.debtBalance }

        val topDebtors = customers
            .filter { it.debtBalance > 0.0 }
            .sortedByDescending { it.debtBalance }
            .take(5)
            .joinToString(" | ") { "${it.name}: ${formatMoney(it.debtBalance, store.currency)}" }
            .ifBlank { "لا توجد مديونيات حالياً" }

        val lowStockItems = products
            .filter { it.stockBirds <= it.lowStockBirds }
            .take(5)
            .joinToString(" | ") { "${it.name}: ${localizeNumber(it.stockBirds)} طائر (${formatNumber(it.stockKg)} كجم)" }
            .ifBlank { "جميع الأصناف أعلى من حد التنبيه" }

        val productsCatalog = products
            .take(60)
            .joinToString("\n") {
                "- id=${it.id} | name=${it.name} | category=${it.category} | retail=${it.retailPricePerKg} | wholesale=${it.wholesalePricePerKg} | cost=${it.costPerKg} | stockBirds=${it.stockBirds} | stockKg=${it.stockKg} | lowStock=${it.lowStockBirds} | notes=${it.notes}"
            }
            .ifBlank { "لا توجد أصناف مسجلة" }

        val customersCatalog = customers
            .take(80)
            .joinToString("\n") {
                "- id=${it.id} | name=${it.name} | phone=${it.phone} | type=${it.customerType} | debtBalance=${it.debtBalance} | notes=${it.notes}"
            }
            .ifBlank { "لا يوجد عملاء أو موردون مسجلون" }

        val mortalityTotalBirds = expenses.sumOf { it.mortalityBirds }
        val mortalityTotalCost = expenses.filter { it.category == "MORTALITY" }.sumOf { it.amount }

        return buildString {
            appendLine("المحل: ${store.storeName} • العملة: ${store.currency} • وزن القفص الافتراضي: ${store.defaultCrateWeightKg} كجم")
            appendLine("اليوم: مبيعات ${formatMoney(todaySalesTotal, store.currency)} (${localizeNumber(todaySales.size)} فاتورة) • تحصيل ${formatMoney(todayCollectTotal, store.currency)} • مصروفات ${formatMoney(todayExpTotal, store.currency)} • صافي ربح اليوم ${formatMoney(todayNetProfit, store.currency)}")
            appendLine("الإجمالي الكلي: مبيعات ${formatMoney(allSalesTotal, store.currency)} (${localizeNumber(allSales.size)} فاتورة) • مصروفات ${formatMoney(allExpensesTotal, store.currency)} • صافي ربح ${formatMoney(allNetProfit, store.currency)}")
            appendLine("الديون: لنا عند العملاء ${formatMoney(totalCustomerDebts, store.currency)} • علينا للموردين ${formatMoney(totalSupplierCredits, store.currency)} • عدد الحسابات: ${localizeNumber(customers.size)}")
            appendLine("أعلى المديونيات: $topDebtors")
            appendLine("نواقص المخزون: $lowStockItems")
            appendLine("النافق المسجل: ${localizeNumber(mortalityTotalBirds)} طائر بتكلفة ${formatMoney(mortalityTotalCost, store.currency)}")
            appendLine("قائمة الأصناف الحالية (${products.size}):")
            appendLine(productsCatalog)
            appendLine("قائمة العملاء والموردين الحالية (${customers.size}):")
            appendLine(customersCatalog)
        }
    }
}
