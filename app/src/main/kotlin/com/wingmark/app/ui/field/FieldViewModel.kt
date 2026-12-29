package com.wingmark.app.ui.field

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.mapper.toModel
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.Species
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class FieldSightingItem(
    val sighting: Sighting,
    val species: Species?,
)

@HiltViewModel
class FieldViewModel
    @Inject
    constructor(
        sightingRepository: SightingRepository,
        private val speciesDao: SpeciesDao,
    ) : ViewModel() {
        val recentSightings: StateFlow<List<FieldSightingItem>> =
            sightingRepository
                .observeAllOrdered()
                .map { sightings ->
                    val recent = sightings.take(5)
                    val speciesById =
                        if (recent.isEmpty()) {
                            emptyMap()
                        } else {
                            speciesDao.getByIds(recent.map { it.speciesId }.distinct())
                                .associate { it.id to it.toModel() }
                        }
                    recent.map { sighting ->
                        FieldSightingItem(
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
    }
