package com.wingmark.core.birdnet

import org.junit.Assert.assertEquals
import org.junit.Test

class RuChecklistPredictionFilterTest {
    private val index =
        CatalogSpeciesIndex.from(
            listOf(
                CatalogSpeciesEntry(id = "gretit1", scientificName = "Parus major"),
                CatalogSpeciesEntry(id = "eurrob1", scientificName = "Erithacus rubecula"),
            ),
        )

    @Test
    fun filter_dropsUnmappedAndUnknownIds() {
        val input =
            listOf(
                SoundPrediction("a", "Parus major", 0.9f, catalogSpeciesId = "gretit1"),
                SoundPrediction("b", "Unknown sp", 0.8f, catalogSpeciesId = null),
                SoundPrediction("c", "Fake", 0.7f, catalogSpeciesId = "not_in_catalog"),
                SoundPrediction("d", "Erithacus rubecula", 0.6f, catalogSpeciesId = "eurrob1"),
            )

        val filtered = RuChecklistPredictionFilter.filter(input, index)

        assertEquals(listOf("gretit1", "eurrob1"), filtered.map { it.catalogSpeciesId })
    }

    @Test
    fun filter_capsAtFive() {
        val input =
            (1..8).map { i ->
                SoundPrediction(
                    label = "l$i",
                    scientificName = "Parus major",
                    confidence = 1f - i * 0.01f,
                    catalogSpeciesId = "gretit1",
                )
            }

        assertEquals(5, RuChecklistPredictionFilter.filter(input, index).size)
    }
}
