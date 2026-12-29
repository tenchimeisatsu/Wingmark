package com.wingmark.app.location

interface PlaceNameResolver {
    suspend fun resolve(
        latitude: Double,
        longitude: Double,
    ): String

    suspend fun search(query: String): List<PlaceSearchHit> = emptyList()
}
