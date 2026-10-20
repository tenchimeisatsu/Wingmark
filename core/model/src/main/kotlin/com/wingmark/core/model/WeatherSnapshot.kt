package com.wingmark.core.model

/** Погода на момент наблюдения (1:1 со sighting, строка появляется после fetch). */
data class WeatherSnapshot(
    val sightingId: String,
    val tempC: Float,
    val cloudCoverPct: Int,
    val windMs: Float,
    val rawJson: String,
)
