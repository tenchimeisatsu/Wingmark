package com.wingmark.app.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.catalog.SpeciesIllustrationDiskCache
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.SpeciesReferenceArticle
import com.wingmark.app.catalog.SpeciesReferenceLoader
import com.wingmark.app.catalog.coverPhoto
import com.wingmark.app.domain.repository.SightingPhotoRepository
import com.wingmark.app.domain.usecase.GetSpeciesUseCase
import com.wingmark.app.domain.usecase.ObserveSightingsForSpeciesUseCase
import com.wingmark.core.database.dao.SpeciesTraitDao
import com.wingmark.core.map.MapPin
import com.wingmark.core.map.MapProvider
import com.wingmark.core.map.MapViewState
import com.wingmark.core.map.MapViewStateBuilder
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.Species
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class SpeciesDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        getSpeciesUseCase: GetSpeciesUseCase,
        observeSightingsForSpeciesUseCase: ObserveSightingsForSpeciesUseCase,
        photoRepository: SightingPhotoRepository,
        private val referenceLoader: SpeciesReferenceLoader,
        private val illustrationDiskCache: SpeciesIllustrationDiskCache,
        private val speciesTraitDao: SpeciesTraitDao,
        val mapProvider: MapProvider,
    ) : ViewModel() {
        val speciesId: String = checkNotNull(savedStateHandle["speciesId"])
        val photosOnly: Boolean = savedStateHandle["photosOnly"] ?: false

        val species: StateFlow<Species?> =
            flow { emit(getSpeciesUseCase(speciesId)) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = null,
                )

        val sightings: StateFlow<List<Sighting>> =
            combine(
                observeSightingsForSpeciesUseCase(speciesId),
                photoRepository.observeSightingIdsWithPhotos(),
            ) { rows, photoSightingIds ->
                if (!photosOnly) {
                    rows
                } else {
                    val photoIds = photoSightingIds.toSet()
                    rows.filter { it.id in photoIds }
                }
            }.stateIn(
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

        private val _photosLoading = MutableStateFlow(true)
        val photosLoading: StateFlow<Boolean> = _photosLoading.asStateFlow()

        private val _article = MutableStateFlow<SpeciesReferenceArticle?>(null)
        val article: StateFlow<SpeciesReferenceArticle?> = _article.asStateFlow()

        private val _referenceLoading = MutableStateFlow(true)
        val referenceLoading: StateFlow<Boolean> = _referenceLoading.asStateFlow()

        private val _traits = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
        val traits: StateFlow<Map<String, Set<String>>> = _traits.asStateFlow()

        init {
            viewModelScope.launch {
                val loaded = getSpeciesUseCase(speciesId)
                if (loaded == null) {
                    _photosLoading.value = false
                    _referenceLoading.value = false
                    return@launch
                }
                _traits.value =
                    withContext(Dispatchers.IO) {
                        speciesTraitDao.getBySpeciesId(loaded.id)
                    }.groupBy { it.traitKey }
                        .mapValues { (_, rows) -> rows.map { it.traitValue }.toSet() }
                withContext(Dispatchers.IO) {
                    referenceLoader.peekGallery(loaded.scientificName)
                }?.let { cached ->
                    _photos.value = cached
                    _photosLoading.value = false
                }
                withContext(Dispatchers.IO) {
                    referenceLoader.peekArticle(loaded.scientificName)
                }?.let { cached ->
                    _article.value = cached
                    _referenceLoading.value = false
                }
                launch {
                    val gallery =
                        referenceLoader.loadGallery(loaded.scientificName, loaded.commonNameRu)
                    _photos.value = gallery
                    gallery.coverPhoto()?.let { photo ->
                        illustrationDiskCache.rememberRemotePhoto(loaded.scientificName, photo)
                        val replaceThumbnail = !illustrationDiskCache.hasLocalImage(loaded.id)
                        illustrationDiskCache.persistFromUrl(
                            speciesId = loaded.id,
                            photo = photo,
                            overwrite = replaceThumbnail,
                        )
                    }
                    _photosLoading.value = false
                }
                launch {
                    _article.value =
                        referenceLoader.loadReferenceArticle(
                            loaded.scientificName,
                            loaded.commonNameRu,
                        )
                    _referenceLoading.value = false
                }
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
