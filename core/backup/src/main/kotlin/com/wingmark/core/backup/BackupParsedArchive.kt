package com.wingmark.core.backup

import com.wingmark.core.model.Sighting
import com.wingmark.core.model.WeatherSnapshot

data class BackupManifest(
    val formatVersion: Int,
    val exportedAt: String,
    val appVersion: String,
    val speciesCatalogVersion: String,
    val sightingsCount: Int,
    val includesAudio: Boolean,
)

data class BackupSightingImport(
    val sighting: Sighting,
    val weather: WeatherSnapshot?,
    /** Путь внутри ZIP, например `audio/{filename}.wav`. */
    val audioZipPath: String?,
)

data class BackupParsedArchive(
    val manifest: BackupManifest,
    val sightings: List<BackupSightingImport>,
)
