package com.wingmark.app.domain.catalog

import com.wingmark.app.catalog.SpeciesTraitLabels
import com.wingmark.app.domain.manual.SpeciesTraitsIndex
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.model.BreedingStatus

/** Варианты фильтров, которые реально встречаются в загруженном каталоге. */
data class CatalogBrowseFilterOptions(
    val sizes: List<String> = emptyList(),
    val habitats: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val beaks: List<String> = emptyList(),
    val breedingStatuses: List<BreedingStatus> = emptyList(),
    val families: List<String> = emptyList(),
) {
    companion object {
        fun fromCatalog(
            species: List<SpeciesEntity>,
            traitsIndex: SpeciesTraitsIndex,
        ): CatalogBrowseFilterOptions =
            CatalogBrowseFilterOptions(
                sizes = present(SpeciesTraitLabels.SIZE_ORDER, traitsIndex.valuesForKey(SpeciesTraitLabels.SIZE_KEY)),
                habitats =
                    present(
                        SpeciesTraitLabels.HABITAT_ORDER,
                        traitsIndex.valuesForKey(SpeciesTraitLabels.HABITAT_KEY),
                    ),
                colors = present(SpeciesTraitLabels.COLOR_ORDER, traitsIndex.valuesForKey(SpeciesTraitLabels.COLOR_KEY)),
                beaks = present(SpeciesTraitLabels.BEAK_ORDER, traitsIndex.valuesForKey(SpeciesTraitLabels.BEAK_KEY)),
                breedingStatuses =
                    BreedingStatus.entries.filter { status ->
                        species.any { it.breedingStatus == status }
                    },
                families =
                    species
                        .map { it.familyRu }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .sorted(),
            )

        private fun present(
            order: List<String>,
            values: Set<String>,
        ): List<String> = order.filter { it in values }
    }
}
