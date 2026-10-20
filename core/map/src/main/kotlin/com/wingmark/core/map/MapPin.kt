package com.wingmark.core.map

/** Placemark for a sighting (or cluster) on the map. */
data class MapPin(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val title: String? = null,
)
