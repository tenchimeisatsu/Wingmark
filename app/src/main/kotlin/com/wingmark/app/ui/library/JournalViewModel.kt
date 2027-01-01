package com.wingmark.app.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.repository.SightingPhotoRepository
import com.wingmark.app.domain.usecase.GetLifeListUseCase
import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.mapper.toModel
import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.Species
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class JournalSightingItem(
    val sighting: Sighting,
    val species: Species?,
)

@HiltViewModel
class JournalViewModel
    @Inject
    constructor(
        sightingRepository: SightingRepository,
        getLifeListUseCase: GetLifeListUseCase,
        photoRepository: SightingPhotoRepository,
        private val speciesDao: SpeciesDao,
    ) : ViewModel() {
        val sightings: StateFlow<List<JournalSightingItem>> =
            sightingRepository
                .observeAllOrdered()
                .map { rows ->
                    val speciesById =
                        if (rows.isEmpty()) {
                            emptyMap()
                        } else {
                            speciesDao.getByIds(rows.map { it.speciesId }.distinct())
                                .associate { it.id to it.toModel() }
                        }
                    rows.map { sighting ->
                        JournalSightingItem(
                            sighting = sighting,
                            species = speciesById[sighting.speciesId],
                        )
                    }
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )

        val lifeList: StateFlow<List<LifeListEntry>> =
            getLifeListUseCase()
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )

        val photoSightingIdsBySpecies: StateFlow<Map<String, List<String>>> =
            combine(
                sightingRepository.observeAllOrdered(),
                photoRepository.observeSightingIdsWithPhotos(),
            ) { sightings, photoSightingIds ->
                val photoIds = photoSightingIds.toSet()
                sightings
                    .filter { it.id in photoIds }
                    .groupBy { it.speciesId }
                    .mapValues { (_, rows) -> rows.map { it.id } }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyMap(),
            )
    }
