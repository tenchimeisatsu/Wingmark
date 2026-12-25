package com.wingmark.app.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.wingmark.app.R
import com.wingmark.app.catalog.CatalogPackException
import com.wingmark.app.domain.repository.CatalogPackRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class CatalogDownloadWorker
    @AssistedInject
    constructor(
        @Assisted appContext: Context,
        @Assisted params: WorkerParameters,
        private val catalogPackRepository: CatalogPackRepository,
    ) : CoroutineWorker(appContext, params) {
        override suspend fun doWork(): Result {
            runCatching { setForeground(createForegroundInfo()) }
            return try {
                catalogPackRepository.downloadAndImport()
                Result.success()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                catalogPackRepository.cancelDownload()
                throw cancelled
            } catch (_: CatalogPackException.NoNetwork) {
                Result.retry()
            } catch (_: CatalogPackException) {
                Result.failure()
            } catch (_: Exception) {
                Result.retry()
            }
        }

        private fun createForegroundInfo(): ForegroundInfo {
            val manager = applicationContext.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Загрузка справочника",
                        NotificationManager.IMPORTANCE_LOW,
                    ),
                )
            }
            val notification =
                NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                    .setContentTitle("Скачиваем фото справочника")
                    .setContentText("Загрузка продолжается, даже если свернуть приложение")
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setOngoing(true)
                    .build()
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ForegroundInfo(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                ForegroundInfo(NOTIFICATION_ID, notification)
            }
        }

        companion object {
            private const val CHANNEL_ID = "wingmark-catalog-download"
            private const val NOTIFICATION_ID = 42
        }
    }
