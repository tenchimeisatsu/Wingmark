package com.wingmark.app.ui.sighting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkTextField
import com.wingmark.app.ui.components.WingmarkTonalButton
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter =
    DateTimeFormatter
        .ofPattern("d MMM yyyy", Locale("ru"))
        .withZone(ZoneId.systemDefault())

private val timeFormatter =
    DateTimeFormatter
        .ofPattern("HH:mm", Locale("ru"))
        .withZone(ZoneId.systemDefault())

@Composable
fun SaveSightingForm(
    uiState: SaveSightingUiState,
    onNoteChange: (String) -> Unit,
    onPlaceLabelChange: (String) -> Unit,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRetryLocation: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    showSpeciesSummary: Boolean = true,
    hasLocationPermission: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        WingmarkText(
            text =
                if (uiState.isEditing) {
                    "Изменить встречу"
                } else {
                    "Новая встреча"
                },
            style = WingmarkTheme.typography.titleLarge,
        )
        if (showSpeciesSummary) {
            WingmarkText(
                "Вид",
                style = WingmarkTheme.typography.labelLarge,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
            WingmarkTextField(
                value = uiState.commonNameRu,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth(),
            )
            WingmarkText(
                text = uiState.scientificName,
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        WingmarkText(
            "Дата и время",
            style = WingmarkTheme.typography.labelLarge,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WingmarkSecondaryButton(
                text =
                    dateFormatter.format(
                        Instant.ofEpochMilli(uiState.observedAtEpochMillis),
                    ),
                onClick = onPickDate,
                modifier = Modifier.weight(1.2f),
                fillMaxWidth = false,
            )
            WingmarkSecondaryButton(
                text =
                    timeFormatter.format(
                        Instant.ofEpochMilli(uiState.observedAtEpochMillis),
                    ),
                onClick = onPickTime,
                modifier = Modifier.weight(0.8f),
                fillMaxWidth = false,
            )
        }
        val locationHint =
            when (val location = uiState.location) {
                SightingLocationUi.Loading -> "Определяем место…"
                SightingLocationUi.PermissionDenied -> "Нет доступа к геолокации"
                SightingLocationUi.Unavailable -> "Место не определилось. Можно вписать название."
                is SightingLocationUi.Coordinates ->
                    formatFormCoordinates(location.latitude, location.longitude)
            }
        WingmarkText(
            "Место",
            style = WingmarkTheme.typography.labelLarge,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        WingmarkText(
            text = "При сети точка может уйти в поиск названия места и в прогноз погоды.",
            style = WingmarkTheme.typography.bodySmall,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        WingmarkTextField(
            value = uiState.placeLabel,
            onValueChange = onPlaceLabelChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = locationHint,
        )
        if (uiState.location is SightingLocationUi.Coordinates) {
            WingmarkText(
                text = locationHint,
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
        if (uiState.location is SightingLocationUi.PermissionDenied) {
            WingmarkTonalButton(
                text = "Разрешить геолокацию",
                onClick = onRequestLocationPermission,
            )
        }
        if (uiState.location is SightingLocationUi.Unavailable && hasLocationPermission) {
            WingmarkTonalButton(
                text = "Найти место снова",
                onClick = onRetryLocation,
            )
        }
        WingmarkText(
            "Заметка",
            style = WingmarkTheme.typography.labelLarge,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        WingmarkTextField(
            value = uiState.note,
            onValueChange = onNoteChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = false,
            minLines = 2,
        )
        uiState.errorMessage?.let { message ->
            WingmarkText(
                text = message,
                color = WingmarkTheme.colors.error,
                style = WingmarkTheme.typography.bodySmall,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WingmarkSecondaryButton(
                text = "Отмена",
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                enabled = !uiState.isSaving,
                fillMaxWidth = false,
            )
            WingmarkPrimaryButton(
                text = if (uiState.isSaving) "Сохраняем…" else "Сохранить",
                onClick = onSave,
                modifier = Modifier.weight(1f),
                enabled = uiState.canSave && !uiState.isSaving,
                loading = uiState.isSaving,
                fillMaxWidth = false,
            )
        }
    }
}

internal fun formatFormCoordinates(
    latitude: Double,
    longitude: Double,
): String = "%.5f, %.5f".format(Locale.US, latitude, longitude)
