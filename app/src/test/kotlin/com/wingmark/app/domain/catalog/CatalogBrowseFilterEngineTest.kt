package com.wingmark.app.domain.catalog

import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.app.domain.manual.SpeciesTraitsIndex
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.model.BreedingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CatalogBrowseFilterEngineTest {
    private lateinit var engine: CatalogBrowseFilterEngine
    private lateinit var traitsIndex: SpeciesTraitsIndex
    private lateinit var species: List<SpeciesEntity>

    @Before
    fun setUp() {
        engine = CatalogBrowseFilterEngine()
        traitsIndex = SpeciesTraitsIndex.fromRows(sampleTraitRows())
        species = sampleSpecies()
    }

    @Test
    fun emptyFilterReturnsAllSpecies() {
        val result = engine.filter(species, CatalogBrowseFilter(), traitsIndex)
        assertEquals(species, result)
    }

    @Test
    fun sizeSparrowKeepsOnlySparrowSizedBirds() {
        val result =
            engine.filter(
                species,
                CatalogBrowseFilter(sizes = setOf("sparrow")),
                traitsIndex,
            )
        assertEquals(listOf(GREAT_TIT, SPOTTED_WOODPECKER, CROSSBILL), result.map { it.id })
    }

    @Test
    fun sizeValuesInsideGroupAreOr() {
        val result =
            engine.filter(
                species,
                CatalogBrowseFilter(sizes = setOf("tiny", "goose")),
                traitsIndex,
            )
        assertEquals(listOf(WHITE_STORK, GOLDCREST), result.map { it.id })
    }

    @Test
    fun habitatAndColorCombineWithAnd() {
        val result =
            engine.filter(
                species,
                CatalogBrowseFilter(
                    habitats = setOf("forest"),
                    colors = setOf("yellow"),
                ),
                traitsIndex,
            )
        assertEquals(listOf(GREAT_TIT), result.map { it.id })
    }

    @Test
    fun breedingStatusAndFamilyUseCatalogFields() {
        val result =
            engine.filter(
                species,
                CatalogBrowseFilter(
                    breedingStatuses = setOf(BreedingStatus.VAGRANT),
                    families = setOf("Аистовые"),
                ),
                traitsIndex,
            )
        assertTrue(result.isEmpty())

        val nestingStorks =
            engine.filter(
                species,
                CatalogBrowseFilter(
                    breedingStatuses = setOf(BreedingStatus.NESTING),
                    families = setOf("Аистовые"),
                ),
                traitsIndex,
            )
        assertEquals(listOf(WHITE_STORK), nestingStorks.map { it.id })
    }

    @Test
    fun beakCrossbillKeepsOnlyMatchingSpecies() {
        val result =
            engine.filter(
                species,
                CatalogBrowseFilter(beaks = setOf("crossbill")),
                traitsIndex,
            )
        assertEquals(listOf(CROSSBILL), result.map { it.id })
    }

    private companion object {
        const val GREAT_TIT = "gretit1"
        const val SPOTTED_WOODPECKER = "grswoo"
        const val WHITE_STORK = "whisto1"
        const val GOLDCREST = "goldcr1"
        const val CROSSBILL = "redcro"

        fun sampleSpecies(): List<SpeciesEntity> =
            listOf(
                entity(GREAT_TIT, "Большая синица", "Синицевые", BreedingStatus.NESTING),
                entity(SPOTTED_WOODPECKER, "Пёстрый дятел", "Дятловые", BreedingStatus.NESTING),
                entity(WHITE_STORK, "Белый аист", "Аистовые", BreedingStatus.NESTING),
                entity(GOLDCREST, "Желтоголовый королёк", "Корольковые", BreedingStatus.NESTING),
                entity(CROSSBILL, "Клёст-еловик", "Вьюрковые", BreedingStatus.NESTING),
            )

        fun entity(
            id: String,
            name: String,
            family: String,
            status: BreedingStatus,
        ) = SpeciesEntity(
            id = id,
            scientificName = id,
            commonNameRu = name,
            ebirdCode = id,
            familyRu = family,
            orderName = "Passeriformes",
            breedingStatus = status,
            descriptionShort = name,
        )

        fun sampleTraitRows(): List<SpeciesTraitsIndex.TraitRow> =
            listOf(
                row(GREAT_TIT, SpeciesTraitKeys.SIZE, "sparrow"),
                row(GREAT_TIT, SpeciesTraitKeys.HABITAT, "forest"),
                row(GREAT_TIT, SpeciesTraitKeys.HABITAT, "urban"),
                row(GREAT_TIT, SpeciesTraitKeys.PRIMARY_COLOR, "green"),
                row(GREAT_TIT, SpeciesTraitKeys.PRIMARY_COLOR, "yellow"),
                row(GREAT_TIT, SpeciesTraitKeys.BEAK_SHAPE, "thin"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.SIZE, "sparrow"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.HABITAT, "forest"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.PRIMARY_COLOR, "black"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.BEAK_SHAPE, "medium"),
                row(WHITE_STORK, SpeciesTraitKeys.SIZE, "goose"),
                row(WHITE_STORK, SpeciesTraitKeys.HABITAT, "wetland"),
                row(WHITE_STORK, SpeciesTraitKeys.PRIMARY_COLOR, "white"),
                row(WHITE_STORK, SpeciesTraitKeys.BEAK_SHAPE, "flat"),
                row(GOLDCREST, SpeciesTraitKeys.SIZE, "tiny"),
                row(GOLDCREST, SpeciesTraitKeys.HABITAT, "forest"),
                row(GOLDCREST, SpeciesTraitKeys.PRIMARY_COLOR, "green"),
                row(GOLDCREST, SpeciesTraitKeys.BEAK_SHAPE, "thin"),
                row(CROSSBILL, SpeciesTraitKeys.SIZE, "sparrow"),
                row(CROSSBILL, SpeciesTraitKeys.HABITAT, "forest"),
                row(CROSSBILL, SpeciesTraitKeys.PRIMARY_COLOR, "red"),
                row(CROSSBILL, SpeciesTraitKeys.BEAK_SHAPE, "crossbill"),
            )

        fun row(
            speciesId: String,
            key: String,
            value: String,
        ) = SpeciesTraitsIndex.TraitRow(speciesId, key, value)
    }
}
