package com.wingmark.app.ui.more
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkLinearProgress
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.catalog.CatalogPackException
import com.wingmark.app.domain.repository.CatalogPackStatus
import kotlin.math.roundToInt

@Composable
fun CatalogPackScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogPackViewModel = hiltViewModel(),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        WingmarkDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = "Удалить скачанный справочник?",
            text =
                "С телефона пропадут картинки и подробные описания. " +
                    "Краткий текст останется из версии в приложении.",
            confirmLabel = "Удалить",
            onConfirm = {
                showDeleteDialog = false
                viewModel.removePack()
            },
            onDismiss = { showDeleteDialog = false },
            confirmDestructive = true,
        )
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Справочник",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CatalogStatusSection(status = status)

            if (status.downloadInProgress) {
                if (status.downloadProgress != null) {
                    WingmarkLinearProgress(
                        progress = { status.downloadProgress!! },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    WingmarkLinearProgress(
                        progress = { 0.35f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (!status.fullPackInstalled && !status.downloadInProgress) {
                WingmarkPrimaryButton(
                    text =
                        if (status.packUrlConfigured) {
                            "Скачать справочник"
                        } else {
                            "Скачать фото птиц"
                        },
                    onClick = viewModel::downloadPack,
                )
                if (!status.packUrlConfigured) {
                    WingmarkText(
                        text =
                            "Список видов уже в приложении. По Wi‑Fi или LTE фото подтянутся " +
                                "из Wikipedia и сохранятся на телефон для офлайна.",
                        style = WingmarkTheme.typography.bodySmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                }
            }

            if (status.fullPackInstalled && !status.downloadInProgress) {
                WingmarkSecondaryButton(
                    text = "Удалить загруженные файлы",
                    onClick = { showDeleteDialog = true },
                )
            }
        }
    }
}

@Composable
private fun CatalogStatusSection(status: CatalogPackStatus) {
    val sourceLabel =
        when {
            status.illustrationCount > 0 ->
                "Фото на устройстве: ${status.illustrationCount} из ${status.speciesCount}"
            status.speciesCount > 0 -> "Справочник без локальных фото"
            else -> "Справочник ещё не загружен"
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WingmarkText(text = sourceLabel, style = WingmarkTheme.typography.titleMedium)
        WingmarkText(
            text = "Версия: ${status.catalogVersion ?: "—"}",
            style = WingmarkTheme.typography.bodyLarge,
        )
        WingmarkText(
            text = "Видов в базе: ${status.speciesCount}",
            style = WingmarkTheme.typography.bodyLarge,
        )
        WingmarkText(
            text = "Размер на диске: ${formatSize(status.installedSizeBytes)}",
            style = WingmarkTheme.typography.bodyLarge,
        )
        status.lastError?.let { error ->
            WingmarkText(
                text = errorMessage(error),
                color = WingmarkTheme.colors.error,
                style = WingmarkTheme.typography.bodyMedium,
            )
        }
        if (status.downloadInProgress && status.downloadProgress == null) {
            WingmarkLoadingIndicator()
        }
    }
}

private fun errorMessage(error: CatalogPackException): String =
    when (error) {
        CatalogPackException.NoNetwork -> "Нет подключения к интернету"
        CatalogPackException.UrlNotConfigured -> "URL пакета не настроен"
        CatalogPackException.Sha256NotConfigured -> "SHA-256 пакета не настроен"
        is CatalogPackException.DownloadFailed -> "Ошибка загрузки: ${error.message}"
        is CatalogPackException.Sha256Mismatch -> "Контрольная сумма не совпала — файл повреждён"
    }

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "0 МБ"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 10) {
        "${mb.roundToInt()} МБ"
    } else {
        String.format("%.1f МБ", mb)
    }
}
