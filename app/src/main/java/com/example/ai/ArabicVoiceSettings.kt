package com.example.ai

import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Represents an Arabic language region/dialect option supported by both
 * SpeechRecognizer (input) and TextToSpeech (output).
 */
data class ArabicRegionOption(
    val tag: String,
    val labelAr: String,
    val shortLabel: String
)

/**
 * Represents a real installed/available TextToSpeech speaker voice on the device.
 */
data class TtsSpeakerOption(
    val voiceName: String,
    val displayLabel: String,
    val localeTag: String,
    val isNetwork: Boolean
)

/**
 * Full list of Arabic regions and dialects across the Arab world.
 */
val ALL_ARABIC_REGIONS: List<ArabicRegionOption> = listOf(
    ArabicRegionOption("ar", "العربية الفصحى (عام)", "الفصحى"),
    ArabicRegionOption("ar-EG", "العربية — مصر", "مصر"),
    ArabicRegionOption("ar-SA", "العربية — السعودية", "السعودية"),
    ArabicRegionOption("ar-AE", "العربية — الإمارات", "الإمارات"),
    ArabicRegionOption("ar-KW", "العربية — الكويت", "الكويت"),
    ArabicRegionOption("ar-QA", "العربية — قطر", "قطر"),
    ArabicRegionOption("ar-BH", "العربية — البحرين", "البحرين"),
    ArabicRegionOption("ar-OM", "العربية — عُمان", "عُمان"),
    ArabicRegionOption("ar-JO", "العربية — الأردن", "الأردن"),
    ArabicRegionOption("ar-PS", "العربية — فلسطين", "فلسطين"),
    ArabicRegionOption("ar-LB", "العربية — لبنان", "لبنان"),
    ArabicRegionOption("ar-SY", "العربية — سوريا", "سوريا"),
    ArabicRegionOption("ar-IQ", "العربية — العراق", "العراق"),
    ArabicRegionOption("ar-YE", "العربية — اليمن", "اليمن"),
    ArabicRegionOption("ar-SD", "العربية — السودان", "السودان"),
    ArabicRegionOption("ar-LY", "العربية — ليبيا", "ليبيا"),
    ArabicRegionOption("ar-TN", "العربية — تونس", "تونس"),
    ArabicRegionOption("ar-DZ", "العربية — الجزائر", "الجزائر"),
    ArabicRegionOption("ar-MA", "العربية — المغرب", "المغرب"),
    ArabicRegionOption("ar-MR", "العربية — موريتانيا", "موريتانيا"),
    ArabicRegionOption("ar-SO", "العربية — الصومال", "الصومال"),
    ArabicRegionOption("ar-DJ", "العربية — جيبوتي", "جيبوتي"),
    ArabicRegionOption("ar-KM", "العربية — جزر القمر", "جزر القمر")
)

fun findArabicRegionOption(tag: String): ArabicRegionOption {
    val normalized = tag.trim().replace('_', '-')
    return ALL_ARABIC_REGIONS.firstOrNull { it.tag.equals(normalized, ignoreCase = true) }
        ?: ALL_ARABIC_REGIONS.firstOrNull { it.tag.equals("ar-EG", ignoreCase = true) }
        ?: ALL_ARABIC_REGIONS.first()
}

fun resolveArabicLocale(tag: String): Locale {
    val clean = tag.trim().replace('_', '-')
    if (clean.isBlank()) return Locale("ar", "EG")
    val parsed = runCatching { Locale.forLanguageTag(clean) }.getOrNull()
    return if (parsed != null && parsed.language.equals("ar", ignoreCase = true)) {
        parsed
    } else {
        Locale("ar", "EG")
    }
}

private fun friendlyRegionName(locale: Locale?): String {
    if (locale == null) return "عربي"
    val tag = locale.toLanguageTag().replace('_', '-')
    val matched = ALL_ARABIC_REGIONS.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
    if (matched != null) return matched.shortLabel
    val country = locale.country.uppercase(Locale.ROOT)
    val byCountry = ALL_ARABIC_REGIONS.firstOrNull { it.tag.endsWith("-$country", ignoreCase = true) }
    return byCountry?.shortLabel ?: "عربي عام"
}

/**
 * Loads all real Arabic TTS voices installed or offered by the device's TTS engine.
 * Always includes an automatic default entry at index 0.
 */
fun loadArabicSpeakers(
    tts: TextToSpeech?,
    preferredLocaleTag: String
): List<TtsSpeakerOption> {
    val defaultOption = TtsSpeakerOption(
        voiceName = "",
        displayLabel = "تلقائي (أفضل متحدث للجهاز)",
        localeTag = preferredLocaleTag.ifBlank { "ar-EG" },
        isNetwork = false
    )
    val rawVoices = runCatching { tts?.voices }.getOrNull().orEmpty()
    if (rawVoices.isEmpty()) return listOf(defaultOption)

    val preferredNorm = preferredLocaleTag.trim().replace('_', '-').lowercase(Locale.ROOT)
    val arabicVoices = rawVoices
        .filter { voice -> voice.locale?.language.equals("ar", ignoreCase = true) }
        .sortedWith(
            compareByDescending<android.speech.tts.Voice> { voice ->
                voice.locale.toLanguageTag().replace('_', '-').lowercase(Locale.ROOT) == preferredNorm
            }.thenByDescending { it.quality }
                .thenBy { it.isNetworkConnectionRequired }
                .thenBy { it.name }
        )

    val options = mutableListOf(defaultOption)
    arabicVoices.forEachIndexed { idx, voice ->
        val regionLabel = friendlyRegionName(voice.locale)
        val qualityLabel = when {
            voice.quality >= android.speech.tts.Voice.QUALITY_VERY_HIGH -> "جودة فائقة"
            voice.quality >= android.speech.tts.Voice.QUALITY_HIGH -> "جودة عالية"
            else -> "قياسي"
        }
        val modeLabel = if (voice.isNetworkConnectionRequired) "إنترنت" else "على الجهاز"
        val voiceLower = voice.name.lowercase(Locale.ROOT)
        val toneHint = when {
            "male" in voiceLower && "female" !in voiceLower -> " • صوت ذكوري"
            "female" in voiceLower -> " • صوت أنثوي"
            "wavenet" in voiceLower || "neural" in voiceLower -> " • طبيعي"
            else -> ""
        }
        val label = "متحدث ${idx + 1} ($regionLabel)$toneHint — $qualityLabel • $modeLabel"
        options.add(
            TtsSpeakerOption(
                voiceName = voice.name,
                displayLabel = label,
                localeTag = voice.locale.toLanguageTag(),
                isNetwork = voice.isNetworkConnectionRequired
            )
        )
    }
    return options
}

fun applyTtsPreferences(
    tts: TextToSpeech,
    localeTag: String,
    voiceName: String,
    rate: Float,
    pitch: Float
) {
    val targetLocale = resolveArabicLocale(localeTag)
    val voices = runCatching { tts.voices }.getOrNull().orEmpty()
    val chosenVoice = if (voiceName.isNotBlank()) {
        voices.firstOrNull { it.name == voiceName }
    } else {
        null
    }

    if (chosenVoice != null) {
        runCatching { tts.voice = chosenVoice }
    } else {
        val result = runCatching { tts.setLanguage(targetLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackRes = runCatching { tts.setLanguage(Locale("ar")) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (fallbackRes == TextToSpeech.LANG_MISSING_DATA || fallbackRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                runCatching { tts.setLanguage(Locale("ar", "EG")) }
            }
        }
    }

    runCatching { tts.setSpeechRate(rate.coerceIn(0.5f, 1.8f)) }
    runCatching { tts.setPitch(pitch.coerceIn(0.5f, 1.6f)) }
}

fun formatVoiceRateLabel(rate: Float): String {
    val rounded = kotlin.math.round(rate * 10f) / 10f
    val desc = when {
        rounded <= 0.7f -> "بطيء جداً"
        rounded <= 0.9f -> "هادئ"
        rounded <= 1.1f -> "طبيعي"
        rounded <= 1.3f -> "سريع"
        else -> "سريع جداً"
    }
    return "$desc (${String.format(Locale.US, "%.1fx", rounded)})"
}

fun formatVoicePitchLabel(pitch: Float): String {
    val rounded = kotlin.math.round(pitch * 10f) / 10f
    val desc = when {
        rounded <= 0.7f -> "عميق/غليظ"
        rounded <= 0.9f -> "منخفض"
        rounded <= 1.1f -> "متوازن"
        rounded <= 1.3f -> "مرتفع قليلاً"
        else -> "حاد"
    }
    return "$desc (${String.format(Locale.US, "%.1f", rounded)})"
}
