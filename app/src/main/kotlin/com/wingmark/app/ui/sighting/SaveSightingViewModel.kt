package com.wingmark.app.ui.sighting

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.repository.SightingPhotoRepository
import com.wingmark.app.domain.usecase.GetSightingUseCase
import com.wingmark.app.domain.usecase.GetSpeciesUseCase
import com.wingmark.app.domain.usecase.SaveSightingUseCase
import com.wingmark.app.location.DeviceLocationReader
import com.wingmark.app.location.PlaceNameResolver
import com.wingmark.app.location.PlaceSearchHit
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SightingPhoto
import com.wingmark.core.model.SyncStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SightingLocationUi {
    data object Loading : SightingLocationUi

    data object PermissionDenied : SightingLocationUi

    data object Unavailable : SightingLocationUi

    data class Coordinates(
        val latitude: Double,
        val longitude: Double,
    ) : SightingLocationUi
}

data class SaveSightingUiState(
    val speciesId: String = "",
    val commonNameRu: String = "",
    val scientificName: String = "",
    val observedAtEpochMillis: Long = 0L,
    val note: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val placeLabel: String = "",
    val location: SightingLocationUi = SightingLocationUi.Loading,
    val placeQuery: String = "",
    val placeSuggestions: List<PlaceSearchHit> = emptyList(),
    val isSearchingPlace: Boolean = false,
    val placeSearchAttempted: Boolean = false,
    val showMapPicker: Boolean = false,
    val savedConfirmation: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val editingSightingId: String? = null,
    val preservedPlaceLabel: String = "",
    val preservedAudioFilePath: String? = null,
    val preservedIdConfidence: Float? = null,
    val preservedIdSource: IdSource = IdSource.MANUAL,
    val preservedSyncStatus: SyncStatus = SyncStatus.LOCAL,
    val draftSightingId: String = "",
    val ownPhotos: List<SightingPhoto> = emptyList(),
    val isAddingPhotos: Boolean = false,
    val photoError: String? = null,
    val isDeletingPhoto: Boolean = false,
) {
    val isEditing: Boolean
        get() = editingSightingId != null

    val canSave: Boolean
        get() = speciesId.isNotBlank() && !isSaving && !isAddingPhotos
}

@HiltViewModel
class SaveSightingViewModel
    @Inject
    constructor(
        private val saveSightingUseCase: SaveSightingUseCase,
        private val getSightingUseCase: GetSightingUseCase,
        private val getSpeciesUseCase: GetSpeciesUseCase,
        private val deviceLocationReader: DeviceLocationReader,
        private val placeNameResolver: PlaceNameResolver,
        private val photoRepository: SightingPhotoRepository,
        private val savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SaveSightingUiState())
        val uiState: StateFlow<SaveSightingUiState> = _uiState.asStateFlow()

        private var pendingCameraFile: File? = null
        private var draftDiscarded = false
        private var discardingDraft = false

        fun prepare(
            speciesId: String,
            commonNameRu: String,
            scientificName: String,
            audioFilePath: String? = null,
            idConfidence: Float? = null,
            idSource: IdSource = IdSource.MANUAL,
        ) {
            val draftId =
                _uiState.value.draftSightingId.ifBlank {
                    savedStateHandle.get<String>(DRAFT_SIGHTING_ID_KEY).orEmpty()
                }.ifBlank { UUID.randomUUID().toString() }
            savedStateHandle[DRAFT_SIGHTING_ID_KEY] = draftId
            val existingPhotos = _uiState.value.ownPhotos
            _uiState.value =
                SaveSightingUiState(
                    speciesId = speciesId,
                    commonNameRu = commonNameRu,
                    scientificName = scientificName,
                    observedAtEpochMillis = System.currentTimeMillis(),
                    preservedAudioFilePath = audioFilePath,
                    preservedIdConfidence = idConfidence,
                    preservedIdSource = idSource,
                    draftSightingId = draftId,
                    ownPhotos = existingPhotos,
                )
            if (existingPhotos.isEmpty()) {
                viewModelScope.launch {
                    val restored = photoRepository.restoreDraftPhotos(draftId)
                    if (
                        restored.isNotEmpty() &&
                        !_uiState.value.isEditing &&
                        _uiState.value.draftSightingId == draftId &&
                        _uiState.value.ownPhotos.isEmpty()
                    ) {
                        _uiState.update { it.copy(ownPhotos = restored) }
                    }
                }
            }
        }

        fun loadForEdit(sightingId: String) {
            viewModelScope.launch {
                val sighting = getSightingUseCase(sightingId) ?: return@launch
                val species = getSpeciesUseCase(sighting.speciesId)
                val hasCoords = sighting.latitude != 0.0 || sighting.longitude != 0.0
                val ownPhotos = photoRepository.getBySightingId(sighting.id)
                _uiState.value =
                    SaveSightingUiState(
                        speciesId = sighting.speciesId,
                        commonNameRu = species?.commonNameRu ?: "",
                        scientificName = species?.scientificName ?: "",
                        observedAtEpochMillis = sighting.observedAtEpoch,
                        note = sighting.note,
                        latitude = sighting.latitude,
                        longitude = sighting.longitude,
                        placeLabel = sighting.placeLabel,
                        location =
                            if (hasCoords) {
                                SightingLocationUi.Coordinates(
                                    latitude = sighting.latitude,
                                    longitude = sighting.longitude,
                                )
                            } else {
                                SightingLocationUi.Unavailable
                            },
                        editingSightingId = sighting.id,
                        preservedPlaceLabel = sighting.placeLabel,
                        preservedAudioFilePath = sighting.audioFilePath,
                        preservedIdConfidence = sighting.idConfidence,
                        preservedIdSource = sighting.idSource,
                        preservedSyncStatus = sighting.syncStatus,
                        ownPhotos = ownPhotos,
                    )
            }
        }

        fun onNoteChange(note: String) {
            _uiState.update { it.copy(note = note) }
        }

        fun onPlaceLabelChange(placeLabel: String) {
            _uiState.update { it.copy(placeLabel = placeLabel) }
        }

        fun onPlaceQueryChange(query: String) {
            _uiState.update {
                it.copy(
                    placeQuery = query,
                    placeSuggestions = emptyList(),
                    placeSearchAttempted = false,
                )
            }
        }

        fun searchPlace() {
            val query = _uiState.value.placeQuery
            viewModelScope.launch {
                if (query.trim().length < 2) {
                    _uiState.update {
                        it.copy(
                            placeSuggestions = emptyList(),
                            isSearchingPlace = false,
                            placeSearchAttempted = false,
                        )
                    }
                    return@launch
                }
                _uiState.update { it.copy(isSearchingPlace = true) }
                val hits = placeNameResolver.search(query)
                _uiState.update {
                    it.copy(
                        placeSuggestions = hits,
                        isSearchingPlace = false,
                        placeSearchAttempted = true,
                    )
                }
            }
        }

        fun applyPlaceHit(hit: PlaceSearchHit) {
            _uiState.update {
                it.copy(
                    placeLabel = hit.label,
                    latitude = hit.latitude,
                    longitude = hit.longitude,
                    location = SightingLocationUi.Coordinates(hit.latitude, hit.longitude),
                    placeQuery = "",
                    placeSuggestions = emptyList(),
                    placeSearchAttempted = false,
                    showMapPicker = false,
                )
            }
        }

        fun setMapPickerVisible(visible: Boolean) {
            if (!visible) {
                _uiState.update { it.copy(showMapPicker = false) }
                return
            }
            // Карта открывается сразу внутри приложения, без ожидания GPS и без внешних карт.
            _uiState.update { it.copy(showMapPicker = true) }
            viewModelScope.launch {
                val state = _uiState.value
                if (state.latitude == 0.0 && state.longitude == 0.0) {
                    val coords = runCatching { deviceLocationReader.readCurrentLocation() }.getOrNull()
                    if (coords != null && _uiState.value.showMapPicker) {
                        _uiState.update {
                            it.copy(
                                latitude = coords.latitude,
                                longitude = coords.longitude,
                                location =
                                    SightingLocationUi.Coordinates(
                                        coords.latitude,
                                        coords.longitude,
                                    ),
                            )
                        }
                    }
                }
            }
        }

        fun readLocationForMapPicker(
            onLocated: (latitude: Double, longitude: Double) -> Unit,
            onUnavailable: () -> Unit,
        ) {
            viewModelScope.launch {
                val coords = runCatching { deviceLocationReader.readCurrentLocation() }.getOrNull()
                if (coords == null) {
                    onUnavailable()
                } else {
                    onLocated(coords.latitude, coords.longitude)
                }
            }
        }

        fun applyMapPoint(
            latitude: Double,
            longitude: Double,
        ) {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        latitude = latitude,
                        longitude = longitude,
                        location = SightingLocationUi.Coordinates(latitude, longitude),
                        showMapPicker = false,
                    )
                }
                val resolved = placeNameResolver.resolve(latitude, longitude)
                _uiState.update { state ->
                    state.copy(placeLabel = readablePlaceLabel(resolved))
                }
            }
        }

        fun onLocationPermissionDenied() {
            _uiState.update {
                it.copy(
                    location = SightingLocationUi.PermissionDenied,
                    latitude = 0.0,
                    longitude = 0.0,
                )
            }
        }

        fun fetchLocation() {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(location = SightingLocationUi.Loading)
                }
                val coords = deviceLocationReader.readCurrentLocation()
                if (coords == null) {
                    _uiState.update { state ->
                        state.copy(
                            latitude = 0.0,
                            longitude = 0.0,
                            location = SightingLocationUi.Unavailable,
                        )
                    }
                    return@launch
                }
                val resolved = placeNameResolver.resolve(coords.latitude, coords.longitude)
                _uiState.update { state ->
                    state.copy(
                        latitude = coords.latitude,
                        longitude = coords.longitude,
                        placeLabel = state.placeLabel.ifBlank { readablePlaceLabel(resolved) },
                        location =
                            SightingLocationUi.Coordinates(
                                latitude = coords.latitude,
                                longitude = coords.longitude,
                            ),
                    )
                }
            }
        }

        fun setObservedAtEpochMillis(epochMillis: Long) {
            _uiState.update { it.copy(observedAtEpochMillis = epochMillis) }
        }

        fun applyDate(dateMillisUtc: Long) {
            val zone = ZoneId.systemDefault()
            val current =
                Instant.ofEpochMilli(_uiState.value.observedAtEpochMillis)
                    .atZone(zone)
            val newDate =
                Instant.ofEpochMilli(dateMillisUtc)
                    .atZone(zone)
                    .toLocalDate()
            val combined =
                newDate
                    .atTime(current.toLocalTime())
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
            setObservedAtEpochMillis(combined)
        }

        fun applyTime(
            hour: Int,
            minute: Int,
        ) {
            val zone = ZoneId.systemDefault()
            val current =
                Instant.ofEpochMilli(_uiState.value.observedAtEpochMillis)
                    .atZone(zone)
            val combined =
                current
                    .toLocalDate()
                    .atTime(hour, minute)
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
            setObservedAtEpochMillis(combined)
        }

        private fun readablePlaceLabel(resolved: String): String =
            if (Regex("""-?\d+\.\d+,\s*-?\d+\.\d+""").matches(resolved.trim())) {
                ""
            } else {
                resolved
            }

        fun save(onSuccess: () -> Unit) {
            val state = _uiState.value
            if (!state.canSave) return
            viewModelScope.launch {
                _uiState.update { it.copy(isSaving = true, errorMessage = null) }
                try {
                    val sightingId =
                        state.editingSightingId
                            ?: state.draftSightingId.ifBlank { UUID.randomUUID().toString() }
                    saveSightingUseCase(
                        Sighting(
                            id = sightingId,
                            speciesId = state.speciesId,
                            observedAtEpoch = state.observedAtEpochMillis,
                            latitude = state.latitude,
                            longitude = state.longitude,
                            placeLabel = state.placeLabel.trim(),
                            note = state.note.trim(),
                            audioFilePath = state.preservedAudioFilePath,
                            idConfidence = state.preservedIdConfidence,
                            idSource = state.preservedIdSource,
                            syncStatus = state.preservedSyncStatus,
                        ),
                    )
                    if (!state.isEditing && state.ownPhotos.isNotEmpty()) {
                        photoRepository.persistDraftPhotos(state.ownPhotos)
                    }
                    savedStateHandle.remove<String>(DRAFT_SIGHTING_ID_KEY)
                    _uiState.update { it.copy(isSaving = false, savedConfirmation = true) }
                    onSuccess()
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = "Не удалось сохранить встречу. Попробуйте ещё раз.",
                        )
                    }
                }
            }
        }

        fun createCameraCaptureFile(): File {
            val file = photoRepository.createCameraCaptureFile()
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
            val editingId = _uiState.value.editingSightingId
            val sightingId = editingId ?: draftIdOrNull() ?: return
            viewModelScope.launch {
                _uiState.update { it.copy(isAddingPhotos = true, photoError = null) }
                var failed = 0
                uris.forEach { uri ->
                    runCatching {
                        if (editingId != null) {
                            photoRepository.addFromUri(sightingId, uri)
                        } else {
                            val sortOrder = _uiState.value.ownPhotos.size
                            photoRepository.saveDraftFromUri(sightingId, uri, sortOrder)
                        }
                    }.onSuccess { photo ->
                        if (editingId == null) {
                            rememberDraftPhoto(photo)
                        }
                    }.onFailure { failed++ }
                }
                if (editingId != null) {
                    reloadSavedPhotos(sightingId)
                }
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
            val photo = _uiState.value.ownPhotos.firstOrNull { it.id == photoId } ?: return
            val editing = _uiState.value.isEditing
            viewModelScope.launch {
                _uiState.update { it.copy(isDeletingPhoto = true, photoError = null) }
                runCatching {
                    if (editing) {
                        photoRepository.deleteById(photoId)
                    } else {
                        photoRepository.deleteDraftPhotoFile(photo.filePath)
                    }
                }.onSuccess {
                    _uiState.update {
                        it.copy(
                            ownPhotos = it.ownPhotos.filterNot { item -> item.id == photoId },
                            isDeletingPhoto = false,
                        )
                    }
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

        fun discardUnsavedDraft(onDone: () -> Unit) {
            val state = _uiState.value
            if (state.savedConfirmation || state.isEditing) {
                onDone()
                return
            }
            if (discardingDraft) return
            discardingDraft = true
            draftDiscarded = true
            viewModelScope.launch {
                val draftId = state.draftSightingId
                if (draftId.isNotBlank()) {
                    val existing = getSightingUseCase(draftId)
                    if (existing != null) {
                        if (state.ownPhotos.isNotEmpty()) {
                            runCatching { photoRepository.persistDraftPhotos(state.ownPhotos) }
                        }
                    } else {
                        photoRepository.discardDraftFiles(draftId)
                    }
                }
                savedStateHandle.remove<String>(DRAFT_SIGHTING_ID_KEY)
                discardingDraft = false
                onDone()
            }
        }

        private fun addCapturedPhoto(file: File) {
            val editingId = _uiState.value.editingSightingId
            val sightingId = editingId ?: draftIdOrNull()
            if (sightingId == null) {
                file.delete()
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(isAddingPhotos = true, photoError = null) }
                runCatching {
                    if (editingId != null) {
                        photoRepository.addFromFile(sightingId, file)
                    } else {
                        val sortOrder = _uiState.value.ownPhotos.size
                        photoRepository.saveDraftFromFile(sightingId, file, sortOrder)
                    }
                }.onSuccess { photo ->
                    if (editingId != null) {
                        reloadSavedPhotos(sightingId)
                    } else {
                        rememberDraftPhoto(photo)
                    }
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

        private suspend fun reloadSavedPhotos(sightingId: String) {
            val ownPhotos = photoRepository.getBySightingId(sightingId)
            _uiState.update { it.copy(ownPhotos = ownPhotos) }
        }

        private fun rememberDraftPhoto(photo: SightingPhoto) {
            if (draftDiscarded) {
                photoRepository.deleteDraftPhotoFile(photo.filePath)
                photoRepository.discardDraftFiles(photo.sightingId)
                return
            }
            _uiState.update { it.copy(ownPhotos = it.ownPhotos + photo) }
        }

        private fun draftIdOrNull(): String? =
            _uiState.value.draftSightingId.takeIf { it.isNotBlank() }

        companion object {
            const val DRAFT_SIGHTING_ID_KEY = "draftSightingId"
        }
    }
