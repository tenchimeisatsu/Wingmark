package com.wingmark.core.backup

import com.wingmark.core.model.IdSource
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SyncStatus
import com.wingmark.core.model.WeatherSnapshot
import org.json.JSONArray
import org.json.JSONObject

internal object BackupJsonReader {
    fun parseManifest(json: String): BackupManifest {
        val obj = JSONObject(json)
        val formatVersion = obj.getInt(BackupFormat.MANIFEST_FORMAT_VERSION)
        if (formatVersion != BackupFormat.FORMAT_VERSION) {
            throw BackupImportException.UnsupportedFormatVersion(formatVersion)
        }
        return BackupManifest(
            formatVersion = formatVersion,
            exportedAt = obj.getString("exported_at"),
            appVersion = obj.getString("app_version"),
            speciesCatalogVersion = obj.getString("species_catalog_version"),
            sightingsCount = obj.optInt("sightings_count", -1),
            includesAudio = obj.optBoolean("includes_audio", false),
        )
    }

    fun parseSightings(json: String): List<BackupSightingImport> {
        val array = JSONArray(json)
        return buildList {
            for (index in 0 until array.length()) {
                add(parseSightingRow(array.getJSONObject(index)))
            }
        }
    }

    private fun parseSightingRow(obj: JSONObject): BackupSightingImport {
        val id = obj.getString("id")
        val sighting =
            Sighting(
                id = id,
                speciesId = obj.getString("species_id"),
                observedAtEpoch = obj.getLong("observed_at_epoch"),
                latitude = obj.getDouble("latitude"),
                longitude = obj.getDouble("longitude"),
                placeLabel = obj.optString("place_label", ""),
                note = obj.optString("note", ""),
                audioFilePath = null,
                idConfidence =
                    if (obj.has("id_confidence") && !obj.isNull("id_confidence")) {
                        obj.getDouble("id_confidence").toFloat()
                    } else {
                        null
                    },
                idSource = parseIdSource(obj.getString("id_source")),
                syncStatus = parseSyncStatus(obj.optString("sync_status", "local")),
            )
        val weather =
            if (obj.has("weather") && !obj.isNull("weather")) {
                parseWeather(obj.getJSONObject("weather"), sightingId = id)
            } else {
                null
            }
        val audioZipPath =
            if (obj.has("audio_file_path") && !obj.isNull("audio_file_path")) {
                obj.getString("audio_file_path")
            } else {
                null
            }
        val photos =
            if (obj.has("photos") && !obj.isNull("photos")) {
                parsePhotos(obj.getJSONArray("photos"), sightingId = id)
            } else {
                emptyList()
            }
        return BackupSightingImport(
            sighting = sighting,
            weather = weather,
            audioZipPath = audioZipPath,
            photos = photos,
        )
    }

    private fun parsePhotos(
        array: JSONArray,
        sightingId: String,
    ): List<BackupPhotoImport> =
        buildList {
            for (index in 0 until array.length()) {
                val photo = array.getJSONObject(index)
                val zipPath = photo.optString("file_path", "")
                if (!BackupPaths.isSafePhotoZipPath(zipPath, sightingId)) continue
                add(
                    BackupPhotoImport(
                        id = photo.getString("id"),
                        zipPath = zipPath,
                        createdAtEpoch = photo.optLong("created_at_epoch", 0L),
                        sortOrder = photo.optInt("sort_order", index),
                    ),
                )
            }
        }

    private fun parseWeather(
        obj: JSONObject,
        sightingId: String,
    ): WeatherSnapshot =
        WeatherSnapshot(
            sightingId = obj.optString("sighting_id", sightingId),
            tempC = obj.getDouble("temp_c").toFloat(),
            cloudCoverPct = obj.getInt("cloud_cover_pct"),
            windMs = obj.getDouble("wind_ms").toFloat(),
            rawJson = obj.optString("raw_json", "{}"),
        )

    private fun parseIdSource(raw: String): IdSource =
        when (raw.lowercase()) {
            "birdnet" -> IdSource.BIRDNET
            "manual" -> IdSource.MANUAL
            else -> IdSource.valueOf(raw.uppercase())
        }

    private fun parseSyncStatus(raw: String): SyncStatus =
        when (raw.lowercase()) {
            "local" -> SyncStatus.LOCAL
            else -> SyncStatus.valueOf(raw.uppercase())
        }
}
