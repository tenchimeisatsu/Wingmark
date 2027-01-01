package com.wingmark.app.catalog

import com.wingmark.app.domain.manual.FilterState
import com.wingmark.app.domain.manual.SpeciesFilterEngine
import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.app.domain.manual.SpeciesTraitsIndex
import com.wingmark.app.ui.identify.manual.ManualWizardSteps
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ManualIdentificationCatalogTest {
    private lateinit var engine: SpeciesFilterEngine
    private lateinit var traitsIndex: SpeciesTraitsIndex
    private lateinit var idsBySci: Map<String, String>
    private lateinit var allIds: List<String>
    private lateinit var namesById: Map<String, String>

    @Before
    fun setUp() {
        engine = SpeciesFilterEngine()
        val speciesRoot = JSONObject(File("src/main/assets/catalog/species_ru_v1.json").readText())
        val traitsRoot = JSONObject(File("src/main/assets/catalog/traits_ru_v1.json").readText())
        val species = speciesRoot.getJSONArray("species")
        val ids = ArrayList<String>(species.length())
        val sci = LinkedHashMap<String, String>()
        val names = LinkedHashMap<String, String>()
        for (index in 0 until species.length()) {
            val item = species.getJSONObject(index)
            val id = item.getString("id")
            ids += id
            sci[item.getString("scientific_name")] = id
            names[id] = item.getString("common_name_ru")
        }
        allIds = ids
        idsBySci = sci
        namesById = names

        val rows = ArrayList<SpeciesTraitsIndex.TraitRow>()
        val entries = traitsRoot.getJSONArray("species_traits")
        for (index in 0 until entries.length()) {
            val item = entries.getJSONObject(index)
            val speciesId = item.getString("species_id")
            val traits = item.getJSONObject("traits")
            val keys = traits.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val values = traits.getJSONArray(key)
                for (valueIndex in 0 until values.length()) {
                    rows += SpeciesTraitsIndex.TraitRow(speciesId, key, values.getString(valueIndex))
                }
            }
        }
        traitsIndex = SpeciesTraitsIndex.fromRows(rows)
    }

    @Test
    fun wizardShowsCatalogOptionsThatUsedToBeMissing() {
        val steps = ManualWizardSteps.available(traitsIndex::valuesForKey)
        val habitat = steps.first { it.traitKey == SpeciesTraitKeys.HABITAT }.options.map { it.value }
        val colors = steps.first { it.traitKey == SpeciesTraitKeys.PRIMARY_COLOR }.options.map { it.value }
        val beaks = steps.first { it.traitKey == SpeciesTraitKeys.BEAK_SHAPE }.options.map { it.value }
        val legs = steps.first { it.traitKey == SpeciesTraitKeys.LEG_COLOR }.options.map { it.value }
        assertTrue(habitat.containsAll(listOf("mountain", "tundra", "coast")))
        assertTrue(colors.containsAll(listOf("pink", "multicolor")))
        assertTrue(beaks.containsAll(listOf("long", "thick")))
        assertTrue(legs.containsAll(listOf("dark", "yellow", "pink", "green")))
    }

    @Test
    fun typicalFieldQueriesKeepTheExpectedSpecies() {
        assertFound(
            "Parus major",
            SpeciesTraitKeys.SIZE to setOf("sparrow"),
            SpeciesTraitKeys.HABITAT to setOf("urban"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("yellow"),
            SpeciesTraitKeys.BEAK_SHAPE to setOf("thin"),
        )
        assertFound(
            "Ardea cinerea",
            SpeciesTraitKeys.SIZE to setOf("eagle"),
            SpeciesTraitKeys.HABITAT to setOf("water"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("gray"),
            SpeciesTraitKeys.BEAK_SHAPE to setOf("long"),
        )
        assertFound(
            "Columba livia",
            SpeciesTraitKeys.SIZE to setOf("thrush"),
            SpeciesTraitKeys.HABITAT to setOf("urban"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("gray"),
        )
        assertFound(
            "Coloeus monedula",
            SpeciesTraitKeys.SIZE to setOf("crow"),
            SpeciesTraitKeys.HABITAT to setOf("urban"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("black"),
        )
        assertFound(
            "Podiceps cristatus",
            SpeciesTraitKeys.SIZE to setOf("crow"),
            SpeciesTraitKeys.HABITAT to setOf("water"),
        )
        assertFound(
            "Phoenicopterus roseus",
            SpeciesTraitKeys.SIZE to setOf("eagle"),
            SpeciesTraitKeys.HABITAT to setOf("water"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("pink"),
        )
        assertFound(
            "Pyrrhula pyrrhula",
            SpeciesTraitKeys.SIZE to setOf("sparrow"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("red"),
            SpeciesTraitKeys.BEAK_SHAPE to setOf("thick"),
        )
        assertFound(
            "Ciconia ciconia",
            SpeciesTraitKeys.SIZE to setOf("eagle"),
            SpeciesTraitKeys.HABITAT to setOf("wetland"),
            SpeciesTraitKeys.BEAK_SHAPE to setOf("long"),
        )
        assertFound(
            "Dryocopus martius",
            SpeciesTraitKeys.SIZE to setOf("crow"),
            SpeciesTraitKeys.HABITAT to setOf("forest"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("black"),
        )
        assertFound(
            "Bubo scandiacus",
            SpeciesTraitKeys.HABITAT to setOf("tundra"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("white"),
        )
        assertFound(
            "Upupa epops",
            SpeciesTraitKeys.SIZE to setOf("thrush"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("orange"),
            SpeciesTraitKeys.BEAK_SHAPE to setOf("long"),
        )
        assertFound(
            "Anas platyrhynchos",
            SpeciesTraitKeys.SIZE to setOf("goose"),
            SpeciesTraitKeys.HABITAT to setOf("water"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("green"),
        )
    }

    @Test
    fun nameColorDoesNotHideFamilyAndGenusPlumage() {
        assertFound(
            "Haliaeetus albicilla",
            SpeciesTraitKeys.SIZE to setOf("eagle"),
            SpeciesTraitKeys.HABITAT to setOf("water"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("brown"),
            SpeciesTraitKeys.BEAK_SHAPE to setOf("hooked"),
        )
        assertFound(
            "Turdus iliacus",
            SpeciesTraitKeys.SIZE to setOf("thrush"),
            SpeciesTraitKeys.HABITAT to setOf("forest"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("brown"),
        )
        assertFound(
            "Calandrella brachydactyla",
            SpeciesTraitKeys.SIZE to setOf("sparrow"),
            SpeciesTraitKeys.HABITAT to setOf("field"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("brown"),
        )
        assertFound(
            "Lophophanes cristatus",
            SpeciesTraitKeys.SIZE to setOf("tiny"),
            SpeciesTraitKeys.HABITAT to setOf("forest"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("gray", "brown"),
        )
        assertFound(
            "Dryobates minor",
            SpeciesTraitKeys.SIZE to setOf("sparrow"),
            SpeciesTraitKeys.HABITAT to setOf("forest"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("black"),
        )
        assertFound(
            "Aythya ferina",
            SpeciesTraitKeys.SIZE to setOf("goose"),
            SpeciesTraitKeys.HABITAT to setOf("water"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("brown", "black"),
        )
        assertFound(
            "Melanitta nigra",
            SpeciesTraitKeys.HABITAT to setOf("water"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("black"),
        )
        assertFound(
            "Panurus biarmicus",
            SpeciesTraitKeys.HABITAT to setOf("wetland"),
            SpeciesTraitKeys.PRIMARY_COLOR to setOf("brown"),
        )
    }

    @Test
    fun urbanHabitatIsNotLimitedToAHandfulOfSpecies() {
        val urban =
            engine.filter(
                allIds,
                FilterState(mapOf(SpeciesTraitKeys.HABITAT to setOf("urban"))),
                traitsIndex,
            )
        assertTrue("urban matches=${urban.size}", urban.size >= 80)
    }

    private fun assertFound(
        scientificName: String,
        vararg selections: Pair<String, Set<String>>,
    ) {
        val id = idsBySci.getValue(scientificName)
        val result =
            engine.filter(
                allIds,
                FilterState(selections.toMap()),
                traitsIndex,
            )
        assertTrue(
            "${namesById[id]} ($scientificName) missing in ${result.size} matches",
            id in result,
        )
    }
}
