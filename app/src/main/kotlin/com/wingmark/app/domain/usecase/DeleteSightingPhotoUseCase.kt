package com.wingmark.app.domain.usecase

import com.wingmark.app.domain.repository.SightingPhotoRepository
import javax.inject.Inject

class DeleteSightingPhotoUseCase
    @Inject
    constructor(
        private val photoRepository: SightingPhotoRepository,
    ) {
        suspend operator fun invoke(photoId: String) {
            photoRepository.deleteById(photoId)
        }
    }
