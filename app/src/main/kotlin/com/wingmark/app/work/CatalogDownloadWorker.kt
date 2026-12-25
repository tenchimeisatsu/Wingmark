package com.wingmark.app.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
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
        override suspend fun doWork(): Result =
            try {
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
