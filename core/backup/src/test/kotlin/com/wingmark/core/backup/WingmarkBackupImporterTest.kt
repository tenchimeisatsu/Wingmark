package com.wingmark.core.backup

import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.Species
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SightingPhoto
import com.wingmark.core.model.WeatherSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

class WingmarkBackupImporterTest {
    @Test
    fun import_roundTrip_matchesExport() {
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
                id = "sig-round",
                speciesId = species.id,
                observedAtEpoch = 1_700_000_000_000L,
                latitude = 55.75,
                longitude = 37.62,
                placeLabel = "Москва",
                note = "round-trip",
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
                                    tempC = 5f,
                                    cloudCoverPct = 10,
                                    windMs = 1f,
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

        val archiveFile = File.createTempFile("wingmark-import-test", ".zip")
        archiveFile.deleteOnExit()
        archiveFile.outputStream().use { stream ->
            WingmarkBackupExporter().export(stream, payload)
        }

        val parsed = WingmarkBackupImporter().parse(archiveFile)

        assertEquals(1, parsed.manifest.formatVersion)
        assertEquals(1, parsed.sightings.size)
        assertEquals(sighting.id, parsed.sightings.single().sighting.id)
        assertEquals(sighting.speciesId, parsed.sightings.single().sighting.speciesId)
        assertEquals("round-trip", parsed.sightings.single().sighting.note)
        assertEquals(5f, parsed.sightings.single().weather!!.tempC)
        assertTrue(parsed.sightings.single().photos.isEmpty())
    }

    @Test
    fun import_roundTrip_keepsOwnPhotos() {
        val photoFile = File.createTempFile("wingmark-photo", ".jpg")
        photoFile.deleteOnExit()
        photoFile.writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        val sighting =
            Sighting(
                id = "sig-photo",
                speciesId = "parus_major",
                observedAtEpoch = 1_700_000_000_000L,
                latitude = 55.75,
                longitude = 37.62,
                placeLabel = "Москва",
                note = "с фото",
                idSource = IdSource.MANUAL,
            )
        val photo =
            SightingPhoto(
                id = "photo-1",
                sightingId = sighting.id,
                filePath = photoFile.absolutePath,
                createdAtEpoch = 1_700_000_100_000L,
                sortOrder = 0,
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
                            photos = listOf(photo),
                        ),
                    ),
                lifeList = emptyList(),
                options = BackupExportOptions(includeAudio = false),
            )

        val archiveFile = File.createTempFile("wingmark-photo-import", ".zip")
        archiveFile.deleteOnExit()
        archiveFile.outputStream().use { stream ->
            WingmarkBackupExporter().export(stream, payload)
        }

        val parsed = WingmarkBackupImporter().parse(archiveFile)
        val importedPhoto = parsed.sightings.single().photos.single()
        assertEquals("photo-1", importedPhoto.id)
        assertEquals("photos/sig-photo/${photoFile.name}", importedPhoto.zipPath)
        ZipFile(archiveFile).use { zip ->
            val entry = zip.getEntry(importedPhoto.zipPath)
            val bytes = zip.getInputStream(entry).use { it.readBytes() }
            assertEquals(listOf<Byte>(1, 2, 3, 4, 5), bytes.toList())
        }
    }

    @Test(expected = BackupImportException.UnsupportedFormatVersion::class)
    fun import_rejectsUnknownFormatVersion() {
        val bytes =
            ByteArrayOutputStream().use { buffer ->
                WingmarkBackupExporter().export(buffer, minimalPayload())
                buffer.toByteArray()
            }
        val entries = mutableMapOf<String, String>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                entries[entry.name] = zip.readBytes().decodeToString()
            }
        }
        val badManifest =
            entries.getValue(BackupFormat.MANIFEST_FILE)
                .replace("\"format_version\":1", "\"format_version\":99")
        val archiveFile = File.createTempFile("wingmark-bad-version", ".zip")
        archiveFile.deleteOnExit()
        java.util.zip.ZipOutputStream(archiveFile.outputStream()).use { zip ->
            zip.putNextEntry(java.util.zip.ZipEntry(BackupFormat.MANIFEST_FILE))
            zip.write(badManifest.toByteArray())
            zip.closeEntry()
            zip.putNextEntry(java.util.zip.ZipEntry(BackupFormat.SIGHTINGS_FILE))
            zip.write(entries.getValue(BackupFormat.SIGHTINGS_FILE).toByteArray())
            zip.closeEntry()
        }

        WingmarkBackupImporter().parse(archiveFile)
    }

    private fun minimalPayload(): BackupExportPayload {
        val sighting =
            Sighting(
                id = "sig-1",
                speciesId = "parus_major",
                observedAtEpoch = 1L,
                latitude = 0.0,
                longitude = 0.0,
                placeLabel = "",
                note = "",
                idSource = IdSource.MANUAL,
            )
        return BackupExportPayload(
            appVersion = "1.0.0",
            speciesCatalogVersion = "ru_v1",
            exportedAtEpochMillis = 1L,
            sightings =
                listOf(
                    BackupExportPayload.SightingWithWeather(
                        sighting = sighting,
                        weather = null,
                    ),
                ),
            lifeList = emptyList(),
            options = BackupExportOptions(includeAudio = false),
        )
    }
}
