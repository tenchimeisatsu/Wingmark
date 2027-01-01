package com.wingmark.app.backup

import com.wingmark.app.data.AppPreferences
import com.wingmark.core.backup.BackupExportOptions
import com.wingmark.core.backup.BackupExportPayload
import com.wingmark.core.database.dao.SightingDao
import com.wingmark.core.database.dao.SightingPhotoDao
import com.wingmark.core.database.dao.WeatherSnapshotDao
import com.wingmark.core.database.mapper.toLifeListEntry
import com.wingmark.core.database.mapper.toModel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupSnapshotFactory
    @Inject
    constructor(
        private val sightingDao: SightingDao,
        private val sightingPhotoDao: SightingPhotoDao,
        private val weatherSnapshotDao: WeatherSnapshotDao,
        private val appPreferences: AppPreferences,
    ) {
        suspend fun build(
            appVersion: String,
            options: BackupExportOptions,
            exportedAtEpochMillis: Long = System.currentTimeMillis(),
        ): BackupExportPayload {
            val weatherBySightingId =
                weatherSnapshotDao.getAll().associate { entity ->
                    entity.sightingId to entity.toModel()
                }
            val photosBySightingId =
                sightingPhotoDao.getAll().groupBy { entity -> entity.sightingId }
            val sightings =
                sightingDao.getAllOrdered().map { entity ->
                    BackupExportPayload.SightingWithWeather(
                        sighting = entity.toModel(),
                        weather = weatherBySightingId[entity.id],
                        photos = photosBySightingId[entity.id].orEmpty().map { it.toModel() },
                    )
                }
            val lifeList =
                sightingDao.getLifeListSnapshot().map { row -> row.toLifeListEntry() }
            val catalogVersion = appPreferences.getCatalogVersionOrNull() ?: "ru_v1"

            return BackupExportPayload(
                appVersion = appVersion,
                speciesCatalogVersion = catalogVersion,
                exportedAtEpochMillis = exportedAtEpochMillis,
                sightings = sightings,
                lifeList = lifeList,
                options = options,
            )
        }
    }
