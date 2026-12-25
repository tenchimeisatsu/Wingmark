package com.wingmark.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wingmark_settings",
)

@Singleton
class AppPreferences
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        val themeMode: Flow<ThemeMode> =
            context.settingsDataStore.data.map { prefs ->
                ThemeMode.fromStorage(prefs[THEME_MODE])
            }

        val themePalette: Flow<ThemePalette> =
            context.settingsDataStore.data.map { prefs ->
                ThemePalette.fromStorage(prefs[THEME_PALETTE])
            }

        val firstRunCompleted: Flow<Boolean> =
            context.settingsDataStore.data.map { prefs ->
                prefs[FIRST_RUN_COMPLETED] ?: false
            }

        val catalogVersion: Flow<String?> =
            context.settingsDataStore.data.map { prefs ->
                prefs[CATALOG_VERSION]
            }

        val catalogDownloadCompleted: Flow<Boolean> =
            context.settingsDataStore.data.map { prefs ->
                prefs[CATALOG_DOWNLOAD_COMPLETED] ?: false
            }

        suspend fun setThemeMode(mode: ThemeMode) {
            context.settingsDataStore.edit { prefs ->
                prefs[THEME_MODE] = mode.storageValue
            }
        }

        suspend fun setThemePalette(palette: ThemePalette) {
            context.settingsDataStore.edit { prefs ->
                prefs[THEME_PALETTE] = palette.storageValue
            }
        }

        suspend fun setFirstRunCompleted(completed: Boolean) {
            context.settingsDataStore.edit { prefs ->
                prefs[FIRST_RUN_COMPLETED] = completed
            }
        }

        suspend fun setCatalogVersion(version: String) {
            context.settingsDataStore.edit { prefs ->
                prefs[CATALOG_VERSION] = version
            }
        }

        suspend fun isCatalogImported(): Boolean =
            context.settingsDataStore.data
                .map { prefs -> prefs[CATALOG_IMPORTED] ?: false }
                .first()

        suspend fun setCatalogImported(imported: Boolean) {
            context.settingsDataStore.edit { prefs ->
                prefs[CATALOG_IMPORTED] = imported
            }
        }

        suspend fun isCatalogDownloadCompleted(): Boolean =
            context.settingsDataStore.data
                .map { prefs -> prefs[CATALOG_DOWNLOAD_COMPLETED] ?: false }
                .first()

        suspend fun setCatalogDownloadCompleted(completed: Boolean) {
            context.settingsDataStore.edit { prefs ->
                prefs[CATALOG_DOWNLOAD_COMPLETED] = completed
            }
        }

        suspend fun getCatalogVersionOrNull(): String? =
            context.settingsDataStore.data.map { prefs -> prefs[CATALOG_VERSION] }.first()

        companion object {
            val THEME_MODE = stringPreferencesKey("theme_mode")
            val THEME_PALETTE = stringPreferencesKey("theme_palette")
            val FIRST_RUN_COMPLETED = booleanPreferencesKey("first_run_completed")
            val CATALOG_VERSION = stringPreferencesKey("catalog_version")
            val CATALOG_IMPORTED = booleanPreferencesKey("catalog_imported")
            val CATALOG_DOWNLOAD_COMPLETED = booleanPreferencesKey("catalog_download_completed")
        }
    }
