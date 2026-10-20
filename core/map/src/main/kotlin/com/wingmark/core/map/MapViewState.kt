package com.wingmark.core.map

/** Camera target for the map viewport. */
data class MapCamera(
    val latitude: Double,
    val longitude: Double,
    val zoom: Float = DEFAULT_ZOOM,
) {
    companion object {
        const val DEFAULT_ZOOM = 12f
    }
}

/** Input for [MapProvider.MapView]. */
data class MapViewState(
    val pins: List<MapPin> = emptyList(),
    val camera: MapCamera? = null,
    val selectedPinId: String? = null,
)
