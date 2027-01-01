package com.wingmark.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp

val LocalWingmarkColors = staticCompositionLocalOf { WingmarkLightColorScheme }
val LocalWingmarkTypography = staticCompositionLocalOf { WingmarkTypography }
val LocalWingmarkShapes = staticCompositionLocalOf { WingmarkShapes }

object WingmarkTheme {
    val colors: WingmarkColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalWingmarkColors.current

    val typography: WingmarkTypographySet
        @Composable
        @ReadOnlyComposable
        get() = LocalWingmarkTypography.current

    val shapes: WingmarkShapeSet
        @Composable
        @ReadOnlyComposable
        get() = LocalWingmarkShapes.current

    /** Horizontal screen inset; wider on tablets (≥600dp). */
    val screenHorizontal: Dp
        @Composable
        @ReadOnlyComposable
        get() {
            val widthDp = LocalConfiguration.current.screenWidthDp
            return when {
                widthDp >= 600 -> WingmarkDimens.screenHorizontalWide
                widthDp < 400 -> WingmarkDimens.screenHorizontalCover
                else -> WingmarkDimens.screenHorizontal
            }
        }

    val compactWidth: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalConfiguration.current.screenWidthDp < 400

    val wideLayout: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalConfiguration.current.screenWidthDp >= 600

    val coverWidth: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalConfiguration.current.screenWidthDp < 380
}

@Composable
fun ProvideWingmarkDesignTokens(
    colors: WingmarkColorScheme,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val materialColors =
        (if (darkTheme) darkColorScheme() else lightColorScheme()).withWingmarkColors(colors)
    CompositionLocalProvider(
        LocalWingmarkColors provides colors,
        LocalWingmarkTypography provides WingmarkTypography,
        LocalWingmarkShapes provides WingmarkShapes,
    ) {
        MaterialTheme(colorScheme = materialColors, content = content)
    }
}

private fun ColorScheme.withWingmarkColors(colors: WingmarkColorScheme): ColorScheme =
    copy(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        primaryContainer = colors.primaryContainer,
        onPrimaryContainer = colors.onPrimaryContainer,
        secondary = colors.secondary,
        onSecondary = colors.onSecondary,
        secondaryContainer = colors.secondaryContainer,
        onSecondaryContainer = colors.onSecondaryContainer,
        tertiary = colors.tertiary,
        onTertiary = colors.onTertiary,
        tertiaryContainer = colors.tertiaryContainer,
        onTertiaryContainer = colors.onTertiaryContainer,
        background = colors.background,
        onBackground = colors.onBackground,
        surface = colors.surface,
        onSurface = colors.onSurface,
        surfaceVariant = colors.surfaceContainer,
        onSurfaceVariant = colors.onSurfaceVariant,
        surfaceContainerLow = colors.surfaceContainerLow,
        surfaceContainer = colors.surfaceContainer,
        surfaceContainerHigh = colors.surfaceContainerHigh,
        surfaceContainerHighest = colors.surfaceContainerHighest,
        outline = colors.outline,
        outlineVariant = colors.outlineVariant,
        error = colors.error,
        onError = colors.onError,
    )
