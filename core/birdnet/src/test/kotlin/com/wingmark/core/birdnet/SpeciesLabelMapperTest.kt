package com.wingmark.core.birdnet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeciesLabelMapperTest {
    private val index =
        CatalogSpeciesIndex.from(
            listOf(
                CatalogSpeciesEntry(id = "gretit1", scientificName = "Parus major"),
                CatalogSpeciesEntry(id = "eurrob1", scientificName = "Erithacus rubecula"),
                CatalogSpeciesEntry(id = "carcro1", scientificName = "Corvus corone"),
            ),
        )
    private val mapper = SpeciesLabelMapper()

    @Test
    fun mapPrediction_resolvesFromBirdnetLabelPrefix() {
        val mapped =
            mapper.mapPrediction(
                SoundPrediction(
                    label = "Parus major_Great Tit",
                    scientificName = "Parus major",
                    confidence = 0.8f,
                ),
                index,
            )

        assertEquals("gretit1", mapped.catalogSpeciesId)
    }

    @Test
    fun mapPrediction_resolvesFromScientificNameWhenLabelDiffers() {
        val mapped =
            mapper.mapPrediction(
                SoundPrediction(
                    label = "Unknown common name",
                    scientificName = "Erithacus rubecula",
                    confidence = 0.5f,
                ),
                index,
            )

        assertEquals("eurrob1", mapped.catalogSpeciesId)
    }

    @Test
    fun mapPrediction_trinomialScientificNameUsesBinomial() {
        val mapped =
            mapper.mapPrediction(
                SoundPrediction(
                    label = "Corvus corone_Carrion Crow",
                    scientificName = "Corvus corone corone",
                    confidence = 0.4f,
                ),
                index,
            )

        assertEquals("carcro1", mapped.catalogSpeciesId)
    }

    @Test
    fun mapPrediction_leavesNullAndLogsWhenUnknown() {
        val logged = mutableListOf<Pair<String, String>>()
        val loggingMapper =
            SpeciesLabelMapper(
                logger = LabelMappingLogger { label, scientificName ->
                    logged.add(label to scientificName)
                },
            )

        val mapped =
            loggingMapper.mapPrediction(
                SoundPrediction(
                    label = "Made up bird_Fake",
                    scientificName = "Fakeus birdus",
                    confidence = 0.1f,
                ),
                index,
            )

        assertNull(mapped.catalogSpeciesId)
        assertEquals(listOf("Made up bird_Fake" to "Fakeus birdus"), logged)
    }
}
