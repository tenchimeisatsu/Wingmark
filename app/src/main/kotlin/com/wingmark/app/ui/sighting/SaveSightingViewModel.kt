package com.wingmark.app.ui.sighting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.usecase.GetSightingUseCase
import com.wingmark.app.domain.usecase.GetSpeciesUseCase
import com.wingmark.app.domain.usecase.SaveSightingUseCase
import com.wingmark.app.location.DeviceLocationReader
import com.wingmark.app.location.PlaceNameResolver
import com.wingmark.app.location.PlaceSearchHit
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SyncStatus
import dagger.hilt.android.lifecycle.HiltViewModel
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
) {
    val isEditing: Boolean
        get() = editingSightingId != null

    val canSave: Boolean
        get() = speciesId.isNotBlank() && !isSaving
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
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SaveSightingUiState())
        val uiState: StateFlow<SaveSightingUiState> = _uiState.asStateFlow()

        fun prepare(
            speciesId: String,
            commonNameRu: String,
            scientificName: String,
            audioFilePath: String? = null,
            idConfidence: Float? = null,
            idSource: IdSource = IdSource.MANUAL,
        ) {
            _uiState.value =
                SaveSightingUiState(
                    speciesId = speciesId,
                    commonNameRu = commonNameRu,
                    scientificName = scientificName,
                    observedAtEpochMillis = System.currentTimeMillis(),
                    preservedAudioFilePath = audioFilePath,
                    preservedIdConfidence = idConfidence,
                    preservedIdSource = idSource,
                )
        }

        fun loadForEdit(sightingId: String) {
            viewModelScope.launch {
                val sighting = getSightingUseCase(sightingId) ?: return@launch
                val species = getSpeciesUseCase(sighting.speciesId)
                val hasCoords = sighting.latitude != 0.0 || sighting.longitude != 0.0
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
                    saveSightingUseCase(
                        Sighting(
                            id = state.editingSightingId ?: UUID.randomUUID().toString(),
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
    }
