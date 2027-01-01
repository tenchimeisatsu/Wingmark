package com.wingmark.app.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.SpeciesReferenceLoader
import com.wingmark.app.domain.usecase.DeleteSightingUseCase
import com.wingmark.app.domain.usecase.GetSightingPhotosUseCase
import com.wingmark.app.domain.usecase.GetSightingUseCase
import com.wingmark.app.domain.usecase.GetSpeciesUseCase
import com.wingmark.app.domain.usecase.GetWeatherSnapshotUseCase
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SightingPhoto
import com.wingmark.core.model.Species
import com.wingmark.core.model.WeatherSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SightingDetailUiState(
    val sighting: Sighting? = null,
    val species: Species? = null,
    val weather: WeatherSnapshot? = null,
    val photos: List<SpeciesPhoto> = emptyList(),
    val photosLoading: Boolean = false,
    val ownPhotos: List<SightingPhoto> = emptyList(),
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    val deleteError: String? = null,
)

@HiltViewModel
class SightingDetailViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val getSightingUseCase: GetSightingUseCase,
        private val getSpeciesUseCase: GetSpeciesUseCase,
        private val deleteSightingUseCase: DeleteSightingUseCase,
        private val getWeatherSnapshotUseCase: GetWeatherSnapshotUseCase,
        private val getSightingPhotosUseCase: GetSightingPhotosUseCase,
        private val referenceLoader: SpeciesReferenceLoader,
    ) : ViewModel() {
        private val sightingId: String = checkNotNull(savedStateHandle["sightingId"])

        private val _uiState = MutableStateFlow(SightingDetailUiState())
        val uiState: StateFlow<SightingDetailUiState> = _uiState.asStateFlow()

        init {
            refresh()
        }

        fun refreshIfIdle() {
            if (_uiState.value.isLoading) return
            refresh(showLoading = false)
        }

        fun refresh(showLoading: Boolean = true) {
            viewModelScope.launch {
                if (showLoading) {
                    _uiState.update { it.copy(isLoading = true) }
                }
                val sighting = getSightingUseCase(sightingId)
                val species = sighting?.let { getSpeciesUseCase(it.speciesId) }
                val weather = getWeatherSnapshotUseCase(sightingId)
                val ownPhotos =
                    if (sighting != null) {
                        getSightingPhotosUseCase(sightingId)
                    } else {
                        emptyList()
                    }
                _uiState.update {
                    it.copy(
                        sighting = sighting,
                        species = species,
                        weather = weather,
                        ownPhotos = ownPhotos,
                        photosLoading = species != null,
                        isLoading = false,
                    )
                }
                val loadedSpecies = species
                loadedSpecies?.let { loaded ->
                    withContext(Dispatchers.IO) {
                        referenceLoader.peekGallery(loaded.scientificName)
                    }?.let { cached ->
                        _uiState.update {
                            it.copy(
                                photos = cached,
                                photosLoading = false,
                            )
                        }
                    }
                }
                val gallery =
                    loadedSpecies?.let { loaded ->
                        runCatching {
                            referenceLoader.loadGallery(loaded.scientificName, loaded.commonNameRu)
                        }.getOrDefault(emptyList())
                    }.orEmpty()
                _uiState.update {
                    it.copy(
                        photos = gallery,
                        photosLoading = false,
                    )
                }
            }
        }

        fun delete(onSuccess: () -> Unit) {
            viewModelScope.launch {
                _uiState.update { it.copy(isDeleting = true, deleteError = null) }
                try {
                    deleteSightingUseCase(sightingId)
                    _uiState.update { it.copy(isDeleting = false, sighting = null) }
                    onSuccess()
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            deleteError = "Встречу не удалось удалить. Попробуйте ещё раз.",
                        )
                    }
                }
            }
        }

        fun clearDeleteError() {
            _uiState.update { it.copy(deleteError = null) }
        }
    }
