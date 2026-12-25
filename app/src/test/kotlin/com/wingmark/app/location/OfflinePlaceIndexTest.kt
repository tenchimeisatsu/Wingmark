package com.wingmark.app.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflinePlaceIndexTest {
    private val index =
        OfflinePlaceIndex.fromJson(
            """
            {"places":[
              {"name":"Москва","lat":55.7558,"lon":37.6173},
              {"name":"Санкт-Петербург","lat":59.9343,"lon":30.3351}
            ]}
            """.trimIndent(),
        )

    @Test
    fun nearestCity_insideMoscow() {
        assertEquals("Москва", index.labelFor(55.75, 37.62))
    }

    @Test
    fun nearbyPoint_usesSurroundingsLabel() {
        val label = index.labelFor(56.15, 37.62)
        assertTrue(label!!.startsWith("окрестности: Москва"))
    }

    @Test
    fun farPoint_returnsNull() {
        assertNull(index.labelFor(70.0, 100.0))
    }

    @Test
    fun nominatimParser_prefersCity() {
        val label =
            DefaultPlaceNameResolver.parseNominatimLabel(
                """
                {"name":"Исторический музей","address":{"city":"Москва"}}
                """.trimIndent(),
            )
        assertEquals("Москва, Исторический музей", label)
    }

    @Test
    fun nominatimParser_rejectsNumericNameAndUsesSquare() {
        val label =
            DefaultPlaceNameResolver.parseNominatimLabel(
                """
                {"name":"4","address":{"city":"Москва","square":"Красная площадь","suburb":"Тверской район"}}
                """.trimIndent(),
            )
        assertEquals("Москва, Красная площадь", label)
    }

    @Test
    fun nominatimParser_ignoresForeignBbox() {
        val label =
            DefaultPlaceNameResolver.parseNominatimLabel(
                """
                {"name":"Бауманка","boundingbox":["55.751","55.791","37.650","37.700"],
                 "address":{"city":"Москва","suburb":"Сокольники"}}
                """.trimIndent(),
                latitude = 55.79423,
                longitude = 37.67663,
            )
        assertEquals("Москва, Сокольники", label)
    }
}
