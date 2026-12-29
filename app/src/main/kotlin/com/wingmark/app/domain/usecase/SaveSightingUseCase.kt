package com.wingmark.app.domain.usecase

import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.core.model.Sighting
import javax.inject.Inject

class SaveSightingUseCase
    @Inject
    constructor(
        private val sightingRepository: SightingRepository,
    ) {
        suspend operator fun invoke(sighting: Sighting) {
            sightingRepository.save(sighting)
        }
    }
