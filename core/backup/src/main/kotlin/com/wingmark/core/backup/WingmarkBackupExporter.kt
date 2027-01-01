package com.wingmark.core.backup

import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Сборка архива `.wingmark.zip` (manifest v1). */
class WingmarkBackupExporter {
    fun export(
        outputStream: OutputStream,
        payload: BackupExportPayload,
    ): BackupExportResult {
        val audioZipPathBySightingId = linkedMapOf<String, String>()
        if (payload.options.includeAudio) {
            payload.sightings.forEach { row ->
                val localPath = row.sighting.audioFilePath ?: return@forEach
                val file = File(localPath)
                if (!file.isFile) return@forEach
                val entryName = BackupFormat.AUDIO_DIR + file.name
                audioZipPathBySightingId[row.sighting.id] = entryName
            }
        }

        val photoZipPathsBySightingId = linkedMapOf<String, List<Pair<String, String>>>()
        payload.sightings.forEach { row ->
            val exported = mutableListOf<Pair<String, String>>()
            row.photos.forEach { photo ->
                val file = File(photo.filePath)
                if (!file.isFile) return@forEach
                val entryName =
                    BackupFormat.PHOTOS_DIR +
                        BackupPaths.safeSegment(row.sighting.id) +
                        "/" +
                        BackupPaths.safeFileName(file.name)
                exported += photo.id to entryName
            }
            if (exported.isNotEmpty()) {
                photoZipPathsBySightingId[row.sighting.id] = exported
            }
        }

        ZipOutputStream(outputStream).use { zip ->
            writeEntry(zip, BackupFormat.MANIFEST_FILE, BackupJsonWriter.manifestJson(payload))
            writeEntry(
                zip,
                BackupFormat.SIGHTINGS_FILE,
                BackupJsonWriter.sightingsJson(
                    payload,
                    audioZipPathBySightingId,
                    photoZipPathsBySightingId,
                ),
            )
            writeEntry(
                zip,
                BackupFormat.LIFE_LIST_FILE,
                BackupJsonWriter.lifeListJson(payload.lifeList),
            )
            if (payload.options.includeAudio) {
                audioZipPathBySightingId.forEach { (sightingId, entryName) ->
                    val localPath =
                        payload.sightings
                            .first { it.sighting.id == sightingId }
                            .sighting.audioFilePath
                            ?: return@forEach
                    val file = File(localPath)
                    zip.putNextEntry(ZipEntry(entryName))
                    file.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            photoZipPathsBySightingId.forEach { (sightingId, photos) ->
                val row = payload.sightings.first { it.sighting.id == sightingId }
                photos.forEach { (photoId, entryName) ->
                    val localPath =
                        row.photos.first { it.id == photoId }.filePath
                    val file = File(localPath)
                    zip.putNextEntry(ZipEntry(entryName))
                    file.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }

        return BackupExportResult(
            sightingsExported = payload.sightings.size,
            audioFilesExported = audioZipPathBySightingId.size,
            photoFilesExported = photoZipPathsBySightingId.values.sumOf { it.size },
        )
    }

    private fun writeEntry(
        zip: ZipOutputStream,
        name: String,
        content: String,
    ) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }
}

data class BackupExportResult(
    val sightingsExported: Int,
    val audioFilesExported: Int,
    val photoFilesExported: Int = 0,
)
