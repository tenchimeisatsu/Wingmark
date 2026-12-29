package com.wingmark.app.domain.usecase

import com.wingmark.app.domain.repository.SpeciesRepository
import com.wingmark.core.model.Species
import javax.inject.Inject

class GetSpeciesUseCase
    @Inject
    constructor(
        private val speciesRepository: SpeciesRepository,
    ) {
        suspend operator fun invoke(speciesId: String): Species? =
            speciesRepository.getById(speciesId)
    }
