package com.wingmark.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.data.AppPreferences
import com.wingmark.app.data.ThemeMode
import com.wingmark.app.data.ThemePalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AppRootViewModel
    @Inject
    constructor(
        appPreferences: AppPreferences,
    ) : ViewModel() {
        /** `null` — настройки ещё не прочитаны из DataStore. */
        val firstRunCompleted: StateFlow<Boolean?> =
            appPreferences.firstRunCompleted.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null,
            )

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
    }
