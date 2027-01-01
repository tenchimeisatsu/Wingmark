package com.wingmark.app.domain.repository

import android.net.Uri
import com.wingmark.core.model.SightingPhoto
import java.io.File
import kotlinx.coroutines.flow.Flow

interface SightingPhotoRepository {
    suspend fun getBySightingId(sightingId: String): List<SightingPhoto>

    fun observeSightingIdsWithPhotos(): Flow<List<String>>

    suspend fun addFromUri(
        sightingId: String,
        source: Uri,
    ): SightingPhoto

    suspend fun addFromFile(
        sightingId: String,
        source: File,
    ): SightingPhoto

    suspend fun saveDraftFromUri(
        sightingId: String,
        source: Uri,
        sortOrder: Int,
    ): SightingPhoto

    suspend fun saveDraftFromFile(
        sightingId: String,
        source: File,
        sortOrder: Int,
    ): SightingPhoto

    suspend fun persistDraftPhotos(photos: List<SightingPhoto>)

    suspend fun restoreDraftPhotos(sightingId: String): List<SightingPhoto>

    fun discardDraftFiles(sightingId: String)

    fun deleteDraftPhotoFile(path: String)

    fun createCameraCaptureFile(): File

    suspend fun deleteById(photoId: String)

    suspend fun deleteBySightingId(sightingId: String)
}
