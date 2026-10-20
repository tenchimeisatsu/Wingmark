package com.wingmark.core.birdnet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundIdResponseParserTest {
    @Test
    fun parse_validPayload_returnsPredictions() {
        val json =
            """
            {
              "predictions": [
                {
                  "label": "Parus major_Great Tit",
                  "scientific_name": "Parus major",
                  "confidence": 0.82
                }
              ]
            }
            """.trimIndent()

        val result = SoundIdResponseParser.parse(json)

        assertTrue(result is SoundIdAnalyzeResult.Success)
        val predictions = (result as SoundIdAnalyzeResult.Success).predictions
        assertEquals(1, predictions.size)
        assertEquals("Parus major", predictions[0].scientificName)
        assertEquals(0.82f, predictions[0].confidence)
    }

    @Test
    fun parse_percentConfidence_isNormalized() {
        val json =
            """
            {"predictions":[{"label":"X","scientific_name":"X","confidence":84}]}
            """.trimIndent()

        val result = SoundIdResponseParser.parse(json) as SoundIdAnalyzeResult.Success

        assertEquals(0.84f, result.predictions.single().confidence)
    }
}
