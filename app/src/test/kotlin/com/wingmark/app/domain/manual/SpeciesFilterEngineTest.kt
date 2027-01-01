package com.wingmark.app.domain.manual

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Fixed trait fixtures aligned with [traits_ru_v1.json] for common field species.
 */
class SpeciesFilterEngineTest {
    private lateinit var engine: SpeciesFilterEngine
    private lateinit var traitsIndex: SpeciesTraitsIndex

    private val allCandidates =
        listOf(
            GREAT_TIT,
            SPOTTED_WOODPECKER,
            WHITE_STORK,
            BLACKBIRD,
            CROW,
        )

    @Before
    fun setUp() {
        engine = SpeciesFilterEngine()
        traitsIndex = SpeciesTraitsIndex.fromRows(sampleTraitRows())
    }

    @Test
    fun emptySelectionsReturnsAllCandidates() {
        val result = engine.filter(allCandidates, FilterState(), traitsIndex)
        assertEquals(allCandidates, result)
    }

    @Test
    fun greatTit_tinySizeAndForest() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.SIZE to setOf("tiny"),
                    SpeciesTraitKeys.HABITAT to setOf("forest"),
                ),
            )
        val result = engine.filter(allCandidates, state, traitsIndex)
        assertEquals(listOf(GREAT_TIT), result)
    }

    @Test
    fun greatTit_habitatUrbanOrForest() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.HABITAT to setOf("urban", "forest"),
                ),
            )
        val result = engine.filter(allCandidates, state, traitsIndex)
        assertTrue(GREAT_TIT in result)
        assertTrue(BLACKBIRD in result)
        assertTrue(SPOTTED_WOODPECKER in result)
        assertTrue(CROW in result)
        assertTrue(WHITE_STORK !in result)
    }

    @Test
    fun woodpecker_forestSparrowWithRed() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.SIZE to setOf("sparrow"),
                    SpeciesTraitKeys.HABITAT to setOf("forest"),
                    SpeciesTraitKeys.PRIMARY_COLOR to setOf("red"),
                ),
            )
        val result = engine.filter(allCandidates, state, traitsIndex)
        assertEquals(listOf(SPOTTED_WOODPECKER), result)
    }

    @Test
    fun whiteStork_largeWetland() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.SIZE to setOf("goose"),
                    SpeciesTraitKeys.HABITAT to setOf("wetland"),
                ),
            )
        val result = engine.filter(allCandidates, state, traitsIndex)
        assertEquals(listOf(WHITE_STORK), result)
    }

    @Test
    fun skippedStepDoesNotRestrict() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.SIZE to setOf("crow"),
                ),
            )
        val result = engine.filter(allCandidates, state, traitsIndex)
        assertEquals(listOf(CROW), result)
    }

    @Test
    fun seasonAnyIsIgnored() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.SEASON_HINT to setOf(SpeciesTraitKeys.SEASON_ANY),
                    SpeciesTraitKeys.SIZE to setOf("goose"),
                ),
            )
        val result = engine.filter(allCandidates, state, traitsIndex)
        assertEquals(listOf(WHITE_STORK), result)
    }

    @Test
    fun preFilterUniverse() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.PRIMARY_COLOR to setOf("yellow"),
                ),
            )
        val universe = listOf(GREAT_TIT, SPOTTED_WOODPECKER, WHITE_STORK)
        val result = engine.filter(universe, state, traitsIndex)
        assertEquals(listOf(GREAT_TIT), result)
    }

    @Test
    fun speciesWithoutTraitForKeyIsKept() {
        val incompleteIndex =
            SpeciesTraitsIndex.fromRows(
                sampleTraitRows().filterNot { row ->
                    row.speciesId == GREAT_TIT && row.traitKey == SpeciesTraitKeys.BEAK_SHAPE
                },
            )
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.BEAK_SHAPE to setOf("hooked"),
                ),
            )
        val result = engine.filter(allCandidates, state, incompleteIndex)
        assertEquals(listOf(GREAT_TIT), result)
    }

    @Test
    fun knownBeakMismatchStillExcludes() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.BEAK_SHAPE to setOf("hooked"),
                ),
            )
        val result = engine.filter(allCandidates, state, traitsIndex)
        assertTrue(result.isEmpty())
    }

    @Test
    fun sizeRangeMatchesEitherChosenClass() {
        val rangedIndex =
            SpeciesTraitsIndex.fromRows(
                sampleTraitRows() +
                    listOf(
                        row(GREAT_TIT, SpeciesTraitKeys.SIZE, "sparrow"),
                    ),
            )
        val sparrow =
            engine.filter(
                allCandidates,
                FilterState(mapOf(SpeciesTraitKeys.SIZE to setOf("sparrow"))),
                rangedIndex,
            )
        assertTrue(GREAT_TIT in sparrow)
        assertTrue(BLACKBIRD in sparrow)
    }

    @Test
    fun countRemainingMatchesFilterSize() {
        val state =
            FilterState(
                mapOf(
                    SpeciesTraitKeys.HABITAT to setOf("forest"),
                ),
            )
        assertEquals(3, engine.countRemaining(allCandidates, state, traitsIndex))
    }

    private companion object {
        const val GREAT_TIT = "gretit1"
        const val SPOTTED_WOODPECKER = "grswoo"
        const val WHITE_STORK = "whisto1"
        const val BLACKBIRD = "eurbla"
        const val CROW = "hooded1"

        fun sampleTraitRows(): List<SpeciesTraitsIndex.TraitRow> =
            listOf(
                // Great tit (Большая синица)
                row(GREAT_TIT, SpeciesTraitKeys.SIZE, "tiny"),
                row(GREAT_TIT, SpeciesTraitKeys.HABITAT, "forest"),
                row(GREAT_TIT, SpeciesTraitKeys.HABITAT, "urban"),
                row(GREAT_TIT, SpeciesTraitKeys.PRIMARY_COLOR, "green"),
                row(GREAT_TIT, SpeciesTraitKeys.PRIMARY_COLOR, "yellow"),
                row(GREAT_TIT, SpeciesTraitKeys.BEAK_SHAPE, "thin"),
                // Great spotted woodpecker (Пёстрый дятел)
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.SIZE, "sparrow"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.HABITAT, "forest"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.PRIMARY_COLOR, "black"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.PRIMARY_COLOR, "white"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.PRIMARY_COLOR, "red"),
                row(SPOTTED_WOODPECKER, SpeciesTraitKeys.BEAK_SHAPE, "medium"),
                // White stork (Белый аист)
                row(WHITE_STORK, SpeciesTraitKeys.SIZE, "goose"),
                row(WHITE_STORK, SpeciesTraitKeys.HABITAT, "wetland"),
                row(WHITE_STORK, SpeciesTraitKeys.HABITAT, "field"),
                row(WHITE_STORK, SpeciesTraitKeys.PRIMARY_COLOR, "white"),
                row(WHITE_STORK, SpeciesTraitKeys.PRIMARY_COLOR, "black"),
                row(WHITE_STORK, SpeciesTraitKeys.BEAK_SHAPE, "flat"),
                // Eurasian blackbird (Дрозд-рябинник)
                row(BLACKBIRD, SpeciesTraitKeys.SIZE, "sparrow"),
                row(BLACKBIRD, SpeciesTraitKeys.HABITAT, "forest"),
                row(BLACKBIRD, SpeciesTraitKeys.HABITAT, "urban"),
                row(BLACKBIRD, SpeciesTraitKeys.PRIMARY_COLOR, "black"),
                row(BLACKBIRD, SpeciesTraitKeys.PRIMARY_COLOR, "yellow"),
                row(BLACKBIRD, SpeciesTraitKeys.BEAK_SHAPE, "medium"),
                // Hooded crow (Серая ворона) — distractor for crow size
                row(CROW, SpeciesTraitKeys.SIZE, "crow"),
                row(CROW, SpeciesTraitKeys.HABITAT, "urban"),
                row(CROW, SpeciesTraitKeys.HABITAT, "field"),
                row(CROW, SpeciesTraitKeys.PRIMARY_COLOR, "gray"),
                row(CROW, SpeciesTraitKeys.PRIMARY_COLOR, "black"),
                row(CROW, SpeciesTraitKeys.BEAK_SHAPE, "medium"),
            )

        fun row(speciesId: String, key: String, value: String) =
            SpeciesTraitsIndex.TraitRow(speciesId, key, value)
    }
}
