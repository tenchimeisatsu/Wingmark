package com.wingmark.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogDownloadScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun cancel() {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK)
        }

        fun enqueue() {
            val request =
                OneTimeWorkRequestBuilder<CatalogDownloadWorker>()
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build(),
                    )
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }

        companion object {
            const val UNIQUE_WORK = "wingmark-catalog-download"
        }
    }
