package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.AssistantActionProposal
import com.example.ai.AssistantActionStatus
import com.example.ai.AssistantActionType
import com.example.ai.AssistantChatMessage
import com.example.ai.AssistantUiState
import com.example.ai.applyTtsPreferences
import com.example.data.CustomerType
import com.example.data.InvoiceKind
import com.example.data.PaymentMethod
import com.example.data.PoultryCategory
import com.example.data.SaleType
import com.example.data.formatMoney
import com.example.data.formatNumber
import com.example.data.localizeNumber
import com.example.ui.theme.AmberWholesale
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.WhatsAppGreen

private val QUICK_PROMPTS = listOf(
    "اعمل فاتورة ١٠ فرخات بيضاء وزن ٢٢ كيلو كاش",
    "أضف صنف فراخ بلدي قطاعي ١٢٠ وجملة ١١٠",
    "أضف عميل جديد أحمد محمد جملة",
    "ملخص مبيعات وأرباح اليوم",
    "العملاء الأكثر مديونية"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartAssistantSheet(
    messages: List<AssistantChatMessage>,
    uiState: AssistantUiState,
    currency: String = "ج.م",
    hasCustomApiKey: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onSendQuestion: (String) -> Unit,
    onConfirmAction: (messageId: String, action: AssistantActionProposal) -> Unit = { _, _ -> },
    onCancelAction: (messageId: String, actionId: String) -> Unit = { _, _ -> },
    onOpenPreparedInvoice: () -> Unit = {},
    autoStartVoice: Boolean = false,
    onAutoStartVoiceConsumed: () -> Unit = {},
    voiceEnabledDefault: Boolean = true,
    voiceLocale: String = "ar-EG",
    voiceName: String = "",
    voiceRate: Float = 1.0f,
    voicePitch: Float = 1.0f,
    onToggleVoiceEnabled: ((Boolean) -> Unit)? = null,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatusHint by remember { mutableStateOf<String?>(null) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var currentlySpeakingId by remember { mutableStateOf<String?>(null) }
    var lastAutoSpokenId by remember { mutableStateOf<String?>(null) }
    var voiceNarrationEnabled by remember(voiceEnabledDefault) { mutableStateOf(voiceEnabledDefault) }
    val isBusy = uiState is AssistantUiState.Loading || uiState is AssistantUiState.Streaming

    val speechIntent = remember(voiceLocale) {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceLocale.ifBlank { "ar-EG" })
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, voiceLocale.ifBlank { "ar-EG" })
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث بالأمر أو السؤال للمساعد الذكي...")
        }
    }

    val activitySpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                voiceStatusHint = null
                inputText = ""
                onSendQuestion(spoken)
            } else {
                voiceStatusHint = "لم يتم التقاط صوت واضح. حاول مرة أخرى."
            }
        }
    }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else null
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                voiceStatusHint = "جاري الاستماع... تحدث الآن"
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                isListening = false
                voiceStatusHint = "جاري تحويل الصوت إلى نص..."
            }

            override fun onError(error: Int) {
                isListening = false
                voiceStatusHint = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم أسمع أمراً واضحاً. اضغط الميكروفون وتحدث مجدداً."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى السماح بصلاحية الميكروفون لاستخدام الأوامر الصوتية."
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "تحقق من الإنترنت للتعرف على الصوت."
                    SpeechRecognizer.ERROR_CLIENT -> null
                    else -> "تعذر تشغيل التعرف الصوتي الآن. حاول مجدداً."
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotEmpty()) {
                    voiceStatusHint = null
                    inputText = ""
                    onSendQuestion(spoken)
                } else {
                    voiceStatusHint = "لم يتم التقاط كلام واضح."
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotEmpty()) {
                    inputText = partial
                    voiceStatusHint = "جاري الاستماع: $partial"
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
        }
    }

    DisposableEffect(context) {
        var localTts: TextToSpeech? = null
        localTts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                localTts?.let { engine ->
                    applyTtsPreferences(engine, voiceLocale, voiceName, voiceRate, voicePitch)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            currentlySpeakingId = utteranceId
                        }
                        override fun onDone(utteranceId: String?) {
                            if (currentlySpeakingId == utteranceId) {
                                currentlySpeakingId = null
                            }
                        }
                        override fun onError(utteranceId: String?) {
                            if (currentlySpeakingId == utteranceId) {
                                currentlySpeakingId = null
                            }
                        }
                    })
                    ttsInstance = engine
                }
            }
        }
        onDispose {
            runCatching {
                localTts?.stop()
                localTts?.shutdown()
            }
            ttsInstance = null
        }
    }

    LaunchedEffect(ttsInstance, voiceLocale, voiceName, voiceRate, voicePitch) {
        ttsInstance?.let { engine ->
            applyTtsPreferences(engine, voiceLocale, voiceName, voiceRate, voicePitch)
        }
    }

    val speakMessage: (id: String, rawText: String) -> Unit = { id, rawText ->
        if (currentlySpeakingId == id) {
            ttsInstance?.stop()
            currentlySpeakingId = null
        } else {
            ttsInstance?.stop()
            ttsInstance?.let { engine ->
                applyTtsPreferences(engine, voiceLocale, voiceName, voiceRate, voicePitch)
            }
            val clean = rawText
                .replace(Regex("[*#_`~>•-]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (clean.isNotEmpty()) {
                currentlySpeakingId = id
                val params = Bundle()
                params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
                ttsInstance?.speak(clean, TextToSpeech.QUEUE_FLUSH, params, id)
            }
        }
    }

    val startVoiceCapture: () -> Unit = {
        voiceStatusHint = null
        if (speechRecognizer != null) {
            runCatching {
                isListening = true
                voiceStatusHint = "جاري الاستماع... تحدث الآن"
                speechRecognizer.startListening(speechIntent)
            }.onFailure {
                isListening = false
                runCatching { activitySpeechLauncher.launch(speechIntent) }
                    .onFailure { voiceStatusHint = "التعرف الصوتي غير مدعوم على هذا الجهاز." }
            }
        } else {
            runCatching { activitySpeechLauncher.launch(speechIntent) }
                .onFailure { voiceStatusHint = "التعرف الصوتي غير مدعوم على هذا الجهاز." }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            voiceStatusHint = "تم رفض صلاحية الميكروفون. فعّلها لإرسال الأوامر الصوتية."
        }
    }

    val onMicClicked: () -> Unit = {
        ttsInstance?.stop()
        currentlySpeakingId = null
        if (isListening) {
            runCatching { speechRecognizer?.stopListening() }
            isListening = false
            voiceStatusHint = null
        } else if (!isBusy) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                startVoiceCapture()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(autoStartVoice) {
        if (autoStartVoice) {
            onAutoStartVoiceConsumed()
            kotlinx.coroutines.delay(350)
            if (!isListening && !isBusy) {
                onMicClicked()
            }
        }
    }

    LaunchedEffect(messages.size, uiState) {
        val totalItems = messages.size + if (uiState is AssistantUiState.Loading || uiState is AssistantUiState.Streaming) 1 else 0
        if (totalItems > 0) {
            runCatching { listState.animateScrollToItem(totalItems - 1) }
        }
        val lastMsg = messages.lastOrNull()
        if (lastMsg != null && !lastMsg.isUser && !lastMsg.isError && voiceNarrationEnabled &&
            uiState !is AssistantUiState.Loading && uiState !is AssistantUiState.Streaming &&
            lastAutoSpokenId != lastMsg.id
        ) {
            lastAutoSpokenId = lastMsg.id
            speakMessage(lastMsg.id, lastMsg.text)
        }
    }

    val micButtonColor by animateColorAsState(
        targetValue = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondaryContainer,
        label = "assistant_mic_color"
    )
    val micIconColor by animateColorAsState(
        targetValue = if (isListening) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
        label = "assistant_mic_icon"
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "المساعد الذكي",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (hasCustomApiKey) {
                            "تنفيذ تلقائي للأصناف والعملاء والفواتير + أوامر صوتية"
                        } else {
                            "إضافة تلقائية للأصناف والعملاء وتجهيز الفواتير بالصوت أو الكتابة"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasCustomApiKey) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(
                    onClick = {
                        val next = !voiceNarrationEnabled
                        voiceNarrationEnabled = next
                        onToggleVoiceEnabled?.invoke(next)
                        if (!next) {
                            ttsInstance?.stop()
                            currentlySpeakingId = null
                        }
                    },
                    modifier = Modifier.testTag("smart_assistant_tts_toggle")
                ) {
                    Icon(
                        imageVector = if (voiceNarrationEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = if (voiceNarrationEnabled) "كتم الرد الصوتي" else "تشغيل الرد الصوتي",
                        tint = if (voiceNarrationEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            ttsInstance?.stop()
                            currentlySpeakingId = null
                            onClearChat()
                        },
                        modifier = Modifier.testTag("smart_assistant_clear_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "مسح المحادثة")
                    }
                }
                IconButton(
                    onClick = {
                        ttsInstance?.stop()
                        currentlySpeakingId = null
                        onDismiss()
                    },
                    modifier = Modifier.testTag("smart_assistant_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Quick prompts strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QUICK_PROMPTS.forEach { prompt ->
                    SuggestionChip(
                        onClick = {
                            if (!isBusy && !isListening) onSendQuestion(prompt)
                        },
                        enabled = !isBusy && !isListening,
                        label = { Text(prompt, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            // Chat area
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 380.dp)
            ) {
                if (messages.isEmpty() && !isBusy) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "اسألني أو وجّه أمراً صوتياً الآن",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "مثال: «أضف عميل حسن واعمل له فاتورة ١٠ فرخات بيضاء وزن ٢٢ كيلو» — سيضيفها تلقائياً ويفتح الفاتورة لتراجعها وتحفظها.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            ChatBubble(
                                message = msg,
                                currency = currency,
                                isSpeaking = currentlySpeakingId == msg.id,
                                onToggleSpeak = { speakMessage(msg.id, msg.text) },
                                onConfirmAction = { action -> onConfirmAction(msg.id, action) },
                                onCancelAction = { actionId -> onCancelAction(msg.id, actionId) },
                                onOpenPreparedInvoice = onOpenPreparedInvoice,
                                onOpenSettings = if (msg.isError) onOpenSettings else null
                            )
                        }
                        when (uiState) {
                            is AssistantUiState.Loading -> {
                                item(key = "assistant_loading") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Text(
                                                text = "جاري تحليل الأمر والبيانات...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            is AssistantUiState.Streaming -> {
                                item(key = "assistant_streaming") {
                                    ChatBubble(
                                        message = AssistantChatMessage(isUser = false, text = uiState.text),
                                        currency = currency,
                                        onConfirmAction = {},
                                        onCancelAction = {},
                                        onOpenPreparedInvoice = {}
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }

            // Voice status hint banner
            voiceStatusHint?.let { hint ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isListening) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = if (isListening) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = hint,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isListening) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isListening) {
                            IconButton(
                                onClick = onMicClicked,
                                modifier = Modifier.testTag("smart_assistant_stop_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "إيقاف الاستماع",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // Input bar with Mic + Text + Send
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledIconButton(
                    onClick = onMicClicked,
                    enabled = !isBusy,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = micButtonColor,
                        contentColor = micIconColor
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("smart_assistant_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isListening) "إيقاف التسجيل الصوتي" else "إرسال أمر صوتي"
                    )
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            if (isListening) "تحدث الآن..." else "اسأل أو اطلب إضافة/تعديل صنف أو عميل..."
                        )
                    },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isBusy) {
                                onSendQuestion(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("smart_assistant_input")
                )
                FilledIconButton(
                    onClick = {
                        if (inputText.isNotBlank() && !isBusy) {
                            onSendQuestion(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && !isBusy,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("smart_assistant_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال السؤال أو الأمر")
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: AssistantChatMessage,
    currency: String,
    isSpeaking: Boolean = false,
    onToggleSpeak: () -> Unit = {},
    onConfirmAction: (AssistantActionProposal) -> Unit,
    onCancelAction: (String) -> Unit,
    onOpenPreparedInvoice: () -> Unit,
    onOpenSettings: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.Start else Arrangement.End
    ) {
        Column(
            modifier = Modifier.widthIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (message.isUser) 4.dp else 16.dp,
                    bottomEnd = if (message.isUser) 16.dp else 4.dp
                ),
                color = when {
                    message.isError -> MaterialTheme.colorScheme.errorContainer
                    message.isUser -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surface
                },
                border = if (!message.isUser && !message.isError) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                } else null
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (message.isError) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                message.isError -> MaterialTheme.colorScheme.onErrorContainer
                                message.isUser -> Color.White
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!message.isUser && !message.isError && message.text.isNotBlank()) {
                            IconButton(
                                onClick = onToggleSpeak,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("chat_speak_${message.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (isSpeaking) "إيقاف الصوت" else "استماع للرد صوتياً",
                                    tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (message.isError && onOpenSettings != null && ("الإعدادات" in message.text || "App Check" in message.text || "Gemini API" in message.text)) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("assistant_error_open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("إدخال مفتاح Gemini في الإعدادات")
                        }
                    }
                }
            }

            // Proposed/executed actions
            message.actions.forEach { action ->
                AssistantActionCard(
                    action = action,
                    currency = currency,
                    onConfirm = { onConfirmAction(action) },
                    onCancel = { onCancelAction(action.id) },
                    onOpenPreparedInvoice = onOpenPreparedInvoice
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantActionCard(
    action: AssistantActionProposal,
    currency: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onOpenPreparedInvoice: () -> Unit
) {
    val isInvoice = action.type == AssistantActionType.CREATE_INVOICE
    val isProduct = action.type == AssistantActionType.ADD_PRODUCT || action.type == AssistantActionType.UPDATE_PRODUCT
    val isAdd = action.type == AssistantActionType.ADD_PRODUCT || action.type == AssistantActionType.ADD_CUSTOMER
    val accent = when {
        action.status == AssistantActionStatus.EXECUTED -> WhatsAppGreen
        action.status == AssistantActionStatus.CANCELLED -> MaterialTheme.colorScheme.outline
        action.status == AssistantActionStatus.FAILED -> MaterialTheme.colorScheme.error
        isInvoice -> MaterialTheme.colorScheme.primary
        isProduct -> AmberWholesale
        else -> TelegramBlue
    }
    val icon = when {
        isInvoice -> Icons.Rounded.ReceiptLong
        isProduct && isAdd -> Icons.Rounded.Inventory2
        !isProduct && isAdd -> Icons.Rounded.PersonAdd
        else -> Icons.Rounded.Edit
    }
    val details = buildList {
        if (isInvoice) {
            action.invoiceKind?.let { add(InvoiceKind.fromRaw(it).labelAr) }
            action.saleType?.let { add(SaleType.fromRaw(it).labelAr) }
            action.name?.let { add("الطرف: $it") }
            action.paymentMethod?.let { add("الدفع: ${PaymentMethod.fromRaw(it).labelAr}") }
            action.paidAmount?.let { add("المدفوع: ${formatMoney(it, currency)}") }
            action.invoiceItems.forEach { item ->
                val weightText = if (item.netWeightKg > 0.0) "${formatNumber(item.netWeightKg)} كجم"
                else if (item.grossWeightKg > 0.0) "${formatNumber(item.grossWeightKg)} كجم قائم"
                else "${localizeNumber(item.birdCount)} طائر"
                val priceText = item.pricePerKg?.takeIf { it > 0.0 }?.let { " × ${formatNumber(it)}" }.orEmpty()
                add("${item.productName}: $weightText$priceText")
            }
            action.notes?.let { add("ملاحظة: $it") }
        } else {
            action.name?.let { add("الاسم: $it") }
            action.category?.let { raw ->
                val label = PoultryCategory.fromRaw(raw).labelAr
                add("التصنيف: $label")
            }
            action.retailPricePerKg?.let { add("قطاعي: ${formatMoney(it, currency)}") }
            action.wholesalePricePerKg?.let { add("جملة: ${formatMoney(it, currency)}") }
            action.costPerKg?.let { add("تكلفة: ${formatMoney(it, currency)}") }
            action.stockBirds?.let { add("طيور: ${localizeNumber(it)}") }
            action.stockKg?.let { add("وزن: ${formatNumber(it)} كجم") }
            action.lowStockBirds?.let { add("حد التنبيه: ${localizeNumber(it)}") }
            action.customerType?.let { raw ->
                add("النوع: ${CustomerType.fromRaw(raw).labelAr}")
            }
            action.phone?.let { add("الهاتف: $it") }
            action.debtBalance?.let { add("الرصيد: ${formatMoney(it, currency)}") }
            action.notes?.let { add("ملاحظة: $it") }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = action.type.labelAr,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                    Text(
                        text = action.summary,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }

            if (details.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    details.forEach { detail ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            when (action.status) {
                AssistantActionStatus.PENDING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onConfirm,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("assistant_action_confirm_${action.id}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تأكيد وتنفيذ", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .heightIn(min = 48.dp)
                                .testTag("assistant_action_cancel_${action.id}")
                        ) {
                            Text("إلغاء", maxLines = 1)
                        }
                    }
                }
                AssistantActionStatus.EXECUTING -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                        Text(
                            text = if (isInvoice) "جاري تجهيز الفاتورة تلقائياً..." else "جاري التنفيذ والحفظ تلقائياً...",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                    }
                }
                AssistantActionStatus.EXECUTED -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(16.dp))
                            Text(
                                text = action.statusMessage.ifBlank { "تم التنفيذ تلقائياً بنجاح." },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = WhatsAppGreen
                            )
                        }
                        if (isInvoice) {
                            Button(
                                onClick = onOpenPreparedInvoice,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("assistant_open_prepared_invoice_${action.id}")
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "مراجعة وإتمام الفاتورة في الكاشير (فتح الآن) ⬅",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
                AssistantActionStatus.CANCELLED -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
                        Text(
                            text = "تم إلغاء هذه العملية.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                AssistantActionStatus.FAILED -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Text(
                            text = action.statusMessage.ifBlank { "تعذر تنفيذ العملية." },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
