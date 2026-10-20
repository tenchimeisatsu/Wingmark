package com.wingmark.core.backup

import com.wingmark.core.model.IdSource
import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.SyncStatus
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

internal object BackupJsonWriter {
    private val isoInstant: DateTimeFormatter =
        DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC)

    fun manifestJson(payload: BackupExportPayload): String {
        val exportedAt =
            isoInstant.format(Instant.ofEpochMilli(payload.exportedAtEpochMillis))
        return JSONObject()
            .put(BackupFormat.MANIFEST_FORMAT_VERSION, BackupFormat.FORMAT_VERSION)
            .put("exported_at", exportedAt)
            .put("app_version", payload.appVersion)
            .put("species_catalog_version", payload.speciesCatalogVersion)
            .put("sightings_count", payload.sightings.size)
            .put("includes_audio", payload.options.includeAudio)
            .toString()
    }

    fun sightingsJson(
        payload: BackupExportPayload,
        audioZipPathBySightingId: Map<String, String>,
    ): String {
        val array = JSONArray()
        payload.sightings.forEach { row ->
            array.put(sightingObject(row, audioZipPathBySightingId[row.sighting.id]))
        }
        return array.toString()
    }

    fun lifeListJson(lifeList: List<LifeListEntry>): String {
        val array = JSONArray()
        lifeList.forEach { entry ->
            array.put(
                JSONObject()
                    .put("species_id", entry.species.id)
                    .put("sighting_count", entry.sightingCount)
                    .put("last_seen", entry.lastSeen),
            )
        }
        return array.toString()
    }

    private fun sightingObject(
        row: BackupExportPayload.SightingWithWeather,
        audioZipPath: String?,
    ): JSONObject {
        val sighting = row.sighting
        val obj =
            JSONObject()
                .put("id", sighting.id)
                .put("species_id", sighting.speciesId)
                .put("observed_at_epoch", sighting.observedAtEpoch)
                .put("latitude", sighting.latitude)
                .put("longitude", sighting.longitude)
                .put("place_label", sighting.placeLabel)
                .put("note", sighting.note)
                .put("id_source", sighting.idSource.name.lowercase())
                .put("sync_status", sighting.syncStatus.name.lowercase())
        sighting.idConfidence?.let { obj.put("id_confidence", it.toDouble()) }
        audioZipPath?.let { obj.put("audio_file_path", it) }
        row.weather?.let { weather ->
            obj.put(
                "weather",
                JSONObject()
                    .put("sighting_id", weather.sightingId)
                    .put("temp_c", weather.tempC.toDouble())
                    .put("cloud_cover_pct", weather.cloudCoverPct)
                    .put("wind_ms", weather.windMs.toDouble())
                    .put("raw_json", weather.rawJson),
            )
        }
        return obj
    }
}

internal object BackupFormat {
    const val FORMAT_VERSION = 1
    const val MANIFEST_FORMAT_VERSION = "format_version"
    const val MANIFEST_FILE = "manifest.json"
    const val SIGHTINGS_FILE = "sightings.json"
    const val LIFE_LIST_FILE = "life_list.json"
    const val AUDIO_DIR = "audio/"
    const val ZIP_MIME_TYPE = "application/zip"
    const val ZIP_EXTENSION = ".wingmark.zip"
}
