package com.wingmark.app.data.repository

import android.net.Uri
import com.wingmark.app.data.photo.SightingPhotoStore
import com.wingmark.app.domain.repository.SightingPhotoRepository
import com.wingmark.core.database.dao.SightingPhotoDao
import com.wingmark.core.database.mapper.toEntity
import com.wingmark.core.database.mapper.toModel
import com.wingmark.core.model.SightingPhoto
import java.io.File
import java.util.UUID
import javax.inject.Inject

class DefaultSightingPhotoRepository
    @Inject
    constructor(
        private val photoDao: SightingPhotoDao,
        private val photoStore: SightingPhotoStore,
    ) : SightingPhotoRepository {
        override suspend fun getBySightingId(sightingId: String): List<SightingPhoto> =
            photoDao.getBySightingId(sightingId).map { it.toModel() }

        override suspend fun addFromUri(
            sightingId: String,
            source: Uri,
        ): SightingPhoto = saveCompressed(sightingId) { photoId ->
            photoStore.saveCompressedCopy(sightingId, photoId, source)
        }

        override suspend fun addFromFile(
            sightingId: String,
            source: File,
        ): SightingPhoto = saveCompressed(sightingId) { photoId ->
            photoStore.saveCompressedCopy(sightingId, photoId, source)
        }

        override suspend fun deleteById(photoId: String) {
            val photo = photoDao.getById(photoId) ?: return
            photoDao.deleteById(photoId)
            photoStore.deletePhotoFile(photo.filePath)
        }

        override suspend fun deleteBySightingId(sightingId: String) {
            photoDao.deleteBySightingId(sightingId)
            photoStore.deleteSightingPhotos(sightingId)
        }

        private suspend fun saveCompressed(
            sightingId: String,
            writer: suspend (photoId: String) -> File,
        ): SightingPhoto {
            val photoId = UUID.randomUUID().toString()
            val file = writer(photoId)
            val photo =
                SightingPhoto(
                    id = photoId,
                    sightingId = sightingId,
                    filePath = file.absolutePath,
                    createdAtEpoch = System.currentTimeMillis(),
                    sortOrder = photoDao.maxSortOrder(sightingId) + 1,
                )
            photoDao.insert(photo.toEntity())
            return photo
        }
    }
