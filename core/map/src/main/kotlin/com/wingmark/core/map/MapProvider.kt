package com.wingmark.core.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Map backend facade ([YandexMapKitMapProvider] online, [NoOpMapProvider] fallback).
 * Wingmark does not persist map tiles; offline UX uses coordinate lists (step 4.3).
 */
interface MapProvider {
    val implementation: MapImplementation

    /** Interactive tiles (MapKit) when network and SDK are available. */
    fun canShowInteractiveMap(isNetworkAvailable: Boolean): Boolean

    @Composable
    fun MapView(
        state: MapViewState,
        modifier: Modifier = Modifier,
        onPinClick: (MapPin) -> Unit = {},
    )

    /** Deep link / web fallback per INTEGRATIONS.md. */
    fun externalMapsUri(
        latitude: Double,
        longitude: Double,
        zoom: Int = 16,
    ): String
}

enum class MapImplementation {
    /** Placeholder until MapKit is wired (step 4.1). */
    NoOp,

    /** Yandex MapKit online (step 4.2). */
    YandexMapKit,
}
