package com.wingmark.app.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.wingmark.core.database.dao.SightingDao
import com.wingmark.core.database.dao.WeatherSnapshotDao
import com.wingmark.core.database.mapper.toEntity
import com.wingmark.core.weather.OpenMeteoClient
import com.wingmark.core.weather.OpenMeteoResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class WeatherBackfillWorker
    @AssistedInject
    constructor(
        @Assisted appContext: Context,
        @Assisted params: WorkerParameters,
        private val sightingDao: SightingDao,
        private val weatherSnapshotDao: WeatherSnapshotDao,
        private val openMeteoClient: OpenMeteoClient,
    ) : CoroutineWorker(appContext, params) {
        override suspend fun doWork(): Result {
            val sightingId = inputData.getString(KEY_SIGHTING_ID)
            return if (sightingId != null) {
                when (val outcome = backfillOne(sightingId)) {
                    BackfillOutcome.Success -> Result.success()
                    BackfillOutcome.Skipped -> Result.success()
                    BackfillOutcome.Retry -> Result.retry()
                }
            } else {
                val ids = sightingDao.getIdsNeedingWeatherBackfill()
                var needsRetry = false
                for (id in ids) {
                    when (backfillOne(id)) {
                        BackfillOutcome.Retry -> needsRetry = true
                        BackfillOutcome.Success,
                        BackfillOutcome.Skipped,
                        -> Unit
                    }
                }
                if (needsRetry) Result.retry() else Result.success()
            }
        }

        private suspend fun backfillOne(sightingId: String): BackfillOutcome {
            val sighting = sightingDao.getById(sightingId) ?: return BackfillOutcome.Skipped
            if (!sighting.hasCoordinates()) return BackfillOutcome.Skipped

            when (
                val result =
                    openMeteoClient.fetchForSighting(
                        sightingId = sightingId,
                        latitude = sighting.latitude,
                        longitude = sighting.longitude,
                        observedAtEpochMs = sighting.observedAtEpoch,
                    )
            ) {
                is OpenMeteoResult.Success -> {
                    weatherSnapshotDao.insert(result.snapshot.toEntity())
                    return BackfillOutcome.Success
                }
                is OpenMeteoResult.Failure -> {
                    return if (result.retryable) {
                        BackfillOutcome.Retry
                    } else {
                        BackfillOutcome.Skipped
                    }
                }
            }
        }

        private enum class BackfillOutcome {
            Success,
            Skipped,
            Retry,
        }

        companion object {
            const val KEY_SIGHTING_ID = "sighting_id"
        }
    }

private fun com.wingmark.core.database.entity.SightingEntity.hasCoordinates(): Boolean =
    latitude != 0.0 || longitude != 0.0
