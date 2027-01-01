package com.wingmark.app.domain.usecase

import android.net.Uri
import com.wingmark.app.domain.repository.SightingPhotoRepository
import com.wingmark.core.model.SightingPhoto
import java.io.File
import javax.inject.Inject

class AddSightingPhotoUseCase
    @Inject
    constructor(
        private val photoRepository: SightingPhotoRepository,
    ) {
        suspend fun fromUri(
            sightingId: String,
            source: Uri,
        ): SightingPhoto = photoRepository.addFromUri(sightingId, source)

        suspend fun fromFile(
            sightingId: String,
            source: File,
        ): SightingPhoto = photoRepository.addFromFile(sightingId, source)
    }
