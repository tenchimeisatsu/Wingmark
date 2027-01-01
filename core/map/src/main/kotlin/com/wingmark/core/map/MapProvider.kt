package com.wingmark.core.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Фасад карты: тайлы OpenStreetMap при сети, список координат без сети.
 */
interface MapProvider {
    val implementation: MapImplementation

    /** Интерактивные тайлы OSM, когда есть сеть. */
    fun canShowInteractiveMap(isNetworkAvailable: Boolean): Boolean

    @Composable
    fun MapView(
        state: MapViewState,
        modifier: Modifier = Modifier,
        onPinClick: (MapPin) -> Unit = {},
        onMapClick: ((latitude: Double, longitude: Double) -> Unit)? = null,
        showExternalMapsLink: Boolean = false,
        onCameraIdle: ((latitude: Double, longitude: Double) -> Unit)? = null,
    )

    /** URI внешней карты (geo: / OpenStreetMap). */
    fun externalMapsUri(
        latitude: Double,
        longitude: Double,
        zoom: Int = 16,
    ): String
}

enum class MapImplementation {
    /** Список координат без тайлов. */
    NoOp,

    /** Растровые тайлы OpenStreetMap через osmdroid. */
    OpenStreetMap,
}
