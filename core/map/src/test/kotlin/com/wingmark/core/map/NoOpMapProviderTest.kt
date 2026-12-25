package com.wingmark.core.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NoOpMapProviderTest {
    private val provider = NoOpMapProvider()

    @Test
    fun noInteractiveMap_evenWhenOnline() {
        assertFalse(provider.canShowInteractiveMap(isNetworkAvailable = true))
        assertEquals(MapImplementation.NoOp, provider.implementation)
    }

    @Test
    fun externalMapsUri_usesGeoScheme() {
        assertEquals(
            "geo:55.75,37.6?z=14&q=55.75,37.6",
            provider.externalMapsUri(latitude = 55.75, longitude = 37.6, zoom = 14),
        )
    }
}
