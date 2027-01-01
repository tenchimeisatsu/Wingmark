package com.wingmark.app.domain.catalog

import com.wingmark.app.domain.manual.FilterState
import com.wingmark.app.domain.manual.SpeciesFilterEngine
import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.app.domain.manual.SpeciesTraitsIndex
import com.wingmark.core.database.entity.SpeciesEntity

/** Отбор видов справочника по уже загруженным полям каталога. */
class CatalogBrowseFilterEngine(
    private val traitEngine: SpeciesFilterEngine = SpeciesFilterEngine(),
) {
    fun filter(
        species: List<SpeciesEntity>,
        filter: CatalogBrowseFilter,
        traitsIndex: SpeciesTraitsIndex,
    ): List<SpeciesEntity> {
        if (!filter.isActive) {
            return species
        }
        val traitState = traitFilterState(filter)
        val traitMatchedIds =
            if (traitState.activeSelections().isEmpty()) {
                null
            } else {
                traitEngine.filter(species.map { it.id }, traitState, traitsIndex).toSet()
            }
        return species.filter { item ->
            (traitMatchedIds == null || item.id in traitMatchedIds) &&
                (filter.breedingStatuses.isEmpty() || item.breedingStatus in filter.breedingStatuses) &&
                (filter.families.isEmpty() || item.familyRu in filter.families)
        }
    }

    private fun traitFilterState(filter: CatalogBrowseFilter): FilterState {
        var state = FilterState()
        if (filter.sizes.isNotEmpty()) {
            state = state.withSelection(SpeciesTraitKeys.SIZE, filter.sizes)
        }
        if (filter.habitats.isNotEmpty()) {
            state = state.withSelection(SpeciesTraitKeys.HABITAT, filter.habitats)
        }
        if (filter.colors.isNotEmpty()) {
            state = state.withSelection(SpeciesTraitKeys.PRIMARY_COLOR, filter.colors)
        }
        if (filter.beaks.isNotEmpty()) {
            state = state.withSelection(SpeciesTraitKeys.BEAK_SHAPE, filter.beaks)
        }
        return state
    }
}
