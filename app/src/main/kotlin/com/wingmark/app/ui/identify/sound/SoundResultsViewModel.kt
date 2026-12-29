package com.wingmark.app.ui.identify.sound

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.catalog.handbookBlurb
import com.wingmark.app.domain.repository.SpeciesRepository
import com.wingmark.app.ui.identify.manual.ManualWizardSession
import com.wingmark.core.birdnet.SoundPrediction
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SoundResultRowUi(
    val speciesId: String,
    val commonNameRu: String,
    val scientificName: String,
    val thumbnailAsset: String?,
    val confidence: Float,
    val confidencePercent: Int,
    val descriptionShort: String?,
)

data class SoundResultsUiState(
    val rows: List<SoundResultRowUi> = emptyList(),
    val expandedSpeciesId: String? = null,
    val isEmpty: Boolean = false,
)

@HiltViewModel
class SoundResultsViewModel
    @Inject
    constructor(
        private val session: SoundIdentifySession,
        private val speciesRepository: SpeciesRepository,
        private val manualWizardSession: ManualWizardSession,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SoundResultsUiState())
        val uiState: StateFlow<SoundResultsUiState> = _uiState.asStateFlow()

        init {
            viewModelScope.launch {
                val predictions = session.predictions
                if (predictions.isEmpty()) {
                    _uiState.update { it.copy(isEmpty = true) }
                    return@launch
                }
                val rows =
                    buildList {
                        for (prediction in predictions) {
                            val row = prediction.toRowUi(speciesRepository) ?: continue
                            add(row)
                        }
                    }
                _uiState.update {
                    it.copy(rows = rows, isEmpty = rows.isEmpty())
                }
            }
        }

        fun toggleExpanded(speciesId: String) {
            _uiState.update { state ->
                val next =
                    if (state.expandedSpeciesId == speciesId) {
                        null
                    } else {
                        speciesId
                    }
                state.copy(expandedSpeciesId = next)
            }
        }

        fun recordedAudioFilePath(): String? = session.recordedClip?.file?.absolutePath

        fun clearIdentifySession() {
            session.clear()
        }

        /** Opens manual wizard from full catalog (no Sound ID pre-filter). */
        fun prepareManualWizardFullCatalog() {
            manualWizardSession.clearPreFilter()
        }

        /** Restricts manual wizard to current Sound ID top candidates (≤5). */
        fun prepareManualWizardFromSoundResults() {
            val ids = _uiState.value.rows.map { it.speciesId }
            manualWizardSession.setPreFilterFromSoundResults(ids)
        }
    }

private suspend fun SoundPrediction.toRowUi(speciesRepository: SpeciesRepository): SoundResultRowUi? {
    val speciesId = catalogSpeciesId ?: return null
    val species = speciesRepository.getById(speciesId) ?: return null
    val clampedConfidence = confidence.coerceIn(0f, 1f)
    return SoundResultRowUi(
        speciesId = speciesId,
        commonNameRu = species.commonNameRu,
        scientificName = species.scientificName,
        thumbnailAsset = species.thumbnailAsset,
        confidence = clampedConfidence,
        confidencePercent = (clampedConfidence * 100).toInt(),
        descriptionShort = handbookBlurb(species.descriptionShort),
    )
}
