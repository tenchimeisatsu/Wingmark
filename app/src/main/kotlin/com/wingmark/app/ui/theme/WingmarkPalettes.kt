package com.wingmark.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.wingmark.app.data.ThemePalette

data class WingmarkPaletteColors(
    val light: WingmarkColorScheme,
    val dark: WingmarkColorScheme,
    val waveformLight: Color,
    val waveformDark: Color,
)

fun wingmarkPaletteColors(palette: ThemePalette): WingmarkPaletteColors =
    when (palette) {
        ThemePalette.FIELD -> FieldPalette
        ThemePalette.DAWN -> DawnPalette
        ThemePalette.NORTH -> NorthPalette
        ThemePalette.INK -> InkPalette
        ThemePalette.CAPPUCCINO -> CappuccinoPalette
        ThemePalette.BERRY -> BerryPalette
    }

private fun scheme(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    onSecondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    onTertiary: Color,
    tertiaryContainer: Color,
    onTertiaryContainer: Color,
    background: Color,
    surface: Color,
    surfaceLow: Color,
    surfaceMid: Color,
    surfaceHigh: Color,
    surfaceHighest: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    outline: Color,
    outlineVariant: Color,
    accent: Color = primary,
    error: Color = Color(0xFFBA1A1A),
    onError: Color = Color.White,
): WingmarkColorScheme =
    WingmarkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        accent = accent,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceMid,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        onError = onError,
    )

private val FieldPalette =
    WingmarkPaletteColors(
        light = scheme(
            primary = Color(0xFF1E5A43), onPrimary = Color.White,
            primaryContainer = Color(0xFFE4EFE8), onPrimaryContainer = Color(0xFF1E5A43),
            secondary = Color(0xFF5C6B4A), onSecondary = Color.White,
            secondaryContainer = Color(0xFFE4EFE8), onSecondaryContainer = Color(0xFF1E5A43),
            tertiary = Color(0xFFC9843B), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF3E2C4), onTertiaryContainer = Color(0xFF3A2A10),
            background = Color(0xFFF3EEE4), surface = Color(0xFFFFFDF8),
            surfaceLow = Color(0xFFF3EEE4), surfaceMid = Color(0xFFEBE4D6),
            surfaceHigh = Color(0xFFE4DCCE), surfaceHighest = Color(0xFFD9D0C0),
            onSurface = Color(0xFF1C241F), onSurfaceVariant = Color(0xFF4E574F),
            outline = Color(0xFF7A847A), outlineVariant = Color(0xFFD8D0C2),
        ),
        dark = scheme(
            primary = Color(0xFF1E5A43), onPrimary = Color.White,
            accent = Color(0xFFA8D4BE),
            primaryContainer = Color(0xFF24382E), onPrimaryContainer = Color(0xFFA8D4BE),
            secondary = Color(0xFFC4BBA8), onSecondary = Color(0xFF161410),
            secondaryContainer = Color(0xFF2A2820), onSecondaryContainer = Color(0xFFE8E0D2),
            tertiary = Color(0xFFC9843B), onTertiary = Color.White,
            tertiaryContainer = Color(0xFF3A2A18), onTertiaryContainer = Color(0xFFF3E2C4),
            background = Color(0xFF161410), surface = Color(0xFF221F1A),
            surfaceLow = Color(0xFF161410), surfaceMid = Color(0xFF2A261F),
            surfaceHigh = Color(0xFF322E26), surfaceHighest = Color(0xFF3A352C),
            onSurface = Color(0xFFF3EEE4), onSurfaceVariant = Color(0xFFB7B0A4),
            outline = Color(0xFF8A8378), outlineVariant = Color(0xFF3A352C),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        ),
        waveformLight = Color(0xFFE4EFE8),
        waveformDark = Color(0xFF1C2420),
    )

private val DawnPalette =
    WingmarkPaletteColors(
        light = scheme(
            primary = Color(0xFFB85C38), onPrimary = Color.White,
            primaryContainer = Color(0xFFF6D9CC), onPrimaryContainer = Color(0xFF3C180C),
            secondary = Color(0xFF8A6244), onSecondary = Color.White,
            secondaryContainer = Color(0xFFF0E0D2), onSecondaryContainer = Color(0xFF2C1C12),
            tertiary = Color(0xFF3F6F78), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD3E6EA), onTertiaryContainer = Color(0xFF123038),
            background = Color(0xFFFBF4EC), surface = Color(0xFFFFF9F3),
            surfaceLow = Color(0xFFF6EBDF), surfaceMid = Color(0xFFEFE1D2),
            surfaceHigh = Color(0xFFE6D5C3), surfaceHighest = Color(0xFFDCC8B3),
            onSurface = Color(0xFF241C18), onSurfaceVariant = Color(0xFF5A4C44),
            outline = Color(0xFF8A7A70), outlineVariant = Color(0xFFDCCFC4),
        ),
        dark = scheme(
            primary = Color(0xFFB85C38), onPrimary = Color.White,
            accent = Color(0xFFF0B8A4),
            primaryContainer = Color(0xFF4A2A1C), onPrimaryContainer = Color(0xFFF6D9CC),
            secondary = Color(0xFFE2C2A8), onSecondary = Color(0xFF1C1612),
            secondaryContainer = Color(0xFF3A2C24), onSecondaryContainer = Color(0xFFF0E0D2),
            tertiary = Color(0xFFC9843B), onTertiary = Color.White,
            tertiaryContainer = Color(0xFF3A2A18), onTertiaryContainer = Color(0xFFF3E2C4),
            background = Color(0xFF1C1612), surface = Color(0xFF2A221C),
            surfaceLow = Color(0xFF1C1612), surfaceMid = Color(0xFF322820),
            surfaceHigh = Color(0xFF3A2E26), surfaceHighest = Color(0xFF44362C),
            onSurface = Color(0xFFFBF4EE), onSurfaceVariant = Color(0xFFC7B8AE),
            outline = Color(0xFF9A8C82), outlineVariant = Color(0xFF3A2E26),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        ),
        waveformLight = Color(0xFFF8E6DC),
        waveformDark = Color(0xFF2A1C16),
    )

private val NorthPalette =
    WingmarkPaletteColors(
        light = scheme(
            primary = Color(0xFF1F6F78), onPrimary = Color.White,
            primaryContainer = Color(0xFFD0EBEE), onPrimaryContainer = Color(0xFF0C2C30),
            secondary = Color(0xFF4E6270), onSecondary = Color.White,
            secondaryContainer = Color(0xFFDCE4EA), onSecondaryContainer = Color(0xFF162028),
            tertiary = Color(0xFF3D5A80), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD6E2F0), onTertiaryContainer = Color(0xFF142438),
            background = Color(0xFFF3F6F8), surface = Color(0xFFFBFCFD),
            surfaceLow = Color(0xFFEAF0F3), surfaceMid = Color(0xFFE1E8EC),
            surfaceHigh = Color(0xFFD6E0E6), surfaceHighest = Color(0xFFC9D5DC),
            onSurface = Color(0xFF172026), onSurfaceVariant = Color(0xFF4A5962),
            outline = Color(0xFF73828C), outlineVariant = Color(0xFFC5D0D6),
        ),
        dark = scheme(
            primary = Color(0xFF1F6F78), onPrimary = Color.White,
            accent = Color(0xFF8ED4DC),
            primaryContainer = Color(0xFF1C3C42), onPrimaryContainer = Color(0xFFD0EBEE),
            secondary = Color(0xFFB7C6D0), onSecondary = Color(0xFF141A1E),
            secondaryContainer = Color(0xFF243038), onSecondaryContainer = Color(0xFFDCE4EA),
            tertiary = Color(0xFFC9843B), onTertiary = Color.White,
            tertiaryContainer = Color(0xFF3A2A18), onTertiaryContainer = Color(0xFFF3E2C4),
            background = Color(0xFF141A1E), surface = Color(0xFF1E262C),
            surfaceLow = Color(0xFF141A1E), surfaceMid = Color(0xFF243038),
            surfaceHigh = Color(0xFF2C3840), surfaceHighest = Color(0xFF344048),
            onSurface = Color(0xFFF2F7F9), onSurfaceVariant = Color(0xFFB7C4CC),
            outline = Color(0xFF84939C), outlineVariant = Color(0xFF2C3840),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        ),
        waveformLight = Color(0xFFDCEEF0),
        waveformDark = Color(0xFF162428),
    )

private val InkPalette =
    WingmarkPaletteColors(
        light = scheme(
            primary = Color(0xFF2C333A), onPrimary = Color.White,
            primaryContainer = Color(0xFFE4E0D8), onPrimaryContainer = Color(0xFF1A1E22),
            secondary = Color(0xFF6A5A3A), onSecondary = Color.White,
            secondaryContainer = Color(0xFFEDE4D0), onSecondaryContainer = Color(0xFF241C10),
            tertiary = Color(0xFFC4922A), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF6E6C0), onTertiaryContainer = Color(0xFF3A2A08),
            background = Color(0xFFF4F1EA), surface = Color(0xFFFBFAF6),
            surfaceLow = Color(0xFFEFEBE3), surfaceMid = Color(0xFFE6E1D7),
            surfaceHigh = Color(0xFFDCD6CA), surfaceHighest = Color(0xFFD0C9BB),
            onSurface = Color(0xFF1A1C1E), onSurfaceVariant = Color(0xFF4E5256),
            outline = Color(0xFF7A7E82), outlineVariant = Color(0xFFD0CBC0),
        ),
        dark = scheme(
            primary = Color(0xFF2C333A), onPrimary = Color.White,
            accent = Color(0xFFE8C36A),
            primaryContainer = Color(0xFF3A3420), onPrimaryContainer = Color(0xFFF6E6C0),
            secondary = Color(0xFFD0C4A8), onSecondary = Color(0xFF161514),
            secondaryContainer = Color(0xFF2E2C28), onSecondaryContainer = Color(0xFFEDE4D0),
            tertiary = Color(0xFFC4922A), onTertiary = Color.White,
            tertiaryContainer = Color(0xFF3A2A08), onTertiaryContainer = Color(0xFFF6E6C0),
            background = Color(0xFF161514), surface = Color(0xFF242220),
            surfaceLow = Color(0xFF161514), surfaceMid = Color(0xFF2C2A28),
            surfaceHigh = Color(0xFF343230), surfaceHighest = Color(0xFF3C3A38),
            onSurface = Color(0xFFF6F4EE), onSurfaceVariant = Color(0xFFC4C0B8),
            outline = Color(0xFF8E9094), outlineVariant = Color(0xFF343230),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        ),
        waveformLight = Color(0xFFF3EBD6),
        waveformDark = Color(0xFF242018),
    )

private val CappuccinoPalette =
    WingmarkPaletteColors(
        light = scheme(
            primary = Color(0xFF8A5A3A), onPrimary = Color.White,
            primaryContainer = Color(0xFFF0DCC8), onPrimaryContainer = Color(0xFF3A2214),
            secondary = Color(0xFF7A624C), onSecondary = Color.White,
            secondaryContainer = Color(0xFFEADCCE), onSecondaryContainer = Color(0xFF2C2018),
            tertiary = Color(0xFFB07A45), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF6E4CC), onTertiaryContainer = Color(0xFF3A2810),
            background = Color(0xFFF7F0E6), surface = Color(0xFFFFF9F2),
            surfaceLow = Color(0xFFF3E8DA), surfaceMid = Color(0xFFEBDCCB),
            surfaceHigh = Color(0xFFE2D0BC), surfaceHighest = Color(0xFFD6C2AC),
            onSurface = Color(0xFF2A211C), onSurfaceVariant = Color(0xFF5C4E44),
            outline = Color(0xFF8A786A), outlineVariant = Color(0xFFDCCFBF),
        ),
        dark = scheme(
            primary = Color(0xFF8A5A3A), onPrimary = Color.White,
            accent = Color(0xFFE2B48A),
            primaryContainer = Color(0xFF3E2C20), onPrimaryContainer = Color(0xFFF0DCC8),
            secondary = Color(0xFFD8C2AE), onSecondary = Color(0xFF1C1714),
            secondaryContainer = Color(0xFF322820), onSecondaryContainer = Color(0xFFEADCCE),
            tertiary = Color(0xFFC9843B), onTertiary = Color.White,
            tertiaryContainer = Color(0xFF3A2A18), onTertiaryContainer = Color(0xFFF3E2C4),
            background = Color(0xFF1C1714), surface = Color(0xFF2A231E),
            surfaceLow = Color(0xFF1C1714), surfaceMid = Color(0xFF322820),
            surfaceHigh = Color(0xFF3A2E26), surfaceHighest = Color(0xFF44362C),
            onSurface = Color(0xFFFBF4EE), onSurfaceVariant = Color(0xFFC8B8AA),
            outline = Color(0xFFB0A094), outlineVariant = Color(0xFF3A2E26),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        ),
        waveformLight = Color(0xFFF3E6D6),
        waveformDark = Color(0xFF2A221C),
    )

private val BerryPalette =
    WingmarkPaletteColors(
        light = scheme(
            primary = Color(0xFF6B3A6E), onPrimary = Color.White,
            primaryContainer = Color(0xFFF0D8F2), onPrimaryContainer = Color(0xFF2C1230),
            secondary = Color(0xFF6A5468), onSecondary = Color.White,
            secondaryContainer = Color(0xFFE8DCE8), onSecondaryContainer = Color(0xFF241C26),
            tertiary = Color(0xFF8A4A3A), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF6DCD4), onTertiaryContainer = Color(0xFF3A1810),
            background = Color(0xFFF7F1F6), surface = Color(0xFFFFF8FC),
            surfaceLow = Color(0xFFF1E7F0), surfaceMid = Color(0xFFE8DCE7),
            surfaceHigh = Color(0xFFDDD0DC), surfaceHighest = Color(0xFFD0C2D0),
            onSurface = Color(0xFF241C26), onSurfaceVariant = Color(0xFF564C58),
            outline = Color(0xFF847888), outlineVariant = Color(0xFFD4C8D4),
        ),
        dark = scheme(
            primary = Color(0xFF6B3A6E), onPrimary = Color.White,
            accent = Color(0xFFE0B0E4),
            primaryContainer = Color(0xFF3A243C), onPrimaryContainer = Color(0xFFF0D8F2),
            secondary = Color(0xFFD0C0D0), onSecondary = Color(0xFF18141A),
            secondaryContainer = Color(0xFF2E2630), onSecondaryContainer = Color(0xFFE8DCE8),
            tertiary = Color(0xFFC9843B), onTertiary = Color.White,
            tertiaryContainer = Color(0xFF3A2A18), onTertiaryContainer = Color(0xFFF3E2C4),
            background = Color(0xFF18141A), surface = Color(0xFF261F28),
            surfaceLow = Color(0xFF18141A), surfaceMid = Color(0xFF2E2630),
            surfaceHigh = Color(0xFF362C38), surfaceHighest = Color(0xFF3E3440),
            onSurface = Color(0xFFF8F2F8), onSurfaceVariant = Color(0xFFC8BCC8),
            outline = Color(0xFFA898A8), outlineVariant = Color(0xFF362C38),
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
        ),
        waveformLight = Color(0xFFF3E4F4),
        waveformDark = Color(0xFF2A202C),
    )
