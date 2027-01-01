package com.wingmark.app.ui.identify.manual

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.manual.FilterState
import com.wingmark.app.domain.manual.SpeciesFilterEngine
import com.wingmark.app.domain.manual.SpeciesTraitsIndex
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesTraitDao
import com.wingmark.core.database.entity.SpeciesEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ManualWizardUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val currentStepIndex: Int = 0,
    val filterState: FilterState = FilterState(),
    val remainingCount: Int = 0,
    val showResults: Boolean = false,
    val resultSpecies: List<SpeciesEntity> = emptyList(),
    val isLoadingResults: Boolean = false,
    val steps: List<ManualWizardStepDef> = ManualWizardSteps.all,
    val returnToReview: Boolean = false,
)

@HiltViewModel
class ManualWizardViewModel
    @Inject
    constructor(
        private val speciesDao: SpeciesDao,
        private val speciesTraitDao: SpeciesTraitDao,
        private val manualWizardSession: ManualWizardSession,
    ) : ViewModel() {
        private val filterEngine = SpeciesFilterEngine()

        private var candidateIds: List<String> = emptyList()
        private lateinit var traitsIndex: SpeciesTraitsIndex

        private val _uiState = MutableStateFlow(ManualWizardUiState())
        val uiState: StateFlow<ManualWizardUiState> = _uiState.asStateFlow()

        val steps: List<ManualWizardStepDef>
            get() = _uiState.value.steps.ifEmpty { ManualWizardSteps.all }

        init {
            viewModelScope.launch {
                runCatching {
                    candidateIds =
                        manualWizardSession.consumePreFilter()
                            ?: speciesDao.getAllIds()
                    val traitRows =
                        speciesTraitDao.getAll().map { entity ->
                            SpeciesTraitsIndex.TraitRow(
                                speciesId = entity.speciesId,
                                traitKey = entity.traitKey,
                                traitValue = entity.traitValue,
                            )
                        }
                    traitsIndex = SpeciesTraitsIndex.fromRows(traitRows)
                    ManualWizardSteps.available(traitsIndex::valuesForKey)
                }.onSuccess { availableSteps ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            remainingCount = computeRemaining(FilterState()),
                            steps = availableSteps.ifEmpty { ManualWizardSteps.all },
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = "Не удалось открыть справочник для подбора.",
                        )
                    }
                }
            }
        }

        fun onToggleOption(
            traitKey: String,
            value: String,
            multiSelect: Boolean,
        ) {
            if (_uiState.value.isLoading || _uiState.value.showResults) return
            val current = _uiState.value.filterState.selections[traitKey].orEmpty()
            val updated =
                when {
                    multiSelect ->
                        if (value in current) {
                            current - value
                        } else {
                            current + value
                        }
                    value in current -> emptySet()
                    else -> setOf(value)
                }
            applyFilterState(_uiState.value.filterState.withSelection(traitKey, updated))
        }

        fun onSkipStep() {
            if (_uiState.value.showResults) return
            val step = steps.getOrNull(_uiState.value.currentStepIndex) ?: return
            if (step.kind == ManualWizardStepKind.TRAIT) {
                applyFilterState(_uiState.value.filterState.withSelection(step.traitKey, emptySet()))
            }
            advanceStep()
        }

        fun onNextStep() {
            if (_uiState.value.showResults) return
            advanceStep()
        }

        fun onEditTrait(traitKey: String) {
            val state = _uiState.value
            if (state.isLoading || state.showResults) return
            val current = steps.getOrNull(state.currentStepIndex) ?: return
            if (current.kind != ManualWizardStepKind.REVIEW) return
            val index =
                steps.indexOfFirst { step ->
                    step.kind == ManualWizardStepKind.TRAIT && step.traitKey == traitKey
                }
            if (index < 0) return
            _uiState.update {
                it.copy(
                    currentStepIndex = index,
                    returnToReview = true,
                )
            }
        }

        fun onPreviousStep() {
            val state = _uiState.value
            when {
                state.showResults ->
                    _uiState.update {
                        it.copy(
                            showResults = false,
                            resultSpecies = emptyList(),
                            currentStepIndex = steps.lastIndex,
                            returnToReview = false,
                        )
                    }
                state.returnToReview -> goToReview()
                state.currentStepIndex > 0 ->
                    _uiState.update { it.copy(currentStepIndex = it.currentStepIndex - 1) }
            }
        }

        fun canGoBack(): Boolean =
            _uiState.value.showResults || _uiState.value.currentStepIndex > 0

        private fun advanceStep() {
            if (_uiState.value.returnToReview) {
                goToReview()
                return
            }
            val index = _uiState.value.currentStepIndex
            if (index < steps.lastIndex) {
                _uiState.update { it.copy(currentStepIndex = index + 1) }
            } else {
                openResults()
            }
        }

        private fun goToReview() {
            val reviewIndex = steps.indexOfFirst { it.kind == ManualWizardStepKind.REVIEW }
            if (reviewIndex < 0) return
            _uiState.update {
                it.copy(
                    currentStepIndex = reviewIndex,
                    returnToReview = false,
                )
            }
        }

        private fun openResults() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingResults = true) }
                runCatching {
                    loadFilteredSpecies(_uiState.value.filterState)
                }.onSuccess { species ->
                    _uiState.update {
                        it.copy(
                            showResults = true,
                            resultSpecies = species,
                            isLoadingResults = false,
                        )
                    }
                }.onFailure {
                    _uiState.update {
                        it.copy(
                            isLoadingResults = false,
                            loadError = it.loadError ?: "Не удалось составить список видов.",
                        )
                    }
                }
            }
        }

        private fun applyFilterState(newState: FilterState) {
            _uiState.update {
                it.copy(
                    filterState = newState,
                    remainingCount = computeRemaining(newState),
                )
            }
        }

        private fun computeRemaining(state: FilterState): Int {
            if (!::traitsIndex.isInitialized || candidateIds.isEmpty()) return 0
            return filterEngine.countRemaining(candidateIds, state, traitsIndex)
        }

        private suspend fun loadFilteredSpecies(state: FilterState): List<SpeciesEntity> {
            val ids = filterEngine.filter(candidateIds, state, traitsIndex)
            if (ids.isEmpty()) return emptyList()
            return speciesDao.getByIds(ids)
        }
    }
