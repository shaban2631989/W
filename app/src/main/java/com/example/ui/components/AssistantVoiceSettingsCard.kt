package com.example.ui.components

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.ALL_ARABIC_REGIONS
import com.example.ai.applyTtsPreferences
import com.example.ai.findArabicRegionOption
import com.example.ai.formatVoicePitchLabel
import com.example.ai.formatVoiceRateLabel
import com.example.ai.loadArabicSpeakers
import com.example.data.BackupPreferences
import com.example.data.localizeNumber

/**
 * Modular voice settings panel placed inside SettingsScreen's Smart Assistant collapsible section.
 * Allows selecting any of the 23 Arabic regions/dialects, picking from real installed device TTS
 * speakers, adjusting rate & pitch, and testing the voice immediately.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantVoiceSettingsPanel(
    prefs: BackupPreferences,
    onUpdatePrefs: ((BackupPreferences) -> BackupPreferences) -> Unit
) {
    val context = LocalContext.current
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var isTestingVoice by remember { mutableStateOf(false) }
    var showRegionSheet by remember { mutableStateOf(false) }
    var showSpeakerSheet by remember { mutableStateOf(false) }
    var regionSearch by remember { mutableStateOf("") }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isTestingVoice = true
                    }

                    override fun onDone(utteranceId: String?) {
                        isTestingVoice = false
                    }

                    override fun onError(utteranceId: String?) {
                        isTestingVoice = false
                    }
                })
                ttsInstance = engine
                ttsReady = true
            }
        }
        onDispose {
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
            ttsInstance = null
            ttsReady = false
        }
    }

    val selectedRegion = remember(prefs.assistantVoiceLocale) {
        findArabicRegionOption(prefs.assistantVoiceLocale)
    }

    val speakers = remember(ttsReady, ttsInstance, prefs.assistantVoiceLocale) {
        loadArabicSpeakers(ttsInstance, prefs.assistantVoiceLocale)
    }

    val selectedSpeaker = remember(speakers, prefs.assistantVoiceName) {
        speakers.firstOrNull { it.voiceName == prefs.assistantVoiceName } ?: speakers.first()
    }

    val speakSample: (localeTag: String, voiceName: String, rate: Float, pitch: Float) -> Unit =
        { localeTag, voiceName, rate, pitch ->
            val engine = ttsInstance
            if (engine != null) {
                applyTtsPreferences(engine, localeTag, voiceName, rate, pitch)
                val regionShort = findArabicRegionOption(localeTag).shortLabel
                val sampleText = "أهلاً بك في كاشير بلس. هذا اختبار لصوت المساعد الذكي بلهجة $regionShort."
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "voice_settings_sample")
                }
                isTestingVoice = true
                runCatching { engine.speak(sampleText, TextToSpeech.QUEUE_FLUSH, params, "voice_settings_sample") }
                    .onFailure { isTestingVoice = false }
            }
        }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header row: Voice narration enable switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (prefs.assistantVoiceEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                contentDescription = null,
                tint = if (prefs.assistantVoiceEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "النطق الصوتي التلقائي للردود",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = if (prefs.assistantVoiceEnabled) "يقرأ النتائج وتفاصيل الفواتير صوتياً تلقائياً" else "معطّل (يمكنك الاستماع يدوياً لكل رد)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.assistantVoiceEnabled,
                onCheckedChange = { enabled ->
                    onUpdatePrefs { it.copy(assistantVoiceEnabled = enabled) }
                },
                modifier = Modifier.testTag("settings_ai_voice_enabled_switch")
            )
        }

        // Arabic Region / Dialect Picker
        VoicePickerRow(
            icon = Icons.Rounded.Language,
            title = "لغة ولهجة الناطق (كل الدول العربية)",
            value = selectedRegion.labelAr,
            onClick = { showRegionSheet = true },
            testTag = "settings_ai_voice_region_picker"
        )

        // Speaker / Voice Picker
        val realSpeakersCount = (speakers.size - 1).coerceAtLeast(0)
        VoicePickerRow(
            icon = Icons.Rounded.RecordVoiceOver,
            title = "قائمة المتحدثين المتاحين على الجهاز",
            value = if (realSpeakersCount > 0) {
                selectedSpeaker.displayLabel
            } else {
                "تلقائي (لا توجد أصوات عربية إضافية محمّلة)"
            },
            supporting = if (realSpeakersCount > 0) {
                "تم العثور على ${localizeNumber(realSpeakersCount)} متحدث عربي متاح"
            } else {
                "يمكنك تنزيل أصوات عربية إضافية من إعدادات تحويل النص لكلام في الهاتف"
            },
            onClick = { showSpeakerSheet = true },
            testTag = "settings_ai_voice_speaker_picker"
        )

        // Speech Rate Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "سرعة النطق",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatVoiceRateLabel(prefs.assistantVoiceRate),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = prefs.assistantVoiceRate.coerceIn(0.5f, 1.6f),
                onValueChange = { newRate ->
                    onUpdatePrefs { it.copy(assistantVoiceRate = newRate) }
                },
                valueRange = 0.5f..1.6f,
                steps = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ai_voice_rate_slider")
            )
        }

        // Speech Pitch Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "نبرة وحدة الصوت",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatVoicePitchLabel(prefs.assistantVoicePitch),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = prefs.assistantVoicePitch.coerceIn(0.6f, 1.5f),
                onValueChange = { newPitch ->
                    onUpdatePrefs { it.copy(assistantVoicePitch = newPitch) }
                },
                valueRange = 0.6f..1.5f,
                steps = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_ai_voice_pitch_slider")
            )
        }

        // Action row: Test Voice + Reset Defaults + System TTS Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (isTestingVoice) {
                        runCatching { ttsInstance?.stop() }
                        isTestingVoice = false
                    } else {
                        speakSample(
                            prefs.assistantVoiceLocale,
                            prefs.assistantVoiceName,
                            prefs.assistantVoiceRate,
                            prefs.assistantVoicePitch
                        )
                    }
                },
                enabled = ttsReady,
                colors = if (isTestingVoice) {
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_ai_voice_test_button")
            ) {
                Icon(
                    imageVector = if (isTestingVoice) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isTestingVoice) "إيقاف التجربة" else "تجربة الصوت الآن", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        ttsInstance?.stop()
                        isTestingVoice = false
                    }
                    onUpdatePrefs {
                        it.copy(
                            assistantVoiceName = "",
                            assistantVoiceRate = 1.0f,
                            assistantVoicePitch = 1.0f
                        )
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("settings_ai_voice_reset_button")
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("افتراضي", maxLines = 1)
            }
        }

        OutlinedButton(
            onClick = {
                runCatching {
                    val intent = Intent("com.android.settings.TTS_SETTINGS")
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("settings_ai_voice_system_tts_button")
        ) {
            Icon(Icons.Rounded.SettingsVoice, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تنزيل أصوات عربية إضافية من إعدادات الهاتف")
        }
    }

    if (showRegionSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val filtered = remember(regionSearch) {
            val q = regionSearch.trim()
            if (q.isEmpty()) ALL_ARABIC_REGIONS
            else ALL_ARABIC_REGIONS.filter {
                it.labelAr.contains(q, ignoreCase = true) ||
                    it.shortLabel.contains(q, ignoreCase = true) ||
                    it.tag.contains(q, ignoreCase = true)
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                showRegionSheet = false
                regionSearch = ""
            },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "اختيار لغة ولهجة الناطق (${localizeNumber(ALL_ARABIC_REGIONS.size)})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        showRegionSheet = false
                        regionSearch = ""
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }
                OutlinedTextField(
                    value = regionSearch,
                    onValueChange = { regionSearch = it },
                    placeholder = { Text("ابحث باسم الدولة العربية...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.tag }) { region ->
                        val isSelected = region.tag.equals(prefs.assistantVoiceLocale, ignoreCase = true)
                        Surface(
                            onClick = {
                                onUpdatePrefs {
                                    it.copy(
                                        assistantVoiceLocale = region.tag,
                                        assistantVoiceName = ""
                                    )
                                }
                                showRegionSheet = false
                                regionSearch = ""
                                if (ttsReady) {
                                    speakSample(region.tag, "", prefs.assistantVoiceRate, prefs.assistantVoicePitch)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = region.labelAr,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                    Text(
                                        text = region.tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "محدد",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeakerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSpeakerSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "قائمة المتحدثين العرب",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showSpeakerSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }
                if (speakers.size <= 1) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "محرك النطق في الهاتف يحتوي حالياً على المتحدث الافتراضي فقط. يمكنك الضغط على «تنزيل أصوات عربية إضافية» لإضافة متحدثين جدد وستظهر هنا تلقائياً.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(speakers, key = { it.voiceName.ifBlank { "__default__" } }) { speaker ->
                        val isSelected = speaker.voiceName == prefs.assistantVoiceName
                        Surface(
                            onClick = {
                                onUpdatePrefs { it.copy(assistantVoiceName = speaker.voiceName) }
                                if (ttsReady) {
                                    speakSample(
                                        prefs.assistantVoiceLocale,
                                        speaker.voiceName,
                                        prefs.assistantVoiceRate,
                                        prefs.assistantVoicePitch
                                    )
                                }
                                showSpeakerSheet = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = speaker.displayLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                    if (speaker.voiceName.isNotBlank()) {
                                        Text(
                                            text = speaker.localeTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "محدد",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoicePickerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    supporting: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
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
                    .size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!supporting.isNullOrBlank()) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
