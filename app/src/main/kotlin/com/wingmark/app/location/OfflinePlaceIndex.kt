package com.wingmark.app.location

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.json.JSONObject

data class NamedPlace(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

class OfflinePlaceIndex(
    private val places: List<NamedPlace>,
) {
    fun nearest(
        latitude: Double,
        longitude: Double,
        maxDistanceKm: Double = DEFAULT_MAX_DISTANCE_KM,
    ): NamedPlace? {
        var best: NamedPlace? = null
        var bestDistance = Double.MAX_VALUE
        for (place in places) {
            val distance = haversineKm(latitude, longitude, place.latitude, place.longitude)
            if (distance < bestDistance) {
                bestDistance = distance
                best = place
            }
        }
        return if (best != null && bestDistance <= maxDistanceKm) best else null
    }

    fun labelFor(
        latitude: Double,
        longitude: Double,
    ): String? {
        val moscow = places.firstOrNull { it.name == "Москва" }
        if (moscow != null && haversineKm(latitude, longitude, moscow.latitude, moscow.longitude) <= 22.0) {
            val nearestMoscowDistrict =
                places
                    .filter { it.name.startsWith("Москва,") }
                    .minByOrNull { haversineKm(latitude, longitude, it.latitude, it.longitude) }
            if (nearestMoscowDistrict != null &&
                haversineKm(latitude, longitude, nearestMoscowDistrict.latitude, nearestMoscowDistrict.longitude) <= 6.0
            ) {
                return nearestMoscowDistrict.name
            }
            return "Москва"
        }
        val nearest = nearest(latitude, longitude) ?: return null
        val distance = haversineKm(latitude, longitude, nearest.latitude, nearest.longitude)
        return if (distance <= 8.0) {
            nearest.name
        } else {
            "окрестности: ${nearest.name}"
        }
    }

    companion object {
        const val DEFAULT_MAX_DISTANCE_KM = 45.0

        fun fromJson(jsonText: String): OfflinePlaceIndex {
            val array = JSONObject(jsonText).getJSONArray("places")
            val places =
                buildList {
                    for (index in 0 until array.length()) {
                        val item = array.getJSONObject(index)
                        add(
                            NamedPlace(
                                name = item.getString("name"),
                                latitude = item.getDouble("lat"),
                                longitude = item.getDouble("lon"),
                            ),
                        )
                    }
                }
            return OfflinePlaceIndex(places)
        }

        internal fun haversineKm(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double,
        ): Double {
            val earthKm = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a =
                sin(dLat / 2) * sin(dLat / 2) +
                    cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                    sin(dLon / 2) * sin(dLon / 2)
            return 2 * earthKm * atan2(sqrt(a), sqrt(1 - a))
        }
    }
}
