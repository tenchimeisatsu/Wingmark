package com.wingmark.app.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.data.ThemeMode
import com.wingmark.app.data.ThemePalette
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkSegmentedControl
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.app.ui.theme.wingmarkPaletteColors

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val themePalette by viewModel.themePalette.collectAsStateWithLifecycle()
    SettingsContent(
        themeMode = themeMode,
        themePalette = themePalette,
        onThemeMode = viewModel::setThemeMode,
        onThemePalette = viewModel::setThemePalette,
        onNavigateBack = onNavigateBack,
        modifier = modifier,
    )
}

@Composable
fun SettingsContent(
    themeMode: ThemeMode,
    themePalette: ThemePalette,
    onThemeMode: (ThemeMode) -> Unit,
    onThemePalette: (ThemePalette) -> Unit,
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
                    .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WingmarkListGroup(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WingmarkText(
                        text = "Цветовая схема",
                        style = WingmarkTheme.typography.titleMedium,
                        color = WingmarkTheme.colors.onSurface,
                    )
                    ThemePalette.entries.forEach { palette ->
                        PaletteChoiceRow(
                            palette = palette,
                            selected = palette == themePalette,
                            onClick = { onThemePalette(palette) },
                        )
                    }
                }
            }
            WingmarkListGroup(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    WingmarkText(
                        text = "Тема",
                        style = WingmarkTheme.typography.titleMedium,
                        color = WingmarkTheme.colors.onSurface,
                    )
                    WingmarkSegmentedControl(
                        options = listOf(
                            ThemeMode.SYSTEM to "Системная",
                            ThemeMode.LIGHT to "Светлая",
                            ThemeMode.DARK to "Тёмная",
                        ),
                        selected = themeMode,
                        onSelected = onThemeMode,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
            WingmarkListGroup(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    WingmarkText(
                        text = "Данные",
                        style = WingmarkTheme.typography.titleMedium,
                        color = WingmarkTheme.colors.onSurface,
                    )
                    WingmarkText(
                        text = "Журнал хранится только на этом телефоне. Сеть нужна для карты, фотографий, справки, погоды и определения по пению.",
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteChoiceRow(
    palette: ThemePalette,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val preview = wingmarkPaletteColors(palette).light
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(WingmarkTheme.shapes.medium)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) WingmarkTheme.colors.primary else WingmarkTheme.colors.outlineVariant,
                shape = WingmarkTheme.shapes.medium,
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(16.dp).clip(CircleShape).background(preview.primary))
            Box(Modifier.size(16.dp).clip(CircleShape).background(preview.tertiary))
            Box(Modifier.size(16.dp).clip(CircleShape).background(preview.surfaceContainerHigh))
        }
        Column(modifier = Modifier.weight(1f)) {
            WingmarkText(text = palette.titleRu, style = WingmarkTheme.typography.titleSmall)
            WingmarkText(
                text = palette.subtitleRu,
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
    }
}
