package com.wingmark.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.wingmark.app.data.ThemePalette

val LocalWingmarkWaveform = staticCompositionLocalOf { Color(0xFFE4EFE8) }

@Composable
fun WingmarkAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: ThemePalette = ThemePalette.FIELD,
    content: @Composable () -> Unit,
) {
    val paletteColors = wingmarkPaletteColors(palette)
    val colors = if (darkTheme) paletteColors.dark else paletteColors.light
    val waveform = if (darkTheme) paletteColors.waveformDark else paletteColors.waveformLight

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            window.decorView.setBackgroundColor(colors.surfaceContainerLow.toArgb())
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalWingmarkWaveform provides waveform) {
        ProvideWingmarkDesignTokens(colors = colors, darkTheme = darkTheme, content = content)
    }
}
