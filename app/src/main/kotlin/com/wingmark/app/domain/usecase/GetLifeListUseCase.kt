package com.wingmark.app.domain.usecase

import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.core.model.LifeListEntry
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetLifeListUseCase
    @Inject
    constructor(
        private val sightingRepository: SightingRepository,
    ) {
        operator fun invoke(): Flow<List<LifeListEntry>> = sightingRepository.observeLifeList()
    }
