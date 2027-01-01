package com.wingmark.core.backup

import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.Species
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.WeatherSnapshot
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream

class WingmarkBackupExporterTest {
    @Test
    fun export_writesManifestSightingsAndLifeList() {
        val species =
            Species(
                id = "parus_major",
                scientificName = "Parus major",
                commonNameRu = "Большая синица",
                ebirdCode = "gretit",
                familyRu = "Синицы",
                orderName = "Passeriformes",
                breedingStatus = BreedingStatus.NESTING,
                descriptionShort = "",
            )
        val sighting =
            Sighting(
                id = "sig-1",
                speciesId = species.id,
                observedAtEpoch = 1_700_000_000_000L,
                latitude = 55.75,
                longitude = 37.62,
                placeLabel = "Москва",
                note = "test",
                idSource = IdSource.MANUAL,
            )
        val payload =
            BackupExportPayload(
                appVersion = "1.0.0",
                speciesCatalogVersion = "ru_v1",
                exportedAtEpochMillis = 1_728_000_000_000L,
                sightings =
                    listOf(
                        BackupExportPayload.SightingWithWeather(
                            sighting = sighting,
                            weather =
                                WeatherSnapshot(
                                    sightingId = sighting.id,
                                    tempC = 10f,
                                    cloudCoverPct = 40,
                                    windMs = 2.5f,
                                    rawJson = "{}",
                                ),
                        ),
                    ),
                lifeList =
                    listOf(
                        LifeListEntry(
                            species = species,
                            sightingCount = 1,
                            lastSeen = sighting.observedAtEpoch,
                        ),
                    ),
                options = BackupExportOptions(includeAudio = false),
            )

        val bytes =
            ByteArrayOutputStream().use { buffer ->
                WingmarkBackupExporter().export(buffer, payload)
                buffer.toByteArray()
            }

        val entries = mutableMapOf<String, String>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                entries[entry.name] = zip.readBytes().decodeToString()
            }
        }

        assertTrue(entries.containsKey(BackupFormat.MANIFEST_FILE))
        assertTrue(entries.containsKey(BackupFormat.SIGHTINGS_FILE))
        assertTrue(entries.containsKey(BackupFormat.LIFE_LIST_FILE))

        val manifest = JSONObject(entries.getValue(BackupFormat.MANIFEST_FILE))
        assertEquals(1, manifest.getInt("format_version"))
        assertEquals("1.0.0", manifest.getString("app_version"))
        assertEquals("ru_v1", manifest.getString("species_catalog_version"))
        assertEquals(1, manifest.getInt("sightings_count"))
        assertEquals(false, manifest.getBoolean("includes_audio"))
    }

    @Test
    fun export_writesOwnPhotoFiles() {
        val photoFile = File.createTempFile("wingmark-export-photo", ".jpg")
        photoFile.deleteOnExit()
        photoFile.writeBytes(byteArrayOf(9, 8, 7))
        val sighting =
            Sighting(
                id = "sig-1",
                speciesId = "parus_major",
                observedAtEpoch = 1_700_000_000_000L,
                latitude = 55.75,
                longitude = 37.62,
                placeLabel = "Москва",
                note = "test",
                idSource = IdSource.MANUAL,
            )
        val payload =
            BackupExportPayload(
                appVersion = "1.0.0",
                speciesCatalogVersion = "ru_v1",
                exportedAtEpochMillis = 1_728_000_000_000L,
                sightings =
                    listOf(
                        BackupExportPayload.SightingWithWeather(
                            sighting = sighting,
                            weather = null,
                            photos =
                                listOf(
                                    com.wingmark.core.model.SightingPhoto(
                                        id = "photo-1",
                                        sightingId = sighting.id,
                                        filePath = photoFile.absolutePath,
                                        createdAtEpoch = 1L,
                                        sortOrder = 0,
                                    ),
                                ),
                        ),
                    ),
                lifeList = emptyList(),
                options = BackupExportOptions(includeAudio = false),
            )

        val bytes =
            ByteArrayOutputStream().use { buffer ->
                val result = WingmarkBackupExporter().export(buffer, payload)
                assertEquals(1, result.photoFilesExported)
                buffer.toByteArray()
            }

        val entries = mutableSetOf<String>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                entries += entry.name
            }
        }
        assertTrue(entries.contains("photos/sig-1/${photoFile.name}"))
    }
}
