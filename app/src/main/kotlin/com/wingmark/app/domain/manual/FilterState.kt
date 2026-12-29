package com.wingmark.app.domain.manual

/**
 * User selections in the manual wizard: trait key → chosen values.
 * Empty set for a key means the step was skipped.
 */
data class FilterState(
    val selections: Map<String, Set<String>> = emptyMap(),
) {
    fun withSelection(key: String, values: Set<String>): FilterState =
        if (values.isEmpty()) {
            copy(selections = selections - key)
        } else {
            copy(selections = selections + (key to values))
        }

    /** Drops skipped steps and optional «any» season hint. */
    fun activeSelections(): Map<String, Set<String>> =
        selections
            .mapValues { (traitKey, values) ->
                values.filterNot { value ->
                    traitKey == SpeciesTraitKeys.SEASON_HINT && value == SpeciesTraitKeys.SEASON_ANY
                }.toSet()
            }
            .filterValues { it.isNotEmpty() }
}
