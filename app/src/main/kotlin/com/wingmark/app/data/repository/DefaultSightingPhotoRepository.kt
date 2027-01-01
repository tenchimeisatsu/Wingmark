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
import kotlinx.coroutines.flow.Flow

class DefaultSightingPhotoRepository
    @Inject
    constructor(
        private val photoDao: SightingPhotoDao,
        private val photoStore: SightingPhotoStore,
    ) : SightingPhotoRepository {
        override suspend fun getBySightingId(sightingId: String): List<SightingPhoto> =
            photoDao.getBySightingId(sightingId).map { it.toModel() }

        override fun observeSightingIdsWithPhotos(): Flow<List<String>> =
            photoDao.observeSightingIdsWithPhotos()

        override suspend fun addFromUri(
            sightingId: String,
            source: Uri,
        ): SightingPhoto = saveCompressed(sightingId, persist = true) { photoId ->
            photoStore.saveCompressedCopy(sightingId, photoId, source)
        }

        override suspend fun addFromFile(
            sightingId: String,
            source: File,
        ): SightingPhoto = saveCompressed(sightingId, persist = true) { photoId ->
            photoStore.saveCompressedCopy(sightingId, photoId, source)
        }

        override suspend fun saveDraftFromUri(
            sightingId: String,
            source: Uri,
            sortOrder: Int,
        ): SightingPhoto = saveCompressed(sightingId, persist = false, sortOrder = sortOrder) { photoId ->
            photoStore.saveCompressedCopy(sightingId, photoId, source)
        }

        override suspend fun saveDraftFromFile(
            sightingId: String,
            source: File,
            sortOrder: Int,
        ): SightingPhoto = saveCompressed(sightingId, persist = false, sortOrder = sortOrder) { photoId ->
            photoStore.saveCompressedCopy(sightingId, photoId, source)
        }

        override suspend fun persistDraftPhotos(photos: List<SightingPhoto>) {
            photos.forEach { photo -> photoDao.insert(photo.toEntity()) }
        }

        override suspend fun restoreDraftPhotos(sightingId: String): List<SightingPhoto> =
            photoStore.listPhotoFiles(sightingId).mapIndexed { index, file ->
                SightingPhoto(
                    id = file.nameWithoutExtension,
                    sightingId = sightingId,
                    filePath = file.absolutePath,
                    createdAtEpoch = file.lastModified(),
                    sortOrder = index,
                )
            }

        override fun discardDraftFiles(sightingId: String) {
            photoStore.deleteSightingPhotos(sightingId)
        }

        override fun deleteDraftPhotoFile(path: String) {
            photoStore.deletePhotoFile(path)
        }

        override fun createCameraCaptureFile(): File = photoStore.createCameraCaptureFile()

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
            persist: Boolean,
            sortOrder: Int? = null,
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
                    sortOrder = sortOrder ?: (photoDao.maxSortOrder(sightingId) + 1),
                )
            if (persist) {
                photoDao.insert(photo.toEntity())
            }
            return photo
        }
    }
