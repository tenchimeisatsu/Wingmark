package com.wingmark.app.ui.sighting

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.usecase.GetSightingUseCase
import com.wingmark.app.domain.usecase.GetSpeciesUseCase
import com.wingmark.core.map.MapProvider
import com.wingmark.core.model.Species
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class LogSightingViewModel
    @Inject
    constructor(
        savedStateHandle: SavedStateHandle,
        private val getSpeciesUseCase: GetSpeciesUseCase,
        private val getSightingUseCase: GetSightingUseCase,
        val mapProvider: MapProvider,
    ) : ViewModel() {
        val speciesId: String? = savedStateHandle["speciesId"]
        val editSightingId: String? = savedStateHandle["sightingId"]
        val audioFilePath: String? =
            savedStateHandle.get<String>("audio")?.takeIf { it.isNotBlank() }
        val idConfidence: Float? =
            savedStateHandle.get<String>("confidence")?.toFloatOrNull()
        val idSource: String = savedStateHandle.get<String>("source") ?: "manual"

        private val _species = MutableStateFlow<Species?>(null)
        val species: StateFlow<Species?> = _species.asStateFlow()

        init {
            viewModelScope.launch {
                val id =
                    speciesId?.takeIf { it.isNotBlank() }
                        ?: editSightingId?.let { getSightingUseCase(it)?.speciesId }
                if (!id.isNullOrBlank()) {
                    _species.value = getSpeciesUseCase(id)
                }
            }
        }

    }
