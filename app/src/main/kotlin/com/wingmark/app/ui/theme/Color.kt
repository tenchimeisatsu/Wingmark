package com.wingmark.app.ui.theme

import androidx.compose.ui.graphics.Color

private val PrimaryLight = Color(0xFF0A8F63)
private val OnPrimaryLight = Color(0xFFFFFFFF)
private val PrimaryContainerLight = Color(0xFFBCEDD9)
private val OnPrimaryContainerLight = Color(0xFF002114)

private val SecondaryLight = Color(0xFF456B5E)
private val SecondaryContainerLight = Color(0xFFC8E8DA)
private val OnSecondaryContainerLight = Color(0xFF072018)

private val TertiaryLight = Color(0xFF356878)
private val TertiaryContainerLight = Color(0xFFB8E4F8)
private val OnTertiaryContainerLight = Color(0xFF001F2A)

private val BackgroundLight = Color(0xFFF4F5F7)
private val SurfaceLight = Color(0xFFFCFCFD)
private val SurfaceContainerLowLight = Color(0xFFF0F1F4)
private val SurfaceContainerLight = Color(0xFFEAECEF)
private val SurfaceContainerHighLight = Color(0xFFE4E6EA)
private val SurfaceContainerHighestLight = Color(0xFFDEDFE3)
private val OnSurfaceLight = Color(0xFF1A1C1E)
private val OnSurfaceVariantLight = Color(0xFF43474E)
private val OutlineLight = Color(0xFF74777F)
private val OutlineVariantLight = Color(0xFFC4C6CF)
private val ErrorLight = Color(0xFFBA1A1A)

private val PrimaryDark = Color(0xFF6FE0B3)
private val OnPrimaryDark = Color(0xFF003825)
private val PrimaryContainerDark = Color(0xFF005138)
private val OnPrimaryContainerDark = Color(0xFFBCEDD9)

private val SecondaryDark = Color(0xFFADCCBF)
private val SecondaryContainerDark = Color(0xFF2E463C)
private val OnSecondaryContainerDark = Color(0xFFC8E8DA)

private val TertiaryDark = Color(0xFF9EC8DC)
private val TertiaryContainerDark = Color(0xFF1F4555)
private val OnTertiaryContainerDark = Color(0xFFB8E4F8)

private val BackgroundDark = Color(0xFF0F1110)
private val SurfaceDark = Color(0xFF0F1110)
private val SurfaceContainerLowDark = Color(0xFF171A19)
private val SurfaceContainerDark = Color(0xFF1B1F1E)
private val SurfaceContainerHighDark = Color(0xFF252928)
private val SurfaceContainerHighestDark = Color(0xFF303433)
private val OnSurfaceDark = Color(0xFFE2E2E6)
private val OnSurfaceVariantDark = Color(0xFFC4C6CF)
private val OutlineDark = Color(0xFF8E9099)
private val OutlineVariantDark = Color(0xFF43474E)
private val ErrorDark = Color(0xFFFFB4AB)

val WingmarkLightColorScheme =
    WingmarkColorScheme(
        primary = PrimaryLight,
        onPrimary = OnPrimaryLight,
        primaryContainer = PrimaryContainerLight,
        onPrimaryContainer = OnPrimaryContainerLight,
        secondary = SecondaryLight,
        onSecondary = Color.White,
        secondaryContainer = SecondaryContainerLight,
        onSecondaryContainer = OnSecondaryContainerLight,
        tertiary = TertiaryLight,
        onTertiary = Color.White,
        tertiaryContainer = TertiaryContainerLight,
        onTertiaryContainer = OnTertiaryContainerLight,
        background = BackgroundLight,
        onBackground = OnSurfaceLight,
        surface = SurfaceLight,
        onSurface = OnSurfaceLight,
        surfaceContainerLow = SurfaceContainerLowLight,
        surfaceContainer = SurfaceContainerLight,
        surfaceContainerHigh = SurfaceContainerHighLight,
        surfaceContainerHighest = SurfaceContainerHighestLight,
        onSurfaceVariant = OnSurfaceVariantLight,
        outline = OutlineLight,
        outlineVariant = OutlineVariantLight,
        error = ErrorLight,
        onError = Color.White,
    )

/** Sound record waveform strip (Type 2 focus block tint). */
val SoundWaveformStripLight = Color(0xFFE2F5EC)
val SoundWaveformStripDark = Color(0xFF142820)

val WingmarkDarkColorScheme =
    WingmarkColorScheme(
        primary = PrimaryDark,
        onPrimary = OnPrimaryDark,
        primaryContainer = PrimaryContainerDark,
        onPrimaryContainer = OnPrimaryContainerDark,
        secondary = SecondaryDark,
        onSecondary = Color(0xFF1D352B),
        secondaryContainer = SecondaryContainerDark,
        onSecondaryContainer = OnSecondaryContainerDark,
        tertiary = TertiaryDark,
        onTertiary = Color(0xFF1E3440),
        tertiaryContainer = TertiaryContainerDark,
        onTertiaryContainer = OnTertiaryContainerDark,
        background = BackgroundDark,
        onBackground = OnSurfaceDark,
        surface = SurfaceDark,
        onSurface = OnSurfaceDark,
        surfaceContainerLow = SurfaceContainerLowDark,
        surfaceContainer = SurfaceContainerDark,
        surfaceContainerHigh = SurfaceContainerHighDark,
        surfaceContainerHighest = SurfaceContainerHighestDark,
        onSurfaceVariant = OnSurfaceVariantDark,
        outline = OutlineDark,
        outlineVariant = OutlineVariantDark,
        error = ErrorDark,
        onError = Color(0xFF690005),
    )
