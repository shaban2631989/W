package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.AppAccentPreset
import com.example.data.AppThemeMode

private fun buildLightScheme(primaryAccent: Color) = lightColorScheme(
    primary = primaryAccent,
    onPrimary = Color.White,
    primaryContainer = lerp(primaryAccent, Color.White, 0.85f),
    onPrimaryContainer = lerp(primaryAccent, Color.Black, 0.35f),
    secondary = AmberWholesale,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = SkyCloud,
    onTertiary = Color.White,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = OnSkyContainer,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = OnDangerContainer,
    background = WarmCanvas,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftTint,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = Color(0xFFF4F7FB),
    surfaceContainer = SoftTint,
    surfaceContainerHigh = SurfaceMuted,
    surfaceContainerHighest = Color(0xFFC2D0E0),
    outline = BorderLight,
    outlineVariant = Color(0xFFD2DCE8)
)

private fun buildDarkScheme(primaryAccent: Color): androidx.compose.material3.ColorScheme {
    val lightened = lerp(primaryAccent, Color.White, 0.38f)
    return darkColorScheme(
        primary = lightened,
        onPrimary = lerp(primaryAccent, Color.Black, 0.7f),
        primaryContainer = lerp(primaryAccent, Color.Black, 0.55f),
        onPrimaryContainer = lerp(primaryAccent, Color.White, 0.82f),
        secondary = AmberBright,
        onSecondary = Color(0xFF3E2200),
        secondaryContainer = AmberContainerDark,
        onSecondaryContainer = Color(0xFFFDE68A),
        tertiary = Color(0xFF38BDF8),
        onTertiary = Color(0xFF082F49),
        tertiaryContainer = SkyContainerDark,
        onTertiaryContainer = Color(0xFFBAE6FD),
        error = Color(0xFFF87171),
        onError = Color(0xFF450A0A),
        errorContainer = DangerContainerDark,
        onErrorContainer = Color(0xFFFECACA),
        background = DarkCanvas,
        onBackground = DarkInkPrimary,
        surface = DarkSurface,
        onSurface = DarkInkPrimary,
        surfaceVariant = DarkCard,
        onSurfaceVariant = DarkInkSecondary,
        surfaceContainerLowest = DarkCanvas,
        surfaceContainerLow = DarkSurface,
        surfaceContainer = DarkCard,
        surfaceContainerHigh = DarkCardHigh,
        surfaceContainerHighest = Color(0xFF354558),
        outline = DarkBorder,
        outlineVariant = Color(0xFF283443)
    )
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

private fun contrastContentColor(bg: Color): Color =
    if (bg.luminance() > 0.45f) Color(0xFF0F172A) else Color.White

@Composable
fun CashierTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    accentPreset: AppAccentPreset = AppAccentPreset.EMERALD,
    customBackgroundHex: Long = 0L,
    customSurfaceHex: Long = 0L,
    customButtonHex: Long = 0L,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val baseAccent = if (customButtonHex != 0L) Color(customButtonHex) else Color(accentPreset.hexColor)
    var colorScheme = if (darkTheme) buildDarkScheme(baseAccent) else buildLightScheme(baseAccent)

    if (customButtonHex != 0L) {
        val customBtn = Color(customButtonHex)
        val onBtn = contrastContentColor(customBtn)
        colorScheme = colorScheme.copy(
            primary = customBtn,
            onPrimary = onBtn,
            primaryContainer = lerp(customBtn, if (darkTheme) Color.Black else Color.White, if (darkTheme) 0.55f else 0.84f),
            onPrimaryContainer = if (darkTheme) lerp(customBtn, Color.White, 0.80f) else lerp(customBtn, Color.Black, 0.35f)
        )
    }

    if (customBackgroundHex != 0L) {
        val customBg = Color(customBackgroundHex)
        val onBg = contrastContentColor(customBg)
        colorScheme = colorScheme.copy(
            background = customBg,
            onBackground = onBg,
            surfaceContainerLowest = customBg
        )
    }

    if (customSurfaceHex != 0L) {
        val customSurface = Color(customSurfaceHex)
        val onSurface = contrastContentColor(customSurface)
        colorScheme = colorScheme.copy(
            surface = customSurface,
            onSurface = onSurface,
            surfaceContainerLow = lerp(customSurface, onSurface, 0.03f),
            surfaceContainer = lerp(customSurface, onSurface, 0.07f),
            surfaceContainerHigh = lerp(customSurface, onSurface, 0.12f),
            surfaceContainerHighest = lerp(customSurface, onSurface, 0.18f),
            surfaceVariant = lerp(customSurface, onSurface, 0.08f),
            onSurfaceVariant = lerp(onSurface, customSurface, 0.30f),
            outline = lerp(customSurface, onSurface, 0.25f),
            outlineVariant = lerp(customSurface, onSurface, 0.14f)
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
