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

data class BackupPhotoImport(
    val id: String,
    /** Путь внутри ZIP, например `photos/{sightingId}/{photoId}.jpg`. */
    val zipPath: String,
    val createdAtEpoch: Long,
    val sortOrder: Int,
)

data class BackupSightingImport(
    val sighting: Sighting,
    val weather: WeatherSnapshot?,
    /** Путь внутри ZIP, например `audio/{filename}.wav`. */
    val audioZipPath: String?,
    val photos: List<BackupPhotoImport> = emptyList(),
)

data class BackupParsedArchive(
    val manifest: BackupManifest,
    val sightings: List<BackupSightingImport>,
)
