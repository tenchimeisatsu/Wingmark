package com.wingmark.app.domain.usecase

import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.core.model.Sighting
import javax.inject.Inject

class GetSightingUseCase
    @Inject
    constructor(
        private val sightingRepository: SightingRepository,
    ) {
        suspend operator fun invoke(sightingId: String): Sighting? =
            sightingRepository.getById(sightingId)
    }
