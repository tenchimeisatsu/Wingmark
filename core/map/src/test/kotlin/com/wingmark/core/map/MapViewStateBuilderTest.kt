package com.wingmark.core.map

import org.junit.Assert.assertEquals
import org.junit.Test

class MapViewStateBuilderTest {
    @Test
    fun fromGeotaggedSightings_singlePin_centersCamera() {
        val pins =
            listOf(
                MapPin(id = "1", latitude = 55.75, longitude = 37.62),
            )
        val state = MapViewStateBuilder.fromGeotaggedSightings(pins)
        assertEquals(55.75, state.camera!!.latitude, 0.0001)
        assertEquals(37.62, state.camera!!.longitude, 0.0001)
        assertEquals(14f, state.camera!!.zoom)
    }

    @Test
    fun fromGeotaggedSightings_empty_usesDefaultCamera() {
        val state = MapViewStateBuilder.fromGeotaggedSightings(emptyList())
        assertEquals(55.7522, state.camera!!.latitude, 0.0001)
        assertEquals(10f, state.camera!!.zoom)
    }
}
