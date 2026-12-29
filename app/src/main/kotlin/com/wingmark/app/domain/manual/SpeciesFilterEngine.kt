package com.wingmark.app.domain.manual

/**
 * Offline trait filter for the manual identification wizard.
 * Multi-select within a step = OR; between steps = AND (see MANUAL_IDENTIFICATION.md §5).
 */
class SpeciesFilterEngine {
    fun filter(
        candidateIds: List<String>,
        state: FilterState,
        traitsIndex: SpeciesTraitsIndex,
    ): List<String> {
        val active = state.activeSelections()
        if (active.isEmpty()) {
            return candidateIds
        }
        return candidateIds.filter { speciesId ->
            matches(speciesId, active, traitsIndex)
        }
    }

    fun countRemaining(
        candidateIds: List<String>,
        state: FilterState,
        traitsIndex: SpeciesTraitsIndex,
    ): Int = filter(candidateIds, state, traitsIndex).size

    private fun matches(
        speciesId: String,
        activeSelections: Map<String, Set<String>>,
        traitsIndex: SpeciesTraitsIndex,
    ): Boolean =
        activeSelections.all { (traitKey, chosenValues) ->
            val speciesValues = traitsIndex.traitValues(speciesId, traitKey)
            speciesValues.intersect(chosenValues).isNotEmpty()
        }
}
