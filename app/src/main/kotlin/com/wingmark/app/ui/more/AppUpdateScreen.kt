package com.wingmark.app.ui.more

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkIndeterminateProgress
import com.wingmark.app.ui.components.WingmarkLinearProgress
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.app.update.UpdateInstaller
import kotlin.math.roundToInt

@Composable
fun AppUpdateScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppUpdateViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val installer = remember(context) { UpdateInstaller(context.applicationContext) }
    var showInstallDialog by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var offeredInstall by remember { mutableStateOf(false) }
    var awaitingPermission by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult(),
        ) {
            awaitingPermission = false
            if (installer.canRequestInstalls() && viewModel.apkFileOrNull() != null) {
                showInstallDialog = true
            }
        }

    DisposableEffect(lifecycleOwner, installer) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME &&
                    awaitingPermission &&
                    installer.canRequestInstalls() &&
                    viewModel.apkFileOrNull() != null
                ) {
                    awaitingPermission = false
                    showInstallDialog = true
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun proposeInstall() {
        viewModel.apkFileOrNull() ?: return
        if (!installer.canRequestInstalls()) {
            showPermissionDialog = true
            return
        }
        showInstallDialog = true
    }

    LaunchedEffect(uiState.phase, uiState.apkPath) {
        if (uiState.phase != AppUpdatePhase.ReadyToInstall) {
            offeredInstall = false
        } else if (!offeredInstall) {
            offeredInstall = true
            proposeInstall()
        }
    }

    if (showPermissionDialog) {
        WingmarkDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = "Разрешить установку?",
            text =
                "Чтобы поставить обновление, Android попросит разрешить Wingmark устанавливать приложения. " +
                    "Установка начнётся только после вашего подтверждения.",
            confirmLabel = "Открыть настройки",
            stackedActions = true,
            onConfirm = {
                showPermissionDialog = false
                awaitingPermission = true
                val activity = context as? Activity
                val intent = installer.installPermissionIntent()
                if (activity != null) {
                    permissionLauncher.launch(intent)
                } else {
                    context.startActivity(intent)
                }
            },
            onDismiss = { showPermissionDialog = false },
        )
    }

    if (showInstallDialog) {
        val version = uiState.latestVersion ?: ""
        WingmarkDialog(
            onDismissRequest = { showInstallDialog = false },
            title = "Установить обновление?",
            text =
                "Версия $version скачана. Android покажет системный экран установки. " +
                    "Приложение само ничего не поставит, пока вы не подтвердите.",
            confirmLabel = "Установить",
            stackedActions = true,
            onConfirm = {
                showInstallDialog = false
                val apk = viewModel.apkFileOrNull() ?: return@WingmarkDialog
                if (!installer.canRequestInstalls()) {
                    showPermissionDialog = true
                    return@WingmarkDialog
                }
                context.startActivity(installer.installIntent(apk))
            },
            onDismiss = { showInstallDialog = false },
        )
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Обновление",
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
            WingmarkListGroup {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    WingmarkText(
                        text = "Сейчас установлена версия ${uiState.currentVersion}",
                        style = WingmarkTheme.typography.titleMedium,
                    )
                    WingmarkText(
                        text = statusText(uiState),
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    uiState.errorMessage?.let { error ->
                        WingmarkText(
                            text = error,
                            style = WingmarkTheme.typography.bodyMedium,
                            color = WingmarkTheme.colors.error,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            if (uiState.phase == AppUpdatePhase.Available ||
                uiState.phase == AppUpdatePhase.ReadyToInstall
            ) {
                uiState.releaseNotes?.let { notes ->
                    WingmarkListGroup {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                            WingmarkText(
                                text = uiState.releaseTitle ?: "Что нового",
                                style = WingmarkTheme.typography.titleSmall,
                                color = WingmarkTheme.colors.primary,
                            )
                            WingmarkText(
                                text = notes.take(NOTES_LIMIT),
                                style = WingmarkTheme.typography.bodyMedium,
                                color = WingmarkTheme.colors.onSurface,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = WingmarkTheme.screenHorizontal),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (uiState.phase) {
                    AppUpdatePhase.Checking -> {
                        WingmarkPrimaryButton(
                            text = "Проверяем…",
                            onClick = {},
                            loading = true,
                        )
                    }
                    AppUpdatePhase.Downloading -> {
                        WingmarkText(
                            text = downloadLabel(uiState),
                            style = WingmarkTheme.typography.bodyMedium,
                        )
                        if (uiState.downloadProgress != null) {
                            WingmarkLinearProgress(progress = { uiState.downloadProgress ?: 0f })
                        } else {
                            WingmarkIndeterminateProgress()
                        }
                    }
                    AppUpdatePhase.Available -> {
                        WingmarkPrimaryButton(
                            text = "Скачать обновление",
                            onClick = viewModel::downloadUpdate,
                        )
                    }
                    AppUpdatePhase.Failed -> {
                        if (uiState.retryDownload) {
                            WingmarkPrimaryButton(
                                text = "Скачать ещё раз",
                                onClick = viewModel::downloadUpdate,
                            )
                        } else {
                            WingmarkPrimaryButton(
                                text = "Проверить обновления",
                                onClick = viewModel::checkForUpdates,
                            )
                        }
                    }
                    AppUpdatePhase.ReadyToInstall -> {
                        WingmarkPrimaryButton(
                            text = "Установить",
                            onClick = { proposeInstall() },
                        )
                    }
                    else -> {
                        WingmarkPrimaryButton(
                            text = "Проверить обновления",
                            onClick = viewModel::checkForUpdates,
                        )
                    }
                }

                if (uiState.phase != AppUpdatePhase.Checking &&
                    uiState.phase != AppUpdatePhase.Downloading &&
                    uiState.phase != AppUpdatePhase.Idle
                ) {
                    WingmarkSecondaryButton(
                        text = "Проверить ещё раз",
                        onClick = viewModel::checkForUpdates,
                    )
                }

                WingmarkText(
                    text =
                        "Проверка смотрит опубликованные релизы на GitHub. " +
                            "Файл скачивается только по вашей команде. " +
                            "Установка начинается после системного подтверждения.",
                    style = WingmarkTheme.typography.bodySmall,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun statusText(uiState: AppUpdateUiState): String =
    when (uiState.phase) {
        AppUpdatePhase.Idle, AppUpdatePhase.Checking -> "Проверяем, есть ли новая версия на GitHub."
        AppUpdatePhase.UpToDate -> "Установлена последняя опубликованная версия."
        AppUpdatePhase.Available ->
            "Доступна версия ${uiState.latestVersion}. Можно скачать файл и установить его."
        AppUpdatePhase.Downloading -> "Скачиваем обновление."
        AppUpdatePhase.ReadyToInstall ->
            "Версия ${uiState.latestVersion} скачана. Установка начнётся после вашего подтверждения."
        AppUpdatePhase.Failed ->
            if (uiState.retryDownload) {
                "Скачивание не удалось."
            } else {
                "Проверка не удалась."
            }
    }

private fun downloadLabel(uiState: AppUpdateUiState): String {
    val downloaded = formatSize(uiState.downloadedBytes)
    val total = uiState.totalBytes?.let { formatSize(it) }
    return if (total != null) {
        "Скачано $downloaded из $total"
    } else {
        "Скачано $downloaded"
    }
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

private const val NOTES_LIMIT = 600
