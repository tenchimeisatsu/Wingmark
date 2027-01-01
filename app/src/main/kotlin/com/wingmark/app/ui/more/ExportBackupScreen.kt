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
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkRadioRow
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.core.backup.WingmarkBackupArtifacts
import kotlin.math.roundToInt

@Composable
fun ExportBackupScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExportBackupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val createDocumentLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument(WingmarkBackupArtifacts.MIME_TYPE),
        ) { uri ->
            if (uri != null) {
                viewModel.exportTo(uri)
            }
        }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Сохранить копию",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WingmarkText(
                text =
                    "Сохраните копию журнала в файл ${WingmarkBackupArtifacts.FILE_EXTENSION}. " +
                        "Справочник в этот файл не входит.",
                style = WingmarkTheme.typography.bodyMedium,
            )

            ExportModeRow(
                title = "Без записей пения",
                subtitle = "Встречи, места, заметки и свои фото",
                selected = !uiState.includeAudio,
                onSelect = { viewModel.setIncludeAudio(false) },
            )
            ExportModeRow(
                title = "С записями пения",
                subtitle = "Свои фото тоже попадут в копию. Если записи есть, они тоже сохранятся",
                selected = uiState.includeAudio,
                onSelect = { viewModel.setIncludeAudio(true) },
            )

            when {
                uiState.isLoadingPreview -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WingmarkLoadingIndicator(size = 28.dp)
                        WingmarkText("Готовим копию…")
                    }
                }
                uiState.preview != null -> {
                    val preview = uiState.preview!!
                    WingmarkText(
                        text =
                            "Встреч: ${preview.sightingCount}. " +
                                "Своих фото: ${preview.photoFileCount}. " +
                                "Записей пения: ${preview.audioFileCount}. " +
                                "Примерный размер: ${formatMegabytes(preview.estimatedBytes)} МБ",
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

            WingmarkPrimaryButton(
                text = if (uiState.isExporting) "Сохраняем…" else "Сохранить копию",
                onClick = { createDocumentLauncher.launch(viewModel.suggestedFileName()) },
                enabled = !uiState.isExporting && !uiState.isLoadingPreview,
                loading = uiState.isExporting,
            )
        }
    }
}

@Composable
private fun ExportModeRow(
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

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    val rounded = ((mb.coerceAtLeast(0.05)) * 10).roundToInt() / 10.0
    return rounded.toString().replace('.', ',')
}
