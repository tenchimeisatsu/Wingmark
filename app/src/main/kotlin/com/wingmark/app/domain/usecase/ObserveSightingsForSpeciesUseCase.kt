package com.wingmark.app.domain.usecase

import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.core.model.Sighting
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSightingsForSpeciesUseCase
    @Inject
    constructor(
        private val sightingRepository: SightingRepository,
    ) {
        operator fun invoke(speciesId: String): Flow<List<Sighting>> =
            sightingRepository.observeBySpeciesId(speciesId)
    }
