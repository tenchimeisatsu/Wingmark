package com.wingmark.app.ui.library
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkDivider
import com.wingmark.app.ui.components.WingmarkInfoDialog
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.theme.WingmarkDimens
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.sighting.SaveSightingSheet
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.WeatherSnapshot
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val detailDateTimeFormatter =
    DateTimeFormatter
        .ofPattern("d MMMM yyyy, HH:mm", Locale("ru"))
        .withZone(ZoneId.systemDefault())

@Composable
fun SightingDetailScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SightingDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }

    if (showEditSheet && uiState.sighting != null) {
        SaveSightingSheet(
            editSightingId = uiState.sighting!!.id,
            onDismiss = { showEditSheet = false },
            onSaved = {
                showEditSheet = false
                viewModel.refresh()
            },
        )
    }

    if (showDeleteDialog) {
        WingmarkDialog(
            onDismissRequest = {
                if (!uiState.isDeleting) {
                    showDeleteDialog = false
                    viewModel.clearDeleteError()
                }
            },
            title = "Удалить наблюдение?",
            text = "Запись исчезнет из журнала без возможности вернуть.",
            confirmLabel = if (uiState.isDeleting) "Удаление…" else "Удалить",
            onConfirm = {
                viewModel.delete {
                    showDeleteDialog = false
                    onNavigateBack()
                }
            },
            confirmEnabled = !uiState.isDeleting,
            confirmDestructive = true,
            onDismiss = {
                showDeleteDialog = false
                viewModel.clearDeleteError()
            },
        )
    }

    uiState.deleteError?.let { message ->
        WingmarkInfoDialog(
            onDismissRequest = { viewModel.clearDeleteError() },
            title = "Ошибка",
            text = message,
        )
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = uiState.species?.commonNameRu ?: "Наблюдение",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        SightingDetailBody(
            innerPadding = innerPadding,
            uiState = uiState,
            onEdit = { showEditSheet = true },
            onDelete = { showDeleteDialog = true },
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun SightingDetailBody(
    innerPadding: PaddingValues,
    uiState: SightingDetailUiState,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onNavigateBack: () -> Unit = {},
) {
    when {
        uiState.isLoading -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WingmarkLoadingIndicator()
            }
        }
        uiState.sighting == null -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WingmarkText(
                    text = "Наблюдение не найдено",
                    style = WingmarkTheme.typography.titleMedium,
                )
                WingmarkSecondaryButton(
                    text = "Назад",
                    onClick = onNavigateBack,
                    modifier = Modifier.padding(top = 16.dp),
                    fillMaxWidth = false,
                )
            }
        }
        else -> {
            SightingDetailContent(
                sighting = uiState.sighting,
                speciesScientificName = uiState.species?.scientificName,
                weather = uiState.weather,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                onEdit = onEdit,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun SightingDetailContent(
    sighting: Sighting,
    speciesScientificName: String?,
    weather: WeatherSnapshot?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(WingmarkTheme.screenHorizontal)) {
        WingmarkListGroup {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        DetailSection(title = "Дата и время") {
            WingmarkText(
                text = detailDateTimeFormatter.format(Instant.ofEpochMilli(sighting.observedAtEpoch)),
                style = WingmarkTheme.typography.bodyLarge,
            )
        }
        DetailSection(title = "Место") {
            val placeLine =
                sighting.placeLabel.takeIf { it.isNotBlank() }
                    ?: if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                        formatCoordinates(sighting.latitude, sighting.longitude)
                    } else {
                        "Не указано"
                    }
            WingmarkText(
                text = placeLine,
                style = WingmarkTheme.typography.bodyLarge,
            )
            if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WingmarkIcon(
                        imageVector = Icons.Outlined.Map,
                        contentDescription = null,
                        tint = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    WingmarkText(
                        text = "Карта появится в одном из следующих обновлений.",
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
        DetailSection(title = "Погода") {
            val weatherLine =
                weather?.let { snapshot ->
                    "%.0f °C, облачность %d%%, ветер %.1f м/с".format(
                        Locale.US,
                        snapshot.tempC,
                        snapshot.cloudCoverPct,
                        snapshot.windMs,
                    )
                }
                    ?: if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                        "Подтянется, когда появится интернет"
                    } else {
                        "Нужны координаты встречи"
                    }
            WingmarkText(
                text = weatherLine,
                style = WingmarkTheme.typography.bodyLarge,
                color =
                    if (weather == null) {
                        WingmarkTheme.colors.onSurfaceVariant
                    } else {
                        WingmarkTheme.colors.onSurface
                    },
            )
        }
        if (sighting.note.isNotBlank()) {
            DetailSection(title = "Заметка") {
                WingmarkText(
                    text = sighting.note,
                    style = WingmarkTheme.typography.bodyLarge,
                )
            }
        }
        DetailSection(title = "Определение") {
            WingmarkText(
                text = idSourceLabel(sighting.idSource),
                style = WingmarkTheme.typography.bodyLarge,
            )
            sighting.idConfidence?.let { confidence ->
                WingmarkText(
                    text = "Уверенность: ${(confidence * 100).toInt()}%",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (!sighting.audioFilePath.isNullOrBlank()) {
            DetailSection(title = "Аудио") {
                WingmarkText(
                    text = "Аудио сохранено. Прослушивание добавим позже.",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                )
            }
        }
            }
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WingmarkSecondaryButton(
                text = "Удалить",
                onClick = onDelete,
                modifier = Modifier.weight(1f),
            )
            WingmarkPrimaryButton(
                text = "Редактировать",
                onClick = onEdit,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.padding(bottom = 20.dp)) {
        WingmarkText(
            text = title,
            style = WingmarkTheme.typography.titleSmall,
            color = WingmarkTheme.colors.primary,
        )
        WingmarkDivider(modifier = Modifier.padding(vertical = 8.dp))
        content()
    }
}

private fun idSourceLabel(source: IdSource): String =
    when (source) {
        IdSource.MANUAL -> "Вручную"
        IdSource.BIRDNET -> "По голосу"
    }

private fun formatCoordinates(
    latitude: Double,
    longitude: Double,
): String = "%.5f, %.5f".format(Locale.US, latitude, longitude)
