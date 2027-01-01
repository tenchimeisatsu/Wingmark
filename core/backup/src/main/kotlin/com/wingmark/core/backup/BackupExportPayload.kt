package com.wingmark.core.backup

import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SightingPhoto
import com.wingmark.core.model.WeatherSnapshot

/** Снимок журнала для сериализации в `.wingmark.zip`. */
data class BackupExportPayload(
    val appVersion: String,
    val speciesCatalogVersion: String,
    val exportedAtEpochMillis: Long,
    val sightings: List<SightingWithWeather>,
    val lifeList: List<LifeListEntry>,
    val options: BackupExportOptions,
) {
    data class SightingWithWeather(
        val sighting: Sighting,
        val weather: WeatherSnapshot?,
        val photos: List<SightingPhoto> = emptyList(),
    )
}
