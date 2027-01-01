package com.wingmark.app.ui.more
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.wingmark.app.ui.components.CatalogLoadStatus
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkText
import kotlin.math.roundToInt

@Composable
fun CatalogPackScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogPackViewModel = hiltViewModel(),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        WingmarkDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = "Удалить скачанные фотографии?",
            text = "Фотографии пропадут с телефона. Список видов останется. Справка из Wikipedia снова будет открываться только при сети.",
            confirmLabel = "Удалить",
            onConfirm = {
                showDeleteDialog = false
                viewModel.removePack()
            },
            onDismiss = { showDeleteDialog = false },
            confirmDestructive = true,
        )
    }

    if (showUpdateDialog) {
        WingmarkDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = "Обновить фотографии справочника?",
            text =
                "Уже скачанные фотографии останутся, недостающие догрузятся. " +
                    "Загрузка продолжится в фоне: можно уйти с этого экрана.",
            confirmLabel = "Обновить",
            onConfirm = {
                showUpdateDialog = false
                viewModel.downloadPack()
            },
            onDismiss = { showUpdateDialog = false },
        )
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Фото справочника",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WingmarkListGroup {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    CatalogStatusSection(status = status)
                }
            }

            if (status.downloadInProgress) {
                Column(
                    modifier = Modifier.padding(horizontal = WingmarkTheme.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CatalogLoadStatus(
                        stage = status.downloadStage,
                        detail = status.downloadDetail,
                        progress = status.downloadProgress,
                    )
                    WingmarkText(
                        text = "Можно перейти на другой экран: загрузка не остановится.",
                        style = WingmarkTheme.typography.bodySmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                    WingmarkSecondaryButton(
                        text = "Остановить загрузку",
                        onClick = viewModel::cancelDownload,
                    )
                }
            }

            if (!status.downloadInProgress) {
                Column(
                    modifier = Modifier.padding(horizontal = WingmarkTheme.screenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    WingmarkPrimaryButton(
                        text =
                            when {
                                status.illustrationCount > 0 -> "Обновить фотографии"
                                else -> "Скачать фотографии"
                            },
                        onClick = {
                            if (status.illustrationCount > 0) {
                                showUpdateDialog = true
                            } else {
                                viewModel.downloadPack()
                            }
                        },
                    )
                    WingmarkText(
                        text = "Список видов уже в приложении. Фотографии лучше скачивать по Wi‑Fi.",
                        style = WingmarkTheme.typography.bodySmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                }
            }

            if (status.illustrationCount > 0 && !status.downloadInProgress) {
                WingmarkSecondaryButton(
                    text = "Удалить фотографии",
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.padding(horizontal = WingmarkTheme.screenHorizontal),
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
                "На телефоне ${status.illustrationCount} из ${status.speciesCount} фотографий"
            status.speciesCount > 0 -> "Фотографии ещё не скачаны"
            else -> "Список видов ещё не загрузился"
        }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WingmarkText(text = sourceLabel, style = WingmarkTheme.typography.titleMedium)
        WingmarkText(
            text = "${status.speciesCount} видов · на телефоне ${formatSize(status.installedSizeBytes)}",
            style = WingmarkTheme.typography.bodyMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        status.lastError?.let { error ->
            WingmarkText(
                text = errorMessage(error),
                color = WingmarkTheme.colors.error,
                style = WingmarkTheme.typography.bodyMedium,
            )
        }
    }
}

private fun errorMessage(error: CatalogPackException): String =
    when (error) {
        CatalogPackException.NoNetwork -> "Нет интернета. Подключитесь к сети и попробуйте ещё раз."
        CatalogPackException.UrlNotConfigured -> "Не удалось начать загрузку."
        CatalogPackException.Sha256NotConfigured -> "Не удалось начать загрузку."
        is CatalogPackException.DownloadFailed -> "Не удалось скачать. Проверьте сеть и попробуйте ещё раз."
        is CatalogPackException.Sha256Mismatch -> "Файл скачался с ошибкой. Попробуйте ещё раз."
    }

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "0 МБ"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 10) {
        "${mb.roundToInt()} МБ"
    } else {
        String.format("%.1f МБ", mb).replace('.', ',')
    }
}
