package com.wingmark.app.domain.usecase

import com.wingmark.app.domain.repository.SightingPhotoRepository
import com.wingmark.core.model.SightingPhoto
import javax.inject.Inject

class GetSightingPhotosUseCase
    @Inject
    constructor(
        private val photoRepository: SightingPhotoRepository,
    ) {
        suspend operator fun invoke(sightingId: String): List<SightingPhoto> =
            photoRepository.getBySightingId(sightingId)
    }
