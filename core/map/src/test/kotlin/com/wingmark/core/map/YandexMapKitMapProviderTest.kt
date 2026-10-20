package com.wingmark.core.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class YandexMapKitMapProviderTest {
    private val provider = YandexMapKitMapProvider()

    @Test
    fun canShowInteractiveMap_requiresNetworkAndConfiguredKey() {
        assertFalse(provider.canShowInteractiveMap(isNetworkAvailable = true))
        assertFalse(provider.canShowInteractiveMap(isNetworkAvailable = false))
    }

    @Test
    fun externalMapsUri_matchesYandexDeepLink() {
        assertEquals(
            "yandexmaps://maps.yandex.ru/?pt=37.6,55.75&z=16&l=map",
            provider.externalMapsUri(latitude = 55.75, longitude = 37.6),
        )
    }

    @Test
    fun implementation_isYandexMapKit() {
        assertEquals(MapImplementation.YandexMapKit, provider.implementation)
    }
}
