package com.wingmark.app.ui.onboarding
import com.wingmark.app.ui.theme.WingmarkTheme

import android.Manifest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.CatalogLoadStatus
import com.wingmark.app.ui.components.WingmarkLinearProgress
import com.wingmark.app.ui.components.WingmarkMark
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkTextButton
import com.wingmark.app.ui.components.WingmarkTonalButton
import com.wingmark.app.ui.theme.WingmarkDimens
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.catalog.CatalogPackException
import com.wingmark.app.domain.repository.CatalogPackStatus
import com.wingmark.core.audio.AudioPermissions

@Composable
fun FirstRunWizardScreen(
    modifier: Modifier = Modifier,
    onOpenCatalog: () -> Unit = {},
    viewModel: FirstRunWizardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WingmarkTheme.colors.surfaceContainerLow)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 16.dp),
    ) {
            WizardProgress(step = uiState.step)
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (uiState.step) {
                    FirstRunStep.Welcome -> WelcomeStepContent()
                    FirstRunStep.Catalog ->
                        CatalogStepContent(
                            status = uiState.catalogStatus,
                            onDownload = viewModel::downloadCatalogPack,
                        )
                    FirstRunStep.Permissions -> PermissionsStepContent()
                    FirstRunStep.Done -> DoneStepContent()
                }
            }
            WizardNavigation(
                step = uiState.step,
                catalogStatus = uiState.catalogStatus,
                completing = uiState.completing,
                onBack = viewModel::onPreviousStep,
                onNext = viewModel::onNextStep,
                onFinish = {
                    onOpenCatalog()
                    viewModel.completeFirstRun()
                },
            )
        }
}

@Composable
private fun WizardProgress(step: FirstRunStep) {
    val index =
        when (step) {
            FirstRunStep.Welcome -> 1
            FirstRunStep.Catalog -> 2
            FirstRunStep.Permissions -> 3
            FirstRunStep.Done -> 4
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WingmarkText(
            text = "Шаг $index из 4",
            style = WingmarkTheme.typography.labelLarge,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        WingmarkLinearProgress(
            progress = { index / 4f },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WelcomeStepContent() {
    WingmarkMark(size = 80.dp, modifier = Modifier.padding(bottom = 8.dp))
    WingmarkText(
        text = "Wingmark",
        style = WingmarkTheme.typography.displaySmall,
    )
    WingmarkText(
        text =
            "Дневник встреч с птицами России: справочник, журнал и подсказка по пению.",
        style = WingmarkTheme.typography.bodyLarge,
        color = WingmarkTheme.colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
    )
    OnboardingInfoCard(
        title = "Работает без сети",
        body = "Список птиц уже в приложении. Поиск, журнал и подбор по признакам работают без сети.",
    )
    OnboardingInfoCard(
        title = "Понадобится сеть",
        body = "Карта, фотографии, погода и определение по пению работают, когда есть сеть.",
    )
    WingmarkText(
        text =
            "Журнал хранится только на этом телефоне. Копию можно сохранить в разделе «Ещё».",
        style = WingmarkTheme.typography.bodySmall,
        color = WingmarkTheme.colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun OnboardingInfoCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier = modifier.fillMaxWidth(),
        shape = WingmarkTheme.shapes.large,
        color = WingmarkTheme.colors.surface,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            WingmarkText(text = title, style = WingmarkTheme.typography.titleMedium)
            WingmarkText(
                text = body,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun CatalogStepContent(
    status: CatalogPackStatus,
    onDownload: () -> Unit,
) {
    WingmarkText(
        text = "Справочник",
        style = WingmarkTheme.typography.headlineSmall,
    )
    WingmarkText(
        text =
            "Скачайте фотографии примерно 800 видов — они сохранятся на телефон. " +
                "Лучше делать это по Wi‑Fi.",
        style = WingmarkTheme.typography.bodyLarge,
    )
    CatalogOnboardingStatus(status = status)
    if (status.downloadInProgress) {
        CatalogLoadStatus(
            stage = status.downloadStage,
            detail = status.downloadDetail,
            progress = status.downloadProgress,
        )
    } else if (!status.fullPackInstalled) {
        WingmarkPrimaryButton(
            text = "Скачать фотографии",
            onClick = onDownload,
        )
        WingmarkText(
            text =
                "Список видов уже в приложении. Фотографии можно скачать позже: " +
                    "загрузка продолжится в фоне, её можно открыть в «Ещё» → «Фото справочника».",
            style = WingmarkTheme.typography.bodySmall,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
    } else {
        WingmarkText(
            text = "Фотографии сохранены. Список видов и журнал работают без сети. Справка из Wikipedia открывается, когда есть сеть.",
            style = WingmarkTheme.typography.bodyMedium,
            color = WingmarkTheme.colors.primary,
        )
    }
}

@Composable
private fun CatalogOnboardingStatus(status: CatalogPackStatus) {
    val sourceLabel =
        when {
            status.illustrationCount > 0 ->
                "Фотографии: ${status.illustrationCount} из ${status.speciesCount}"
            status.speciesCount > 0 -> "Фотографии ещё не скачаны"
            else -> "Список видов ещё не загрузился"
        }
    WingmarkText(text = sourceLabel, style = WingmarkTheme.typography.titleMedium)
    WingmarkText(
        text = "${status.speciesCount} видов",
        style = WingmarkTheme.typography.bodyLarge,
    )
    status.lastError?.let { error ->
        WingmarkText(
            text = catalogErrorMessage(error),
            color = WingmarkTheme.colors.error,
            style = WingmarkTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun PermissionsStepContent() {
    val context = LocalContext.current
    var hasMic by remember {
        mutableStateOf(AudioPermissions.hasRecordAudio(context))
    }
    var hasLocation by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED,
        )
    }
    val micLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasMic = granted
        }
    val locationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasLocation = granted
        }

    WingmarkText(
        text = "Разрешения",
        style = WingmarkTheme.typography.headlineSmall,
    )
    WingmarkText(
        text =
            "Разрешения можно выдать сейчас или позже. Приложение спросит доступ, когда вы запишете пение " +
                "или сохраните место встречи.",
        style = WingmarkTheme.typography.bodyLarge,
    )
    PermissionRow(
        title = "Микрофон",
        description = "Чтобы записывать пение. При сети запись уходит на WildEcho только для распознавания.",
        granted = hasMic,
        onRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
    )
    PermissionRow(
        title = "Местоположение",
        description = "Точка сохраняется в журнале. При сети она может уйти в поиск названия места и в прогноз погоды.",
        granted = hasLocation,
        onRequest = { locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
    )
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    onRequest: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        WingmarkText(text = title, style = WingmarkTheme.typography.titleMedium)
        WingmarkText(
            text = description,
            style = WingmarkTheme.typography.bodyMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        if (granted) {
            WingmarkText(
                text = "Разрешено",
                style = WingmarkTheme.typography.labelLarge,
                color = WingmarkTheme.colors.primary,
            )
        } else {
            WingmarkTonalButton(
                text = "Запросить доступ",
                onClick = onRequest,
            )
        }
    }
}

@Composable
private fun DoneStepContent() {
    WingmarkText(
        text = "Готово",
        style = WingmarkTheme.typography.headlineSmall,
    )
    WingmarkText(
        text =
            "Можно открыть справочник или записать пение. Копия журнала сохраняется в разделе «Ещё».",
        style = WingmarkTheme.typography.bodyLarge,
    )
}

@Composable
private fun WizardNavigation(
    step: FirstRunStep,
    catalogStatus: CatalogPackStatus,
    completing: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (step != FirstRunStep.Welcome) {
            WingmarkTextButton(
                text = "Назад",
                onClick = onBack,
                enabled = !completing,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        when (step) {
            FirstRunStep.Done ->
                WingmarkPrimaryButton(
                    text = if (completing) "Открываем…" else "Открыть справочник",
                    onClick = onFinish,
                    enabled = !completing,
                    loading = completing,
                    fillMaxWidth = false,
                )
            else ->
                WingmarkPrimaryButton(
                    text =
                        if (step == FirstRunStep.Catalog && catalogStatus.downloadInProgress) {
                            "Продолжить"
                        } else {
                            "Далее"
                        },
                    onClick = onNext,
                    enabled = true,
                    fillMaxWidth = false,
                )
        }
    }
}

private fun catalogErrorMessage(error: CatalogPackException): String =
    when (error) {
        CatalogPackException.NoNetwork -> "Нет интернета. Подключитесь к сети и попробуйте ещё раз."
        CatalogPackException.UrlNotConfigured -> "Не удалось начать загрузку."
        CatalogPackException.Sha256NotConfigured -> "Не удалось начать загрузку."
        is CatalogPackException.DownloadFailed -> "Не удалось скачать. Проверьте сеть и попробуйте ещё раз."
        is CatalogPackException.Sha256Mismatch -> "Файл скачался с ошибкой. Попробуйте ещё раз."
    }
