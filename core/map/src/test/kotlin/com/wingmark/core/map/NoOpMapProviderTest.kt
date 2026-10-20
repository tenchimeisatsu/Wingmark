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
    fun externalMapsUri_usesYandexDeepLink() {
        assertEquals(
            "yandexmaps://maps.yandex.ru/?pt=37.6,55.75&z=14&l=map",
            provider.externalMapsUri(latitude = 55.75, longitude = 37.6, zoom = 14),
        )
    }
}
