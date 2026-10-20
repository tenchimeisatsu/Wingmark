package com.wingmark.core.map

import org.junit.Assert.assertEquals
import org.junit.Test

class MapCoordinateFormatTest {
    @Test
    fun format_usesFiveDecimalPlaces() {
        assertEquals(
            "55.75220, 37.61560",
            MapCoordinateFormat.format(latitude = 55.7522, longitude = 37.6156),
        )
    }
}
