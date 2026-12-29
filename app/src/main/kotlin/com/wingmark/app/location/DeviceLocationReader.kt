package com.wingmark.app.location

data class GeoCoordinates(
    val latitude: Double,
    val longitude: Double,
)

/** Читает недавнюю геопозицию; у вызывающего должно быть разрешение на местоположение. */
fun interface DeviceLocationReader {
    suspend fun readCurrentLocation(): GeoCoordinates?
}
