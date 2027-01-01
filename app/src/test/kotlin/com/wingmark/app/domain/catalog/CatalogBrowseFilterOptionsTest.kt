package com.wingmark.app.domain.catalog

import com.wingmark.app.catalog.CatalogJsonParser
import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.app.domain.manual.SpeciesTraitsIndex
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogBrowseFilterOptionsTest {
    @Test
    fun bundledCatalogExposesOnlyPresentFilterValues() {
        val speciesFile = File("src/main/assets/catalog/species_ru_v1.json")
        val traitsFile = File("src/main/assets/catalog/traits_ru_v1.json")
        assertTrue(speciesFile.isFile)
        assertTrue(traitsFile.isFile)

        val species = CatalogJsonParser.parseSpeciesCatalog(speciesFile).species
        val traits =
            SpeciesTraitsIndex.fromRows(
                CatalogJsonParser.parseTraitsCatalog(traitsFile.readText()).map { entity ->
                    SpeciesTraitsIndex.TraitRow(
                        speciesId = entity.speciesId,
                        traitKey = entity.traitKey,
                        traitValue = entity.traitValue,
                    )
                },
            )
        val options = CatalogBrowseFilterOptions.fromCatalog(species, traits)

        assertEquals(listOf("tiny", "sparrow", "thrush", "crow", "goose", "eagle"), options.sizes)
        assertEquals(
            listOf("forest", "wetland", "water", "field", "urban", "mountain", "tundra", "coast"),
            options.habitats,
        )
        assertTrue(options.colors.containsAll(listOf("black", "white", "brown", "gray", "pink", "multicolor")))
        assertEquals(
            listOf("thin", "medium", "thick", "long", "hooked", "flat", "crossbill"),
            options.beaks,
        )
        assertTrue(options.breedingStatuses.isNotEmpty())
        assertFalse(options.families.isEmpty())
        assertTrue(options.families.contains("Утиные"))
        assertEquals(species.map { it.familyRu }.distinct().sorted(), options.families)
        assertEquals(species.size, traits.allSpeciesIds().size)
        assertTrue(traits.valuesForKey(SpeciesTraitKeys.SIZE).isNotEmpty())
        assertTrue(traits.valuesForKey("leg_color").isNotEmpty())
        assertTrue(traits.valuesForKey("season_hint").isNotEmpty())
    }
}
