package com.wingmark.core.model

/** Одно наблюдение пользователя. */
data class Sighting(
    val id: String,
    val speciesId: String,
    val observedAtEpoch: Long,
    val latitude: Double,
    val longitude: Double,
    val placeLabel: String,
    val note: String,
    val audioFilePath: String? = null,
    val idConfidence: Float? = null,
    val idSource: IdSource,
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
