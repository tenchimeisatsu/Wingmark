package com.wingmark.app.domain.usecase

import com.wingmark.app.domain.repository.SightingRepository
import javax.inject.Inject

class DeleteSightingUseCase
    @Inject
    constructor(
        private val sightingRepository: SightingRepository,
    ) {
        suspend operator fun invoke(sightingId: String) {
            sightingRepository.deleteById(sightingId)
        }
    }
