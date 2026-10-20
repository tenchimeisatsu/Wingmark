package com.wingmark.app.location

data class GeoCoordinates(
    val latitude: Double,
    val longitude: Double,
)

/** Reads a recent device fix; caller must hold location permission. */
fun interface DeviceLocationReader {
    suspend fun readCurrentLocation(): GeoCoordinates?
}
