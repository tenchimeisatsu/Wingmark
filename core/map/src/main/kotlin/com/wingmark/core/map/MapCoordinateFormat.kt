package com.wingmark.core.map

import java.util.Locale

/** Human-readable WGS84 pair for offline map fallback (INTEGRATIONS.md). */
object MapCoordinateFormat {
    fun format(
        latitude: Double,
        longitude: Double,
    ): String = "%.5f, %.5f".format(Locale.US, latitude, longitude)
}
