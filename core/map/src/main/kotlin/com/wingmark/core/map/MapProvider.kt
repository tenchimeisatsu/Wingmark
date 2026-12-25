package com.wingmark.core.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Map backend facade: OpenStreetMap tiles online, coordinate list offline.
 */
interface MapProvider {
    val implementation: MapImplementation

    /** Interactive OSM tiles when network is available. */
    fun canShowInteractiveMap(isNetworkAvailable: Boolean): Boolean

    @Composable
    fun MapView(
        state: MapViewState,
        modifier: Modifier = Modifier,
        onPinClick: (MapPin) -> Unit = {},
    )

    /** External maps URI (geo: / OpenStreetMap). */
    fun externalMapsUri(
        latitude: Double,
        longitude: Double,
        zoom: Int = 16,
    ): String
}

enum class MapImplementation {
    /** Coordinate list without tiles. */
    NoOp,

    /** OpenStreetMap raster tiles via osmdroid. */
    OpenStreetMap,
}
