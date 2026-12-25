package com.wingmark.app.ui.sighting

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
        val mapProvider: MapProvider,
    ) : ViewModel() {
        private val speciesId: String = checkNotNull(savedStateHandle["speciesId"])

        private val _species = MutableStateFlow<Species?>(null)
        val species: StateFlow<Species?> = _species.asStateFlow()

        init {
            viewModelScope.launch {
                _species.value = getSpeciesUseCase(speciesId)
            }
        }
    }
