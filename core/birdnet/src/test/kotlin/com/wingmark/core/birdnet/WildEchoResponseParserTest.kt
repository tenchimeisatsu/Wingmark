package com.wingmark.core.birdnet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WildEchoResponseParserTest {
    @Test
    fun parse_keepsBirdsAndDropsInsects() {
        val json =
            """
            {
              "predictions": [
                {
                  "common_name": null,
                  "scientific_name": "Oecanthus dulcisonans",
                  "taxonomic_group": "insect",
                  "confidence": 0.08
                },
                {
                  "common_name": "Great Tit",
                  "scientific_name": "Parus major",
                  "taxonomic_group": "bird",
                  "confidence": 0.81
                }
              ]
            }
            """.trimIndent()

        val result = WildEchoResponseParser.parse(json) as SoundIdAnalyzeResult.Success
        assertEquals(1, result.predictions.size)
        assertEquals("Parus major", result.predictions.single().scientificName)
        assertEquals(0.81f, result.predictions.single().confidence)
    }

    @Test
    fun parse_blankBody_isInvalid() {
        val result = WildEchoResponseParser.parse(" ")
        assertTrue(result is SoundIdAnalyzeResult.Failure)
    }
}
