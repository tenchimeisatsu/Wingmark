package com.wingmark.app.ui.theme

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
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalWingmarkColors provides colors,
        LocalWingmarkTypography provides WingmarkTypography,
        LocalWingmarkShapes provides WingmarkShapes,
        content = content,
    )
}
