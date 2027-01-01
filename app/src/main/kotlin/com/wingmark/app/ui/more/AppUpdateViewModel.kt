package com.wingmark.app.ui.more

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.BuildConfig
import com.wingmark.app.update.AppUpdateException
import com.wingmark.app.update.AppVersion
import com.wingmark.app.update.GitHubRelease
import com.wingmark.app.update.GitHubReleaseClient
import com.wingmark.app.update.UpdateApkDownloader
import com.wingmark.app.update.UpdateApkVerifier
import com.wingmark.core.birdnet.NetworkStatusProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppUpdatePhase {
    Idle,
    Checking,
    UpToDate,
    Available,
    Downloading,
    ReadyToInstall,
    Failed,
}

data class AppUpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val phase: AppUpdatePhase = AppUpdatePhase.Idle,
    val latestVersion: String? = null,
    val releaseTitle: String? = null,
    val releaseNotes: String? = null,
    val downloadProgress: Float? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val errorMessage: String? = null,
    val apkPath: String? = null,
    val retryDownload: Boolean = false,
)

@HiltViewModel
class AppUpdateViewModel
    @Inject
    constructor(
        private val releaseClient: GitHubReleaseClient,
        private val apkDownloader: UpdateApkDownloader,
        private val apkVerifier: UpdateApkVerifier,
        private val networkStatus: NetworkStatusProvider,
        @ApplicationContext private val context: Context,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(AppUpdateUiState())
        val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

        private var latestRelease: GitHubRelease? = null

        init {
            checkForUpdates()
        }

        fun checkForUpdates() {
            if (_uiState.value.phase == AppUpdatePhase.Checking ||
                _uiState.value.phase == AppUpdatePhase.Downloading
            ) {
                return
            }
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        phase = AppUpdatePhase.Checking,
                        errorMessage = null,
                        downloadProgress = null,
                        retryDownload = false,
                    )
                }
                if (!networkStatus.isOnline()) {
                    fail(AppUpdateException.NoNetwork)
                    return@launch
                }
                try {
                    val release = releaseClient.fetchLatest()
                    latestRelease = release
                    val newer = AppVersion.isNewer(release.versionName, BuildConfig.VERSION_NAME)
                    _uiState.update {
                        it.copy(
                            phase = if (newer) AppUpdatePhase.Available else AppUpdatePhase.UpToDate,
                            latestVersion = release.versionName,
                            releaseTitle = release.title,
                            releaseNotes = release.notes.takeIf { notes -> notes.isNotBlank() },
                            errorMessage = null,
                            apkPath = null,
                            retryDownload = false,
                        )
                    }
                } catch (error: AppUpdateException) {
                    fail(error)
                } catch (_: Exception) {
                    fail(
                        AppUpdateException.DownloadFailed(
                            "Не удалось проверить обновления. Попробуйте ещё раз.",
                        ),
                    )
                }
            }
        }

        fun downloadUpdate() {
            val release = latestRelease ?: return
            if (_uiState.value.phase == AppUpdatePhase.Downloading) return
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        phase = AppUpdatePhase.Downloading,
                        errorMessage = null,
                        downloadProgress = 0f,
                        downloadedBytes = 0L,
                        totalBytes = release.apkSizeBytes.takeIf { size -> size > 0 },
                        retryDownload = false,
                    )
                }
                if (!networkStatus.isOnline()) {
                    fail(AppUpdateException.NoNetwork, retryDownload = true)
                    return@launch
                }
                val destination = apkFile()
                try {
                    apkDownloader.download(release, destination) { bytesRead, contentLength ->
                        val total = contentLength ?: release.apkSizeBytes.takeIf { it > 0 }
                        val progress =
                            if (total != null && total > 0L) {
                                (bytesRead.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                        _uiState.update {
                            it.copy(
                                downloadProgress = progress,
                                downloadedBytes = bytesRead,
                                totalBytes = total,
                            )
                        }
                    }
                    apkVerifier.verify(destination)
                    _uiState.update {
                        it.copy(
                            phase = AppUpdatePhase.ReadyToInstall,
                            downloadProgress = 1f,
                            apkPath = destination.absolutePath,
                            errorMessage = null,
                            retryDownload = false,
                        )
                    }
                } catch (error: AppUpdateException) {
                    destination.delete()
                    fail(error, retryDownload = true)
                } catch (_: Exception) {
                    destination.delete()
                    fail(
                        AppUpdateException.DownloadFailed(
                            "Не удалось скачать обновление. Попробуйте ещё раз.",
                        ),
                        retryDownload = true,
                    )
                }
            }
        }

        fun apkFileOrNull(): File? {
            val path = _uiState.value.apkPath ?: return null
            return File(path).takeIf { it.isFile }
        }

        private fun apkFile(): File {
            val dir = File(context.cacheDir, UPDATES_DIR)
            dir.mkdirs()
            return File(dir, APK_FILE_NAME)
        }

        private fun fail(
            error: AppUpdateException,
            retryDownload: Boolean = false,
        ) {
            _uiState.update {
                it.copy(
                    phase = AppUpdatePhase.Failed,
                    errorMessage = errorMessage(error),
                    downloadProgress = null,
                    retryDownload = retryDownload && latestRelease != null,
                )
            }
        }

        companion object {
            const val UPDATES_DIR = "updates"
            const val APK_FILE_NAME = "wingmark-release.apk"

            fun errorMessage(error: AppUpdateException): String =
                when (error) {
                    AppUpdateException.NoNetwork ->
                        "Нет интернета. Подключитесь к сети и попробуйте ещё раз."
                    AppUpdateException.ReleasesUnavailable ->
                        "Не удалось получить сведения о версии. Проверьте сеть и попробуйте ещё раз."
                    AppUpdateException.NoPublishedRelease ->
                        "Опубликованного релиза пока нет."
                    AppUpdateException.ApkMissing ->
                        "В последнем релизе нет файла приложения."
                    AppUpdateException.UntrustedDownload ->
                        "Не удалось скачать обновление: ссылка ведёт не на GitHub."
                    AppUpdateException.IntegrityFailed ->
                        "Файл скачался с ошибкой. Попробуйте ещё раз."
                    AppUpdateException.UntrustedApk ->
                        "Скачанный файл не является обновлением Wingmark."
                    is AppUpdateException.DownloadFailed -> error.detail
                }
        }
    }
