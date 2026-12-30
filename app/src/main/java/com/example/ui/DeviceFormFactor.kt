package com.example.ui

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val LocalIsTvDevice = compositionLocalOf { false }
val LocalIsWideScreen = compositionLocalOf { false }

/**
 * Detects Android TV / Google TV / Leanback devices accurately across API levels.
 */
fun isTelevisionDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    val isNoTouchTv = hasLeanback && !context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    return isTvMode || hasLeanback || isNoTouchTv
}

/**
 * Adds a high-contrast focus border for D-pad / TV remote / hardware keyboard navigation.
 */
@Composable
fun Modifier.tvFocusRing(
    shape: Shape = RoundedCornerShape(14.dp),
    focusedColor: Color = MaterialTheme.colorScheme.primary
): Modifier {
    val isTv = LocalIsTvDevice.current
    var isFocused by remember { mutableStateOf(false) }
    val strokeWidth = if (isTv) 3.dp else 2.dp
    return this
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .then(
            if (isFocused) {
                Modifier.border(width = strokeWidth, color = focusedColor, shape = shape)
            } else {
                Modifier
            }
        )
}
