package com.wingmark.app.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.usecase.GetSpeciesUseCase
import com.wingmark.app.domain.usecase.ObserveSightingsForSpeciesUseCase
import com.wingmark.core.map.MapPin
import com.wingmark.core.map.MapProvider
import com.wingmark.core.map.MapViewState
import com.wingmark.core.map.MapViewStateBuilder
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.Species
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class SpeciesDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        getSpeciesUseCase: GetSpeciesUseCase,
        observeSightingsForSpeciesUseCase: ObserveSightingsForSpeciesUseCase,
        val mapProvider: MapProvider,
    ) : ViewModel() {
        private val speciesId: String = checkNotNull(savedStateHandle["speciesId"])

        val species: StateFlow<Species?> =
            flow { emit(getSpeciesUseCase(speciesId)) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        val sightings: StateFlow<List<Sighting>> =
            observeSightingsForSpeciesUseCase(speciesId)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )

        val mapViewState: StateFlow<MapViewState> =
            sightings
                .map { list -> MapViewStateBuilder.fromGeotaggedSightings(list.toMapPins()) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = MapViewState(),
                )
    }

private fun List<Sighting>.toMapPins(): List<MapPin> =
    mapNotNull { sighting ->
        if (sighting.latitude == 0.0 && sighting.longitude == 0.0) {
            null
        } else {
            MapPin(
                id = sighting.id,
                latitude = sighting.latitude,
                longitude = sighting.longitude,
                title = sighting.placeLabel.takeIf { it.isNotBlank() },
            )
        }
    }
