package com.wingmark.core.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Запасной режим без тайлов: список координат сохранённых точек.
 */
class NoOpMapProvider : MapProvider {
    override val implementation: MapImplementation = MapImplementation.NoOp

    override fun canShowInteractiveMap(isNetworkAvailable: Boolean): Boolean = false

    @Composable
    override fun MapView(
        state: MapViewState,
        modifier: Modifier,
        onPinClick: (MapPin) -> Unit,
        onMapClick: ((latitude: Double, longitude: Double) -> Unit)?,
        showExternalMapsLink: Boolean,
        onCameraIdle: ((latitude: Double, longitude: Double) -> Unit)?,
    ) {
        if (state.pins.isEmpty()) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Карта появится, когда будет сеть",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp),
                )
            }
        } else {
            OfflineMapCoordinatesList(
                pins = state.pins,
                modifier = modifier,
                onPinClick = onPinClick,
            )
        }
    }

    override fun externalMapsUri(
        latitude: Double,
        longitude: Double,
        zoom: Int,
    ): String = OpenStreetMapLinks.uri(latitude, longitude, zoom)
}
