package com.wingmark.app.location

fun interface PlaceNameResolver {
    suspend fun resolve(
        latitude: Double,
        longitude: Double,
    ): String
}
