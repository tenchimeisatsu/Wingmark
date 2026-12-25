package com.wingmark.core.map

/** Метка наблюдения или группы наблюдений на карте. */
data class MapPin(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val title: String? = null,
)
