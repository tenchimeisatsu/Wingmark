package com.wingmark.core.map

/** Shared URI builder for opening a point in the system maps app or OpenStreetMap. */
object OpenStreetMapLinks {
    fun uri(
        latitude: Double,
        longitude: Double,
        zoom: Int = 16,
    ): String = "geo:$latitude,$longitude?z=$zoom&q=$latitude,$longitude"

    fun webUri(
        latitude: Double,
        longitude: Double,
        zoom: Int = 16,
    ): String =
        "https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=$zoom/$latitude/$longitude"
}
