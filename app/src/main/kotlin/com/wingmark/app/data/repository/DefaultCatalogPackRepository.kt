package com.wingmark.app.data.repository

import android.content.Context
import com.wingmark.app.BuildConfig
import com.wingmark.app.catalog.CatalogImporter
import com.wingmark.app.catalog.CatalogPackDownloader
import com.wingmark.app.catalog.CatalogPackException
import com.wingmark.app.catalog.CatalogPackImporter
import com.wingmark.app.catalog.CatalogZipExtractor
import com.wingmark.app.catalog.SpeciesIllustrationBulkDownloader
import com.wingmark.app.catalog.SpeciesIllustrationDiskCache
import com.wingmark.app.data.AppPreferences
import com.wingmark.app.domain.repository.CatalogPackRepository
import com.wingmark.app.domain.repository.CatalogPackStatus
import com.wingmark.app.network.AndroidNetworkStatusProvider
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesTraitDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultCatalogPackRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val speciesDao: SpeciesDao,
        private val speciesTraitDao: SpeciesTraitDao,
        private val catalogImporter: CatalogImporter,
        private val appPreferences: AppPreferences,
        private val packImporter: CatalogPackImporter,
        private val packDownloader: CatalogPackDownloader,
        private val networkStatus: AndroidNetworkStatusProvider,
        private val illustrationBulkDownloader: SpeciesIllustrationBulkDownloader,
        private val illustrationDiskCache: SpeciesIllustrationDiskCache,
    ) : CatalogPackRepository {
        private val _status = MutableStateFlow(CatalogPackStatus())
        override val status: StateFlow<CatalogPackStatus> = _status.asStateFlow()

        private val catalogRoot: File
            get() = File(context.filesDir, CATALOG_DIR)

        override fun observeCatalogVersion(): Flow<String?> = appPreferences.catalogVersion

        override fun observeDownloadCompleted(): Flow<Boolean> = appPreferences.catalogDownloadCompleted

        override suspend fun refreshStatus() {
            val speciesCount = speciesDao.count()
            val version = appPreferences.getCatalogVersionOrNull()
            val illustrationCount = illustrationDiskCache.countLocalImages()
            val fullPack =
                appPreferences.isCatalogDownloadCompleted() && illustrationCount > 0
            val size = installedSizeBytes()
            _status.update { current ->
                current.copy(
                    speciesCount = speciesCount,
                    catalogVersion = version,
                    fullPackInstalled = fullPack,
                    illustrationCount = illustrationCount,
                    installedSizeBytes = size,
                    packUrlConfigured = packUrl.isNotBlank() && packSha256.isNotBlank(),
                    downloadInProgress = current.downloadInProgress,
                    downloadProgress = if (current.downloadInProgress) current.downloadProgress else null,
                    downloadStage = if (current.downloadInProgress) current.downloadStage else "",
                    downloadDetail = if (current.downloadInProgress) current.downloadDetail else "",
                )
            }
        }

        override fun markDownloadQueued() {
            _status.update {
                it.copy(
                    downloadInProgress = true,
                    downloadProgress = 0f,
                    downloadStage = "Готовим загрузку",
                    downloadDetail = "Загрузка идёт в фоне и не остановится, если открыть другой экран",
                    lastError = null,
                )
            }
        }

        override suspend fun downloadAndImport() {
            if (!networkStatus.isOnline()) {
                throw CatalogPackException.NoNetwork
            }
            if (packUrl.isNotBlank()) {
                downloadZipPackAndImport()
            } else {
                downloadIllustrationsFromInternet()
            }
        }

        private suspend fun downloadZipPackAndImport() {
            val url = packUrl
            val sha = packSha256
            if (sha.isBlank()) {
                throw CatalogPackException.Sha256NotConfigured
            }

            _status.update {
                it.copy(
                    downloadInProgress = true,
                    downloadProgress = 0f,
                    downloadStage = "Скачиваем справочник",
                    downloadDetail = "Получаем файл со списком видов и фотографиями",
                    lastError = null,
                )
            }

            try {
                withContext(Dispatchers.IO) {
                    val cacheDir = File(context.cacheDir, "catalog_download")
                    cacheDir.mkdirs()
                    val zipFile = File(cacheDir, "wingmark-catalog.zip")

                    val speedMeter = com.wingmark.app.catalog.DownloadSpeedMeter()
                    packDownloader.download(url, zipFile) { bytesRead, contentLength ->
                        val progress =
                            if (contentLength != null && contentLength > 0) {
                                (bytesRead.toFloat() / contentLength).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                        val speed = speedMeter.label(speedMeter.onTotal(bytesRead))
                        val sizePart =
                            if (contentLength != null && contentLength > 0) {
                                "Скачано ${formatMegabytes(bytesRead)} из ${formatMegabytes(contentLength)}"
                            } else {
                                "Скачано ${formatMegabytes(bytesRead)}"
                            }
                        val detail =
                            if (speed.isNotBlank()) {
                                "$sizePart · $speed"
                            } else {
                                sizePart
                            }
                        _status.update { state ->
                            state.copy(
                                downloadProgress = progress,
                                downloadStage = "Скачиваем справочник",
                                downloadDetail = detail,
                            )
                        }
                    }

                    _status.update {
                        it.copy(
                            downloadStage = "Проверяем файл",
                            downloadDetail = "Проверяем, что файл скачался целиком",
                            downloadProgress = 1f,
                        )
                    }
                    packDownloader.verifySha256(zipFile, sha)
                    _status.update {
                        it.copy(
                            downloadStage = "Распаковываем справочник",
                            downloadDetail = "Достаём список видов и фотографии",
                        )
                    }
                    CatalogZipExtractor.unzip(zipFile, catalogRoot)
                    zipFile.delete()

                    _status.update {
                        it.copy(
                            downloadStage = "Записываем виды",
                            downloadDetail = "Обновляем справочник на телефоне",
                        )
                    }
                    val result = packImporter.importFromDirectory(catalogRoot)
                    appPreferences.setCatalogVersion(result.catalogVersion)
                    appPreferences.setCatalogDownloadCompleted(true)
                    appPreferences.setCatalogImported(true)
                }
                _status.update {
                    it.copy(
                        downloadInProgress = false,
                        downloadProgress = null,
                        downloadStage = "",
                        downloadDetail = "",
                    )
                }
                refreshStatus()
            } catch (e: CatalogPackException) {
                _status.update {
                    it.copy(
                        downloadInProgress = false,
                        downloadProgress = null,
                        downloadStage = "",
                        downloadDetail = "",
                        lastError = e,
                    )
                }
                throw e
            } catch (e: Exception) {
                val wrapped = CatalogPackException.DownloadFailed("Не удалось скачать справочник")
                _status.update {
                    it.copy(
                        downloadInProgress = false,
                        downloadProgress = null,
                        downloadStage = "",
                        downloadDetail = "",
                        lastError = wrapped,
                    )
                }
                throw wrapped
            }
        }

        private suspend fun downloadIllustrationsFromInternet() {
            _status.update {
                it.copy(
                    downloadInProgress = true,
                    downloadProgress = 0f,
                    downloadStage = "Скачиваем фотографии птиц",
                    downloadDetail = "Берём снимки из iNaturalist, Wikipedia и Wikimedia",
                    lastError = null,
                )
            }
            try {
                withContext(Dispatchers.IO) {
                    val result =
                        illustrationBulkDownloader.downloadAll { progress ->
                            val fraction =
                                if (progress.total > 0) {
                                    progress.completed.toFloat() / progress.total
                                } else {
                                    0f
                                }
                            _status.update { state ->
                                state.copy(
                                    downloadProgress = fraction.coerceIn(0f, 1f),
                                    downloadStage = "Скачиваем фотографии птиц",
                                    downloadDetail = formatIllustrationProgress(progress),
                                )
                            }
                        }
                    if (result.saved == 0) {
                        throw CatalogPackException.DownloadFailed(
                            "Не удалось сохранить ни одной фотографии. Проверьте сеть и попробуйте снова.",
                        )
                    }
                    appPreferences.setCatalogDownloadCompleted(true)
                }
                _status.update {
                    it.copy(
                        downloadInProgress = false,
                        downloadProgress = null,
                        downloadStage = "",
                        downloadDetail = "",
                    )
                }
                refreshStatus()
            } catch (e: CatalogPackException) {
                _status.update {
                    it.copy(
                        downloadInProgress = false,
                        downloadProgress = null,
                        downloadStage = "",
                        downloadDetail = "",
                        lastError = e,
                    )
                }
                throw e
            } catch (e: Exception) {
                val wrapped = CatalogPackException.DownloadFailed("Не удалось скачать справочник")
                _status.update {
                    it.copy(
                        downloadInProgress = false,
                        downloadProgress = null,
                        downloadStage = "",
                        downloadDetail = "",
                        lastError = wrapped,
                    )
                }
                throw wrapped
            }
        }

        override fun cancelDownload() {
            _status.update {
                it.copy(
                    downloadInProgress = false,
                    downloadProgress = null,
                    downloadStage = "",
                    downloadDetail = "",
                )
            }
        }

        override suspend fun removeDownloadedPack() {
            withContext(Dispatchers.IO) {
                if (catalogRoot.exists()) {
                    catalogRoot.deleteRecursively()
                }
                speciesTraitDao.deleteAll()
                catalogImporter.reimportFromAssets()
                appPreferences.setCatalogDownloadCompleted(false)
            }
            refreshStatus()
        }

        override suspend fun installedSizeBytes(): Long =
            withContext(Dispatchers.IO) {
                directorySize(catalogRoot)
            }

        private fun directorySize(dir: File): Long {
            if (!dir.isDirectory) return 0L
            return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }

        private fun formatIllustrationProgress(progress: com.wingmark.app.catalog.IllustrationBulkProgress): String {
            val connection =
                progress.speedLabel.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            val eta =
                progress.remainingMinutes?.let { minutes ->
                    if (minutes <= 1) " · осталось около минуты" else " · осталось около $minutes мин"
                }.orEmpty()
            return "Фотографии: ${progress.completed} из ${progress.total}$connection$eta"
        }

        private fun formatMegabytes(bytes: Long): String {
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 10) {
                "${mb.toInt()} МБ"
            } else {
                String.format("%.1f МБ", mb).replace('.', ',')
            }
        }

        companion object {
            const val CATALOG_DIR = "catalog"
        }

        private val packUrl: String
            get() = BuildConfig.CATALOG_PACK_URL.trim()

        private val packSha256: String
            get() = BuildConfig.CATALOG_PACK_SHA256.trim()
    }
