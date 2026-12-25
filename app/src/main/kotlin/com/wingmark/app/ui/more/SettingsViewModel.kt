package com.wingmark.app.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.data.AppPreferences
import com.wingmark.app.data.ThemeMode
import com.wingmark.app.data.ThemePalette
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val appPreferences: AppPreferences,
    ) : ViewModel() {
        val themeMode: StateFlow<ThemeMode> =
            appPreferences.themeMode.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ThemeMode.SYSTEM,
            )

        val themePalette: StateFlow<ThemePalette> =
            appPreferences.themePalette.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ThemePalette.FIELD,
            )

        fun setThemeMode(mode: ThemeMode) {
            viewModelScope.launch {
                appPreferences.setThemeMode(mode)
            }
        }

        fun setThemePalette(palette: ThemePalette) {
            viewModelScope.launch {
                appPreferences.setThemePalette(palette)
            }
        }
    }
