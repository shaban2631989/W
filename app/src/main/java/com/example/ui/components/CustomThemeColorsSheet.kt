package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ThemeColorRole(val labelAr: String, val tag: String) {
    BACKGROUND("الخلفية", "background"),
    SURFACE("القوائم والبطاقات", "surface"),
    BUTTON("الأزرار والأيقونات", "button")
}

private data class ThemeColorOption(
    val label: String,
    val hex: Long
)

private val backgroundColorOptions = listOf(
    ThemeColorOption("افتراضي", 0L),
    ThemeColorOption("أوبسيديان", 0xFF0B0F14),
    ThemeColorOption("فحمي دافئ", 0xFF141414),
    ThemeColorOption("كحلي ليلي", 0xFF0B132B),
    ThemeColorOption("زيتي داكن", 0xFF0C1712),
    ThemeColorOption("برقوقي داكن", 0xFF1A1025),
    ThemeColorOption("رمادي ناعم", 0xFFE8EEF5),
    ThemeColorOption("عاجي هادئ", 0xFFF4F1EA),
    ThemeColorOption("نعناعي فاتح", 0xFFE6F0EB),
    ThemeColorOption("سماوي فاتح", 0xFFE4EFFA),
    ThemeColorOption("وردي خفيف", 0xFFF4EBF0),
    ThemeColorOption("أبيض نقي", 0xFFFFFFFF)
)

private val surfaceColorOptions = listOf(
    ThemeColorOption("افتراضي", 0L),
    ThemeColorOption("رمادي حجري", 0xFF171E27),
    ThemeColorOption("رمادي متوسط", 0xFF23272E),
    ThemeColorOption("أزرق غامق", 0xFF162447),
    ThemeColorOption("أخضر غامق", 0xFF162920),
    ThemeColorOption("بنفسجي غامق", 0xFF261A36),
    ThemeColorOption("بني دافئ", 0xFF2B211B),
    ThemeColorOption("أبيض نقي", 0xFFFFFFFF),
    ThemeColorOption("أوف وايت", 0xFFF7F9FC),
    ThemeColorOption("كريمي دافئ", 0xFFFAF6EE),
    ThemeColorOption("أزرق ثلجي", 0xFFEEF5FC),
    ThemeColorOption("أخضر نعناعي", 0xFFEDF6F1)
)

private val buttonColorOptions = listOf(
    ThemeColorOption("افتراضي", 0L),
    ThemeColorOption("زمردي", 0xFF0F5132),
    ThemeColorOption("أخضر حيوي", 0xFF16A34A),
    ThemeColorOption("أزرق ملكي", 0xFF1D4ED8),
    ThemeColorOption("سماوي", 0xFF0284C7),
    ThemeColorOption("ذهبي عنبري", 0xFFD97706),
    ThemeColorOption("برتقالي", 0xFFEA580C),
    ThemeColorOption("بنفسجي", 0xFF7C3AED),
    ThemeColorOption("أحمر ياقوتي", 0xFFDC2626),
    ThemeColorOption("وردي غامق", 0xFFBE185D),
    ThemeColorOption("تركواز", 0xFF0D9488),
    ThemeColorOption("رمادي داكن", 0xFF334155)
)

private val shadeLightnessLevels = listOf(0.08f, 0.16f, 0.25f, 0.36f, 0.48f, 0.60f, 0.72f, 0.84f, 0.94f)

private val hueSpectrumColors = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000)
)

private fun contrastOn(bg: Color): Color =
    if (bg.luminance() > 0.45f) Color(0xFF0F172A) else Color.White

private fun colorToHsl(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC
    val l = (maxC + minC) / 2f
    val s = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f))
    val h = when {
        delta == 0f -> 0f
        maxC == r -> 60f * (((g - b) / delta) % 6f)
        maxC == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

private fun hslToColorLong(h: Float, s: Float, l: Float): Long {
    val hh = ((h % 360f) + 360f) % 360f
    val ss = s.coerceIn(0f, 1f)
    val ll = l.coerceIn(0f, 1f)
    val c = (1f - abs(2f * ll - 1f)) * ss
    val x = c * (1f - abs(((hh / 60f) % 2f) - 1f))
    val m = ll - c / 2f
    val (r1, g1, b1) = when {
        hh < 60f -> Triple(c, x, 0f)
        hh < 120f -> Triple(x, c, 0f)
        hh < 180f -> Triple(0f, c, x)
        hh < 240f -> Triple(0f, x, c)
        hh < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val r = ((r1 + m).coerceIn(0f, 1f) * 255f).roundToInt().toLong()
    val g = ((g1 + m).coerceIn(0f, 1f) * 255f).roundToInt().toLong()
    val b = ((b1 + m).coerceIn(0f, 1f) * 255f).roundToInt().toLong()
    return 0xFF000000L or (r shl 16) or (g shl 8) or b
}

private fun formatHexCode(color: Color): String {
    val r = (color.red.coerceIn(0f, 1f) * 255f).roundToInt()
    val g = (color.green.coerceIn(0f, 1f) * 255f).roundToInt()
    val b = (color.blue.coerceIn(0f, 1f) * 255f).roundToInt()
    return "#%02X%02X%02X".format(r, g, b)
}

private fun parseHexColorLong(raw: String): Long? {
    val clean = raw.trim().removePrefix("#").uppercase()
    if (clean.length != 6 || clean.any { it !in '0'..'9' && it !in 'A'..'F' }) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomThemeColorsSheet(
    currentBackgroundHex: Long,
    currentSurfaceHex: Long,
    currentButtonHex: Long,
    defaultBackgroundColor: Color,
    defaultSurfaceColor: Color,
    defaultButtonColor: Color,
    onApply: (backgroundHex: Long, surfaceHex: Long, buttonHex: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBg by remember(currentBackgroundHex) { mutableLongStateOf(currentBackgroundHex) }
    var selectedSurface by remember(currentSurfaceHex) { mutableLongStateOf(currentSurfaceHex) }
    var selectedButton by remember(currentButtonHex) { mutableLongStateOf(currentButtonHex) }
    var activeRole by remember { mutableStateOf(ThemeColorRole.BACKGROUND) }

    val previewBg = if (selectedBg != 0L) Color(selectedBg) else defaultBackgroundColor
    val previewSurface = if (selectedSurface != 0L) Color(selectedSurface) else defaultSurfaceColor
    val previewButton = if (selectedButton != 0L) Color(selectedButton) else defaultButtonColor
    val previewOnBg = contrastOn(previewBg)
    val previewOnSurface = contrastOn(previewSurface)
    val previewOnButton = contrastOn(previewButton)

    val activeHex = when (activeRole) {
        ThemeColorRole.BACKGROUND -> selectedBg
        ThemeColorRole.SURFACE -> selectedSurface
        ThemeColorRole.BUTTON -> selectedButton
    }
    val activeDefault = when (activeRole) {
        ThemeColorRole.BACKGROUND -> defaultBackgroundColor
        ThemeColorRole.SURFACE -> defaultSurfaceColor
        ThemeColorRole.BUTTON -> defaultButtonColor
    }
    val activePresets = when (activeRole) {
        ThemeColorRole.BACKGROUND -> backgroundColorOptions
        ThemeColorRole.SURFACE -> surfaceColorOptions
        ThemeColorRole.BUTTON -> buttonColorOptions
    }
    val activeColor = if (activeHex != 0L) Color(activeHex) else activeDefault

    var hue by remember(activeRole) { mutableFloatStateOf(colorToHsl(activeColor)[0]) }
    var sat by remember(activeRole) { mutableFloatStateOf(colorToHsl(activeColor)[1]) }
    var light by remember(activeRole) { mutableFloatStateOf(colorToHsl(activeColor)[2]) }
    var hexInput by remember(activeRole) { mutableStateOf(formatHexCode(activeColor).removePrefix("#")) }

    fun setActiveHex(hex: Long, syncSliders: Boolean = true, preserveHueOnGray: Boolean = true) {
        when (activeRole) {
            ThemeColorRole.BACKGROUND -> selectedBg = hex
            ThemeColorRole.SURFACE -> selectedSurface = hex
            ThemeColorRole.BUTTON -> selectedButton = hex
        }
        val color = if (hex != 0L) Color(hex) else activeDefault
        if (syncSliders) {
            val hsl = colorToHsl(color)
            if (!preserveHueOnGray || hsl[1] > 0.01f) {
                hue = hsl[0]
            }
            sat = hsl[1]
            light = hsl[2]
        }
        hexInput = formatHexCode(color).removePrefix("#")
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تعديل ألوان المظهر",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "جميع مستويات ودرجات الألوان للخلفية والقوائم والأزرار",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            // Live Preview Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = previewBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "معاينة مباشرة للتطبيق",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = previewOnBg
                        )
                        Text(
                            text = formatHexCode(activeColor),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = previewOnBg.copy(alpha = 0.8f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = previewSurface,
                        border = BorderStroke(1.dp, previewOnSurface.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(previewButton.copy(alpha = 0.2f))
                                ) {
                                    Icon(
                                        Icons.Rounded.PointOfSale,
                                        contentDescription = null,
                                        tint = previewButton,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "بطاقة / قائمة",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = previewOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "معاينة النص والأيقونة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = previewOnSurface.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewButton
                            ) {
                                Text(
                                    text = "زرار",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = previewOnButton,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Role Selector Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemeColorRole.entries.forEach { role ->
                    val selected = activeRole == role
                    val dotColor = when (role) {
                        ThemeColorRole.BACKGROUND -> previewBg
                        ThemeColorRole.SURFACE -> previewSurface
                        ThemeColorRole.BUTTON -> previewButton
                    }
                    Surface(
                        onClick = { activeRole = role },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("theme_role_tab_${role.tag}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = role.labelAr.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Full Spectrum HSL Picker Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "طيف الألوان الكامل (${activeRole.labelAr})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (activeHex != 0L) {
                            Surface(
                                onClick = { setActiveHex(0L) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("reset_single_role_color_button")
                            ) {
                                Text(
                                    text = "افتراضي",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Hue Slider
                    GradientColorSlider(
                        label = "درجة اللون",
                        valueLabel = "${hue.roundToInt()}°",
                        value = hue,
                        valueRange = 0f..360f,
                        gradientColors = hueSpectrumColors,
                        thumbColor = Color(hslToColorLong(hue, 1f, 0.5f)),
                        testTag = "color_slider_hue",
                        onValueChange = { newHue ->
                            hue = newHue
                            setActiveHex(hslToColorLong(newHue, sat, light), syncSliders = false)
                        }
                    )

                    // Saturation Slider
                    val satStart = Color(hslToColorLong(hue, 0f, light))
                    val satEnd = Color(hslToColorLong(hue, 1f, light))
                    GradientColorSlider(
                        label = "التشبع والنقاء",
                        valueLabel = "${(sat * 100f).roundToInt()}%",
                        value = sat,
                        valueRange = 0f..1f,
                        gradientColors = listOf(satStart, satEnd),
                        thumbColor = Color(hslToColorLong(hue, sat, light)),
                        testTag = "color_slider_saturation",
                        onValueChange = { newSat ->
                            sat = newSat
                            setActiveHex(hslToColorLong(hue, newSat, light), syncSliders = false)
                        }
                    )

                    // Lightness Slider (Black -> Vivid -> White)
                    val lightMid = Color(hslToColorLong(hue, sat, 0.5f))
                    GradientColorSlider(
                        label = "السطوع والتدرج",
                        valueLabel = "${(light * 100f).roundToInt()}%",
                        value = light,
                        valueRange = 0f..1f,
                        gradientColors = listOf(Color.Black, lightMid, Color.White),
                        thumbColor = Color(hslToColorLong(hue, sat, light)),
                        testTag = "color_slider_lightness",
                        onValueChange = { newLight ->
                            light = newLight
                            setActiveHex(hslToColorLong(hue, sat, newLight), syncSliders = false)
                        }
                    )

                    // Shade Ramp (9 lightness levels of the current hue/saturation)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "مستويات الدرجة الحالية",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            shadeLightnessLevels.forEachIndexed { idx, level ->
                                val shadeHex = hslToColorLong(hue, sat, level)
                                val shadeColor = Color(shadeHex)
                                val isClose = activeHex != 0L && abs(light - level) < 0.04f
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(shadeColor)
                                        .border(
                                            width = if (isClose) 2.5.dp else 1.dp,
                                            color = if (isClose) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            light = level
                                            setActiveHex(shadeHex, syncSliders = false)
                                        }
                                        .testTag("color_shade_step_$idx")
                                ) {
                                    if (isClose) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "درجة ${(level * 100).roundToInt()}%",
                                            tint = contrastOn(shadeColor),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Hex Code Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(activeColor)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        )
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { raw ->
                                val filtered = raw.removePrefix("#")
                                    .uppercase()
                                    .filter { it in '0'..'9' || it in 'A'..'F' }
                                    .take(6)
                                hexInput = filtered
                                parseHexColorLong(filtered)?.let { parsed ->
                                    setActiveHex(parsed, syncSliders = true)
                                }
                            },
                            label = { Text("كود اللون (Hex)") },
                            prefix = { Text("#") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("color_hex_input")
                        )
                    }
                }
            }

            // Quick Ready Swatches for Active Role
            ColorPaletteRow(
                title = "ألوان جاهزة سريعة",
                options = activePresets,
                selectedHex = activeHex,
                defaultColor = activeDefault,
                testTagPrefix = "custom_${activeRole.tag}",
                onSelect = { setActiveHex(it, syncSliders = true) }
            )

            // Footer Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        selectedBg = 0L
                        selectedSurface = 0L
                        selectedButton = 0L
                        val hsl = colorToHsl(activeDefault)
                        hue = hsl[0]
                        sat = hsl[1]
                        light = hsl[2]
                        hexInput = formatHexCode(activeDefault).removePrefix("#")
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("reset_custom_theme_colors_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إعادة الكل", maxLines = 1)
                }
                Button(
                    onClick = {
                        onApply(selectedBg, selectedSurface, selectedButton)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = previewButton,
                        contentColor = previewOnButton
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("save_custom_theme_colors_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ وتطبيق الألوان", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GradientColorSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    gradientColors: List<Color>,
    thumbColor: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        // Force LTR so the horizontal gradient aligns pixel-accurately with the Slider thumb position.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(16.dp)
                ) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(gradientColors),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.16f),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )
                }
                val interactionSource = remember { MutableInteractionSource() }
                Slider(
                    value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    interactionSource = interactionSource,
                    colors = SliderDefaults.colors(
                        thumbColor = thumbColor,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    ),
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color.Black.copy(alpha = 0.4f), CircleShape)
                                .padding(1.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color.White, CircleShape)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(thumbColor)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(testTag)
                )
            }
        }
    }
}

@Composable
private fun ColorPaletteRow(
    title: String,
    options: List<ThemeColorOption>,
    selectedHex: Long,
    defaultColor: Color,
    testTagPrefix: String,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, opt ->
                val isSelected = selectedHex == opt.hex
                val swatchColor = if (opt.hex == 0L) defaultColor else Color(opt.hex)
                val iconTint = contrastOn(swatchColor)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(opt.hex) }
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .testTag("${testTagPrefix}_${idx}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                },
                                shape = CircleShape
                            )
                    ) {
                        when {
                            isSelected -> Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = opt.label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                            opt.hex == 0L -> Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = opt.label,
                                tint = iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
