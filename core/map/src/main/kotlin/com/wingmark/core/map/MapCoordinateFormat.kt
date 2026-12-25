package com.wingmark.core.map

import java.util.Locale

/** Пара координат WGS84 для запасного списка без тайлов. */
object MapCoordinateFormat {
    fun format(
        latitude: Double,
        longitude: Double,
    ): String = "%.5f, %.5f".format(Locale.US, latitude, longitude)
}
