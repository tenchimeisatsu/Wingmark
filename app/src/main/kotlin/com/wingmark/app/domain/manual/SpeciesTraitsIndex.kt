package com.wingmark.app.domain.manual

/**
 * In-memory index of catalog traits for offline filtering.
 * Built from flat rows (e.g. Room `species_traits` or JSON import).
 */
class SpeciesTraitsIndex private constructor(
    private val bySpecies: Map<String, Map<String, Set<String>>>,
) {
    fun traitValues(speciesId: String, traitKey: String): Set<String> =
        bySpecies[speciesId]?.get(traitKey).orEmpty()

    fun allSpeciesIds(): Set<String> = bySpecies.keys

    fun valuesForKey(traitKey: String): Set<String> =
        bySpecies.values.flatMap { keys -> keys[traitKey].orEmpty() }.toSet()

    data class TraitRow(
        val speciesId: String,
        val traitKey: String,
        val traitValue: String,
    )

    companion object {
        fun fromRows(rows: Iterable<TraitRow>): SpeciesTraitsIndex {
            val nested = linkedMapOf<String, MutableMap<String, MutableSet<String>>>()
            for (row in rows) {
                val perKey =
                    nested.getOrPut(row.speciesId) { linkedMapOf() }
                        .getOrPut(row.traitKey) { linkedSetOf() }
                perKey += row.traitValue
            }
            val frozen =
                nested.mapValues { (_, keys) ->
                    keys.mapValues { (_, values) -> values.toSet() }
                }
            return SpeciesTraitsIndex(frozen)
        }
    }
}
