package com.wingmark.core.map

/** Цель камеры для области карты. */
data class MapCamera(
    val latitude: Double,
    val longitude: Double,
    val zoom: Float = DEFAULT_ZOOM,
) {
    companion object {
        const val DEFAULT_ZOOM = 12f
    }
}

/** Входные данные для [MapProvider.MapView]. */
data class MapViewState(
    val pins: List<MapPin> = emptyList(),
    val camera: MapCamera? = null,
    val selectedPinId: String? = null,
    /** Меняется, когда камеру нужно снова поставить в [camera], даже если координаты те же. */
    val cameraEpoch: Int = 0,
)
