package com.wingmark.app.data.repository

import com.wingmark.app.data.photo.SightingPhotoStore
import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.app.weather.WeatherBackfillScheduler
import com.wingmark.core.database.dao.SightingDao
import com.wingmark.core.database.dao.SightingPhotoDao
import com.wingmark.core.database.mapper.toEntity
import com.wingmark.core.database.mapper.toLifeListEntry
import com.wingmark.core.database.mapper.toModel
import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.Sighting
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DefaultSightingRepository
    @Inject
    constructor(
        private val sightingDao: SightingDao,
        private val sightingPhotoDao: SightingPhotoDao,
        private val photoStore: SightingPhotoStore,
        private val weatherBackfillScheduler: WeatherBackfillScheduler,
    ) : SightingRepository {
        override suspend fun save(sighting: Sighting) {
            sightingDao.upsert(sighting.toEntity())
            if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                weatherBackfillScheduler.enqueueForSighting(sighting.id)
            }
        }

        override suspend fun deleteById(id: String) {
            val entity = sightingDao.getById(id) ?: return
            val photos = sightingPhotoDao.getBySightingId(id)
            sightingDao.delete(entity)
            entity.audioFilePath?.takeIf { it.isNotBlank() }?.let { path ->
                runCatching { File(path).delete() }
            }
            photos.forEach { photo -> photoStore.deletePhotoFile(photo.filePath) }
            photoStore.deleteSightingPhotos(id)
        }

        override suspend fun getById(id: String): Sighting? =
            sightingDao.getById(id)?.toModel()

        override fun observeBySpeciesId(speciesId: String): Flow<List<Sighting>> =
            sightingDao.observeBySpeciesId(speciesId).map { rows ->
                rows.map { it.toModel() }
            }

        override fun observeAllOrdered(): Flow<List<Sighting>> =
            sightingDao.observeAllOrdered().map { rows ->
                rows.map { it.toModel() }
            }

        override fun observeLifeList(): Flow<List<LifeListEntry>> =
            sightingDao.observeLifeList().map { rows ->
                rows.map { it.toLifeListEntry() }
            }
    }
