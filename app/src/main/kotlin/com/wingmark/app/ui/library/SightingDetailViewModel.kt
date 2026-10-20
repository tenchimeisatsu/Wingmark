package com.wingmark.app.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.usecase.DeleteSightingUseCase
import com.wingmark.app.domain.usecase.GetSightingUseCase
import com.wingmark.app.domain.usecase.GetSpeciesUseCase
import com.wingmark.app.domain.usecase.GetWeatherSnapshotUseCase
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.Species
import com.wingmark.core.model.WeatherSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SightingDetailUiState(
    val sighting: Sighting? = null,
    val species: Species? = null,
    val weather: WeatherSnapshot? = null,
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
    ) : ViewModel() {
        private val sightingId: String = checkNotNull(savedStateHandle["sightingId"])

        private val _uiState = MutableStateFlow(SightingDetailUiState())
        val uiState: StateFlow<SightingDetailUiState> = _uiState.asStateFlow()

        init {
            refresh()
        }

        fun refresh() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true) }
                val sighting = getSightingUseCase(sightingId)
                val species = sighting?.let { getSpeciesUseCase(it.speciesId) }
                val weather = getWeatherSnapshotUseCase(sightingId)
                _uiState.update {
                    it.copy(
                        sighting = sighting,
                        species = species,
                        weather = weather,
                        isLoading = false,
                    )
                }
            }
        }

        fun delete(onSuccess: () -> Unit) {
            viewModelScope.launch {
                _uiState.update { it.copy(isDeleting = true, deleteError = null) }
                try {
                    deleteSightingUseCase(sightingId)
                    _uiState.update { it.copy(isDeleting = false) }
                    onSuccess()
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            deleteError = e.message ?: "Не удалось удалить",
                        )
                    }
                }
            }
        }

        fun clearDeleteError() {
            _uiState.update { it.copy(deleteError = null) }
        }
    }
