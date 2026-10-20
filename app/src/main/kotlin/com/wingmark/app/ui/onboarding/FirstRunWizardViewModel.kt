package com.wingmark.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.catalog.CatalogPackException
import com.wingmark.app.data.AppPreferences
import com.wingmark.app.domain.repository.CatalogPackRepository
import com.wingmark.app.domain.repository.CatalogPackStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FirstRunStep {
    Welcome,
    Catalog,
    Permissions,
    Done,
}

data class FirstRunUiState(
    val step: FirstRunStep = FirstRunStep.Welcome,
    val catalogStatus: CatalogPackStatus = CatalogPackStatus(),
    val completing: Boolean = false,
)

@HiltViewModel
class FirstRunWizardViewModel
    @Inject
    constructor(
        private val appPreferences: AppPreferences,
        private val catalogPackRepository: CatalogPackRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(FirstRunUiState())
        val uiState: StateFlow<FirstRunUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                catalogPackRepository.refreshStatus()
            }
            viewModelScope.launch {
                catalogPackRepository.status.collect { status ->
                    _uiState.update { it.copy(catalogStatus = status) }
                }
            }
        }

        fun onNextStep() {
            _uiState.update { state ->
                state.copy(step = state.step.nextOrSelf())
            }
        }

        fun onPreviousStep() {
            _uiState.update { state ->
                state.copy(step = state.step.previousOrSelf())
            }
        }

        fun downloadCatalogPack() {
            if (_uiState.value.catalogStatus.downloadInProgress) return
            viewModelScope.launch {
                try {
                    catalogPackRepository.downloadAndImport()
                } catch (_: CatalogPackException) {
                    // surfaced via catalogStatus.lastError
                }
            }
        }

        fun completeFirstRun() {
            if (_uiState.value.completing) return
            viewModelScope.launch {
                _uiState.update { it.copy(completing = true) }
                appPreferences.setFirstRunCompleted(true)
            }
        }

        private fun FirstRunStep.nextOrSelf(): FirstRunStep =
            when (this) {
                FirstRunStep.Welcome -> FirstRunStep.Catalog
                FirstRunStep.Catalog -> FirstRunStep.Permissions
                FirstRunStep.Permissions -> FirstRunStep.Done
                FirstRunStep.Done -> FirstRunStep.Done
            }

        private fun FirstRunStep.previousOrSelf(): FirstRunStep =
            when (this) {
                FirstRunStep.Welcome -> FirstRunStep.Welcome
                FirstRunStep.Catalog -> FirstRunStep.Welcome
                FirstRunStep.Permissions -> FirstRunStep.Catalog
                FirstRunStep.Done -> FirstRunStep.Permissions
            }
    }
