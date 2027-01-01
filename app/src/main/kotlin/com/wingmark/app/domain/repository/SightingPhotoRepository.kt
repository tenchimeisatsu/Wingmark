package com.wingmark.app.domain.repository

import android.net.Uri
import com.wingmark.core.model.SightingPhoto
import java.io.File

interface SightingPhotoRepository {
    suspend fun getBySightingId(sightingId: String): List<SightingPhoto>

    suspend fun addFromUri(
        sightingId: String,
        source: Uri,
    ): SightingPhoto

    suspend fun addFromFile(
        sightingId: String,
        source: File,
    ): SightingPhoto

    suspend fun deleteById(photoId: String)

    suspend fun deleteBySightingId(sightingId: String)
}
