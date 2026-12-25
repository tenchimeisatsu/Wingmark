package com.wingmark.app.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.catalog.SpeciesFieldGuide
import com.wingmark.app.catalog.SpeciesIllustrationDiskCache
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.SpeciesReferenceArticle
import com.wingmark.app.catalog.SpeciesReferenceLoader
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SpeciesDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        getSpeciesUseCase: GetSpeciesUseCase,
        observeSightingsForSpeciesUseCase: ObserveSightingsForSpeciesUseCase,
        private val referenceLoader: SpeciesReferenceLoader,
        private val illustrationDiskCache: SpeciesIllustrationDiskCache,
        val mapProvider: MapProvider,
    ) : ViewModel() {
        val speciesId: String = checkNotNull(savedStateHandle["speciesId"])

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

        private val _photos = MutableStateFlow<List<SpeciesPhoto>>(emptyList())
        val photos: StateFlow<List<SpeciesPhoto>> = _photos.asStateFlow()

        private val _article = MutableStateFlow<SpeciesReferenceArticle?>(null)
        val article: StateFlow<SpeciesReferenceArticle?> = _article.asStateFlow()

        private val _referenceLoading = MutableStateFlow(true)
        val referenceLoading: StateFlow<Boolean> = _referenceLoading.asStateFlow()

        init {
            viewModelScope.launch {
                val loaded = getSpeciesUseCase(speciesId)
                if (loaded != null) {
                    val gallery = referenceLoader.loadGallery(loaded.scientificName)
                    _photos.value = gallery
                    gallery.firstOrNull()?.url?.let { url ->
                        illustrationDiskCache.rememberRemoteUrl(loaded.scientificName, url)
                        val local = illustrationDiskCache.localImageFile(loaded.id)
                        val replaceThumbnail = !local.isFile || local.length() < 48_000L
                        illustrationDiskCache.persistFromUrl(
                            speciesId = loaded.id,
                            imageUrl = url,
                            overwrite = replaceThumbnail,
                        )
                    }
                    _article.value =
                        referenceLoader.loadReferenceArticle(loaded.scientificName)
                            ?.let(SpeciesFieldGuide::shorten)
                }
                _referenceLoading.value = false
            }
        }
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
