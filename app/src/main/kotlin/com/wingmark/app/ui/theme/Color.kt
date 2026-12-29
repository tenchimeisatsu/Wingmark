package com.wingmark.app.ui.theme

import androidx.compose.ui.graphics.Color
import com.wingmark.app.data.ThemePalette

val WingmarkLightColorScheme: WingmarkColorScheme
    get() = wingmarkPaletteColors(ThemePalette.FIELD).light

val WingmarkDarkColorScheme: WingmarkColorScheme
    get() = wingmarkPaletteColors(ThemePalette.FIELD).dark

val SoundWaveformStripLight: Color
    get() = wingmarkPaletteColors(ThemePalette.FIELD).waveformLight

val SoundWaveformStripDark: Color
    get() = wingmarkPaletteColors(ThemePalette.FIELD).waveformDark
