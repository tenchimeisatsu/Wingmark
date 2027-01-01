package com.wingmark.app.testing

import android.net.Uri
import com.wingmark.app.domain.repository.SightingPhotoRepository
import com.wingmark.core.model.SightingPhoto
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeSightingPhotoRepository : SightingPhotoRepository {
    val persisted = mutableListOf<SightingPhoto>()
    val discardedSightingIds = mutableListOf<String>()
    private val drafts = mutableMapOf<String, MutableList<SightingPhoto>>()
    private val photoSightingIds = MutableStateFlow<List<String>>(emptyList())

    fun setSightingIdsWithPhotos(ids: List<String>) {
        photoSightingIds.value = ids
    }

    override suspend fun getBySightingId(sightingId: String): List<SightingPhoto> =
        persisted.filter { it.sightingId == sightingId } + drafts[sightingId].orEmpty()

    override fun observeSightingIdsWithPhotos(): Flow<List<String>> = photoSightingIds.asStateFlow()

    override suspend fun addFromUri(
        sightingId: String,
        source: Uri,
    ): SightingPhoto = persistPhoto(sightingId)

    override suspend fun addFromFile(
        sightingId: String,
        source: File,
    ): SightingPhoto = persistPhoto(sightingId)

    override suspend fun saveDraftFromUri(
        sightingId: String,
        source: Uri,
        sortOrder: Int,
    ): SightingPhoto = saveDraft(sightingId, sortOrder)

    override suspend fun saveDraftFromFile(
        sightingId: String,
        source: File,
        sortOrder: Int,
    ): SightingPhoto = saveDraft(sightingId, sortOrder)

    override suspend fun persistDraftPhotos(photos: List<SightingPhoto>) {
        persisted += photos
        photos.map { it.sightingId }.distinct().forEach { drafts.remove(it) }
        photoSightingIds.value = persisted.map { it.sightingId }.distinct()
    }

    override suspend fun restoreDraftPhotos(sightingId: String): List<SightingPhoto> =
        drafts[sightingId].orEmpty()

    override fun discardDraftFiles(sightingId: String) {
        discardedSightingIds += sightingId
        drafts.remove(sightingId)
    }

    override fun deleteDraftPhotoFile(path: String) {
        drafts.values.forEach { photos -> photos.removeAll { it.filePath == path } }
    }

    override fun createCameraCaptureFile(): File =
        File.createTempFile("sighting-capture", ".jpg").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4))
            deleteOnExit()
        }

    override suspend fun deleteById(photoId: String) {
        persisted.removeAll { it.id == photoId }
    }

    override suspend fun deleteBySightingId(sightingId: String) {
        persisted.removeAll { it.sightingId == sightingId }
        drafts.remove(sightingId)
    }

    private fun persistPhoto(sightingId: String): SightingPhoto {
        val photo =
            SightingPhoto(
                id = UUID.randomUUID().toString(),
                sightingId = sightingId,
                filePath = "/tmp/$sightingId-${persisted.size}.jpg",
                createdAtEpoch = 1L,
                sortOrder = persisted.count { it.sightingId == sightingId },
            )
        persisted += photo
        photoSightingIds.value = persisted.map { it.sightingId }.distinct()
        return photo
    }

    private fun saveDraft(
        sightingId: String,
        sortOrder: Int,
    ): SightingPhoto {
        val photo =
            SightingPhoto(
                id = UUID.randomUUID().toString(),
                sightingId = sightingId,
                filePath = "/tmp/$sightingId-$sortOrder.jpg",
                createdAtEpoch = 1L,
                sortOrder = sortOrder,
            )
        drafts.getOrPut(sightingId) { mutableListOf() }.add(photo)
        return photo
    }
}
