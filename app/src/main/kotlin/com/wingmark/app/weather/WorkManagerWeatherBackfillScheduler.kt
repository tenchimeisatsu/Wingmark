package com.wingmark.app.weather

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.wingmark.app.work.WeatherBackfillWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerWeatherBackfillScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : WeatherBackfillScheduler {
        override fun enqueueForSighting(sightingId: String) {
            val request =
                OneTimeWorkRequestBuilder<WeatherBackfillWorker>()
                    .setConstraints(networkConstraints())
                    .setInputData(workDataOf(WeatherBackfillWorker.KEY_SIGHTING_ID to sightingId))
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                uniqueWorkNameForSighting(sightingId),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        override fun enqueuePendingBackfill() {
            val request =
                OneTimeWorkRequestBuilder<WeatherBackfillWorker>()
                    .setConstraints(networkConstraints())
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_PENDING_WORK,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }

        private fun networkConstraints(): Constraints =
            Constraints
                .Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

        private fun uniqueWorkNameForSighting(sightingId: String): String = "weather_backfill_$sightingId"

        companion object {
            private const val UNIQUE_PENDING_WORK = "weather_backfill_pending"
        }
    }
