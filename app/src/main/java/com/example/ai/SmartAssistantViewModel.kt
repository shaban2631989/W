package com.example.ai

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.FirebaseInitResult
import com.example.auth.ensureFirebaseInitializedWithDiagnostics
import com.example.data.Customer
import com.example.data.Expense
import com.example.data.Invoice
import com.example.data.InvoiceKind
import com.example.data.InvoiceStatus
import com.example.data.PaymentKind
import com.example.data.CustomerPayment
import com.example.data.PoultryProduct
import com.example.data.StoreSettings
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.localizeNumber
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

data class AssistantChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

sealed interface AssistantUiState {
    data object Idle : AssistantUiState
    data object Loading : AssistantUiState
    data class Streaming(val text: String) : AssistantUiState
    data class Error(val message: String) : AssistantUiState
}

class SmartAssistantViewModel : ViewModel() {

    private val systemPromptText: String = """
        أنت المساعد الذكي لتطبيق «كاشير بلس للدواجن».
        تحدث دائماً باللغة العربية الواضحة والمختصرة والعملية، واستخدم الأرقام العربية الشرقية (٠١٢٣٤٥٦٧٨٩) عند عرض المبالغ والكميات.
        مهمتك تحليل بيانات المحل الحقيقية (المبيعات، الأرباح، المصروفات، النافق، المخزون، ديون العملاء وأرصدة الموردين) وتقديم إجابات دقيقة وتوصيات مباشرة لصاحب المحل.
        لا تخترع أرقاماً غير موجودة في البيانات المرسلة، وإذا لم توجد بيانات كافية اذكر ذلك بوضوح.
    """.trimIndent()

    private val systemPrompt: Content = content {
        text(systemPromptText)
    }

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
        customApiKey: String = ""
    ) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return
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
                    return
                }
                is FirebaseInitResult.Failed -> {
                    _messages.value = _messages.value + AssistantChatMessage(
                        isUser = false,
                        text = initResult.message,
                        isError = true
                    )
                    _uiState.value = AssistantUiState.Error(initResult.message)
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
        val fullPrompt = "بيانات المحل الحالية:\n$contextSnapshot\n\nسؤال صاحب المحل:\n$cleanQuestion"

        viewModelScope.launch {
            try {
                val replyText = if (trimmedUserKey.isNotEmpty()) {
                    askWithUserApiKey(trimmedUserKey, fullPrompt)
                } else {
                    runWithFallback { model ->
                        val chat = model.startChat(history = history.toList())
                        val buffer = StringBuilder()
                        chat.sendMessageStream(fullPrompt).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                _uiState.value = AssistantUiState.Streaming(buffer.toString())
                            }
                        }
                        buffer.toString()
                    }
                }

                if (replyText.isNotBlank()) {
                    if (trimmedUserKey.isNotEmpty()) {
                        directHistory.add("user" to fullPrompt)
                        directHistory.add("model" to replyText)
                        while (directHistory.size > 12) {
                            directHistory.removeAt(0)
                        }
                    } else {
                        history.add(content("user") { text(fullPrompt) })
                        history.add(content("model") { text(replyText) })
                        while (history.size > 12) {
                            history.removeAt(0)
                        }
                    }
                    _messages.value = _messages.value + AssistantChatMessage(isUser = false, text = replyText)
                    _uiState.value = AssistantUiState.Idle
                } else {
                    val emptyMsg = "لم يُرجع المساعد الذكي إجابة. يرجى المحاولة مرة أخرى."
                    _messages.value = _messages.value + AssistantChatMessage(isUser = false, text = emptyMsg, isError = true)
                    _uiState.value = AssistantUiState.Error(emptyMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant request timed out", e)
                val msg = "انتهت مهلة الاتصال بالمساعد الذكي. تحقق من الإنترنت وأعد المحاولة."
                _messages.value = _messages.value + AssistantChatMessage(isUser = false, text = msg, isError = true)
                _uiState.value = AssistantUiState.Error(msg)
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

        val stockSummary = products
            .take(10)
            .joinToString(" | ") {
                "${it.name}: ${localizeNumber(it.stockBirds)} طائر / ${formatNumber(it.stockKg)} كجم (جملة ${formatNumber(it.wholesalePricePerKg)}، قطاعي ${formatNumber(it.retailPricePerKg)})"
            }
            .ifBlank { "لا توجد أصناف مسجلة" }

        val mortalityTotalBirds = expenses.sumOf { it.mortalityBirds }
        val mortalityTotalCost = expenses.filter { it.category == "MORTALITY" }.sumOf { it.amount }

        return buildString {
            appendLine("المحل: ${store.storeName} • العملة: ${store.currency}")
            appendLine("اليوم: مبيعات ${formatMoney(todaySalesTotal, store.currency)} (${localizeNumber(todaySales.size)} فاتورة) • تحصيل ${formatMoney(todayCollectTotal, store.currency)} • مصروفات ${formatMoney(todayExpTotal, store.currency)} • صافي ربح اليوم ${formatMoney(todayNetProfit, store.currency)}")
            appendLine("الإجمالي الكلي: مبيعات ${formatMoney(allSalesTotal, store.currency)} (${localizeNumber(allSales.size)} فاتورة) • مصروفات ${formatMoney(allExpensesTotal, store.currency)} • صافي ربح ${formatMoney(allNetProfit, store.currency)}")
            appendLine("الديون: لنا عند العملاء ${formatMoney(totalCustomerDebts, store.currency)} • علينا للموردين ${formatMoney(totalSupplierCredits, store.currency)} • عدد الحسابات: ${localizeNumber(customers.size)}")
            appendLine("أعلى المديونيات: $topDebtors")
            appendLine("المخزون (${localizeNumber(products.size)} صنف): $stockSummary")
            appendLine("نواقص المخزون: $lowStockItems")
            appendLine("النافق المسجل: ${localizeNumber(mortalityTotalBirds)} طائر بتكلفة ${formatMoney(mortalityTotalCost, store.currency)}")
        }
    }
}
