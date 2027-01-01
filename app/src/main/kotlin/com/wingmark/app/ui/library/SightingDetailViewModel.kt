package com.wingmark.app.ui.library

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.SpeciesReferenceLoader
import com.wingmark.app.data.photo.SightingPhotoStore
import com.wingmark.app.domain.usecase.AddSightingPhotoUseCase
import com.wingmark.app.domain.usecase.DeleteSightingPhotoUseCase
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
import java.io.File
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
    val isAddingPhotos: Boolean = false,
    val photoError: String? = null,
    val isDeletingPhoto: Boolean = false,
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
        private val addSightingPhotoUseCase: AddSightingPhotoUseCase,
        private val deleteSightingPhotoUseCase: DeleteSightingPhotoUseCase,
        private val photoStore: SightingPhotoStore,
        private val referenceLoader: SpeciesReferenceLoader,
    ) : ViewModel() {
        private val sightingId: String = checkNotNull(savedStateHandle["sightingId"])

        private val _uiState = MutableStateFlow(SightingDetailUiState())
        val uiState: StateFlow<SightingDetailUiState> = _uiState.asStateFlow()

        private var pendingCameraFile: File? = null

        init {
            refresh()
        }

        fun refresh() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true) }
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

        fun createCameraCaptureFile(): File {
            val file = photoStore.createCameraCaptureFile()
            pendingCameraFile = file
            return file
        }

        fun onCameraCaptureResult(success: Boolean) {
            val file = pendingCameraFile
            pendingCameraFile = null
            if (!success || file == null || !file.isFile || file.length() == 0L) {
                file?.delete()
                return
            }
            addCapturedPhoto(file)
        }

        fun addGalleryPhotos(uris: List<Uri>) {
            if (uris.isEmpty()) return
            viewModelScope.launch {
                _uiState.update { it.copy(isAddingPhotos = true, photoError = null) }
                var failed = 0
                uris.forEach { uri ->
                    runCatching {
                        addSightingPhotoUseCase.fromUri(sightingId, uri)
                    }.onFailure { failed++ }
                }
                reloadOwnPhotos()
                _uiState.update {
                    it.copy(
                        isAddingPhotos = false,
                        photoError =
                            if (failed > 0) {
                                "Не все фото удалось сохранить. Попробуйте ещё раз."
                            } else {
                                null
                            },
                    )
                }
            }
        }

        fun deletePhoto(photoId: String, onDeleted: () -> Unit = {}) {
            viewModelScope.launch {
                _uiState.update { it.copy(isDeletingPhoto = true, photoError = null) }
                runCatching {
                    deleteSightingPhotoUseCase(photoId)
                }.onSuccess {
                    reloadOwnPhotos()
                    _uiState.update { it.copy(isDeletingPhoto = false) }
                    onDeleted()
                }.onFailure {
                    _uiState.update {
                        it.copy(
                            isDeletingPhoto = false,
                            photoError = "Фото не удалось удалить. Попробуйте ещё раз.",
                        )
                    }
                }
            }
        }

        fun onCameraPermissionDenied() {
            _uiState.update {
                it.copy(photoError = "Чтобы сделать снимок, нужен доступ к камере.")
            }
        }

        fun clearPhotoError() {
            _uiState.update { it.copy(photoError = null) }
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

        private fun addCapturedPhoto(file: File) {
            viewModelScope.launch {
                _uiState.update { it.copy(isAddingPhotos = true, photoError = null) }
                runCatching {
                    addSightingPhotoUseCase.fromFile(sightingId, file)
                }.onSuccess {
                    reloadOwnPhotos()
                    _uiState.update { it.copy(isAddingPhotos = false) }
                }.onFailure {
                    _uiState.update {
                        it.copy(
                            isAddingPhotos = false,
                            photoError = "Снимок не удалось сохранить. Попробуйте ещё раз.",
                        )
                    }
                }
                file.delete()
            }
        }

        private suspend fun reloadOwnPhotos() {
            val ownPhotos = getSightingPhotosUseCase(sightingId)
            _uiState.update { it.copy(ownPhotos = ownPhotos) }
        }
    }
