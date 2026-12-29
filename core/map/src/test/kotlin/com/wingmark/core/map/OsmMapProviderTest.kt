package com.wingmark.core.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OsmMapProviderTest {
    private val provider = OsmMapProvider()

    @Test
    fun canShowInteractiveMap_requiresNetwork() {
        assertTrue(provider.canShowInteractiveMap(isNetworkAvailable = true))
        assertFalse(provider.canShowInteractiveMap(isNetworkAvailable = false))
    }

    @Test
    fun externalMapsUri_usesGeoScheme() {
        assertEquals(
            "geo:55.75,37.6?z=16&q=55.75,37.6",
            provider.externalMapsUri(latitude = 55.75, longitude = 37.6),
        )
    }

    @Test
    fun implementation_isOpenStreetMap() {
        assertEquals(MapImplementation.OpenStreetMap, provider.implementation)
    }
}
