package com.wingmark.app.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.data.ThemeMode
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkSegmentedControl
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkTheme

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    SettingsContent(
        themeMode = themeMode,
        onThemeMode = viewModel::setThemeMode,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@Composable
fun SettingsContent(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Настройки",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(WingmarkTheme.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WingmarkListGroup(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    WingmarkText(
                        text = "Светлая или тёмная",
                        style = WingmarkTheme.typography.titleMedium,
                    )
                    WingmarkText(
                        text = "Одна тема Wingmark. В режиме «Система» яркость как на телефоне.",
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
                    )
                    WingmarkSegmentedControl(
                        options = listOf(
                            ThemeMode.SYSTEM to "Система",
                            ThemeMode.LIGHT to "Светлая",
                            ThemeMode.DARK to "Тёмная",
                        ),
                        selected = themeMode,
                        onSelected = onThemeMode,
                    )
                }
            }
            WingmarkListGroup(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    WingmarkText(
                        text = "Данные и сеть",
                        style = WingmarkTheme.typography.titleMedium,
                    )
                    WingmarkText(
                        text = "Журнал хранится только на этом телефоне. Интернет нужен для карты, фото, справки Wikipedia, погоды и распознавания пения. Платных ключей нет.",
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}
