package com.wingmark.app.ui.more
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkRadioRow
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.core.backup.BackupImportMode
import com.wingmark.core.backup.WingmarkBackupArtifacts

@Composable
fun ImportBackupScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportBackupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val openDocumentLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                viewModel.onArchiveSelected(uri)
            }
        }

    if (showConfirmDialog) {
        val preview = uiState.preview
        WingmarkDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = "Подтвердить импорт",
            text =
                when (uiState.importMode) {
                    BackupImportMode.REPLACE_ALL ->
                        "Все ${preview?.localSightingCount ?: 0} локальных наблюдений будут удалены " +
                            "и заменены ${preview?.sightingCount ?: 0} из архива."
                    BackupImportMode.MERGE_OVERWRITE_CONFLICTS ->
                        "Новые записи будут добавлены; ${preview?.conflictCount ?: 0} совпадений по ID " +
                            "будут перезаписаны."
                    BackupImportMode.MERGE_SKIP_CONFLICTS ->
                        "Новые записи будут добавлены; совпадения по ID (${preview?.conflictCount ?: 0}) " +
                            "будут пропущены."
                },
            confirmLabel = "Импортировать",
            onConfirm = {
                showConfirmDialog = false
                viewModel.importSelectedArchive()
            },
            onDismiss = { showConfirmDialog = false },
        )
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Импорт",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WingmarkText(
                text =
                    "Выберите файл ${WingmarkBackupArtifacts.FILE_EXTENSION} с копией журнала. " +
                        "Справочник скачивается отдельно.",
                style = WingmarkTheme.typography.bodyMedium,
            )

            ImportModeRow(
                title = "Добавить к текущему",
                subtitle = "Если запись уже есть — оставить вашу",
                selected = uiState.importMode == BackupImportMode.MERGE_SKIP_CONFLICTS,
                onSelect = { viewModel.setImportMode(BackupImportMode.MERGE_SKIP_CONFLICTS) },
            )
            ImportModeRow(
                title = "Добавить и обновить",
                subtitle = "Если запись уже есть — взять из файла",
                selected = uiState.importMode == BackupImportMode.MERGE_OVERWRITE_CONFLICTS,
                onSelect = { viewModel.setImportMode(BackupImportMode.MERGE_OVERWRITE_CONFLICTS) },
            )
            ImportModeRow(
                title = "Заменить журнал",
                subtitle = "Удалить все встречи на телефоне и загрузить из файла",
                selected = uiState.importMode == BackupImportMode.REPLACE_ALL,
                onSelect = { viewModel.setImportMode(BackupImportMode.REPLACE_ALL) },
            )

            when {
                uiState.isLoadingPreview -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WingmarkLoadingIndicator(size = 28.dp)
                        WingmarkText("Чтение архива…")
                    }
                }
                uiState.preview != null -> {
                    val preview = uiState.preview!!
                    WingmarkText(
                        text =
                            "Экспорт: ${preview.exportedAt}, приложение ${preview.appVersion}, " +
                                "список ${preview.catalogVersion}. " +
                                "Встреч в копии: ${preview.sightingCount}" +
                                (if (preview.includesAudio) " (с записями голоса)" else "") +
                                ". Одинаковых встреч: ${preview.conflictCount}.",
                        style = WingmarkTheme.typography.bodySmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                }
            }

            uiState.errorMessage?.let { message ->
                WingmarkText(text = message, color = WingmarkTheme.colors.error)
            }
            uiState.successMessage?.let { message ->
                WingmarkText(text = message, color = WingmarkTheme.colors.primary)
            }

            WingmarkSecondaryButton(
                text = "Выбрать копию",
                onClick = { openDocumentLauncher.launch(arrayOf(WingmarkBackupArtifacts.MIME_TYPE, "*/*")) },
                enabled = !uiState.isImporting && !uiState.isLoadingPreview,
            )

            WingmarkPrimaryButton(
                text = if (uiState.isImporting) "Импорт…" else "Импортировать",
                onClick = { showConfirmDialog = true },
                enabled =
                    uiState.preview != null &&
                        !uiState.isImporting &&
                        !uiState.isLoadingPreview,
                loading = uiState.isImporting,
            )
        }
    }
}

@Composable
private fun ImportModeRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    WingmarkRadioRow(
        label = title,
        subtitle = subtitle,
        selected = selected,
        onClick = onSelect,
    )
}
