package com.wingmark.core.backup

import java.io.File
import java.util.zip.ZipFile

/** Чтение и проверка архива `.wingmark.zip` (manifest v1). */
class WingmarkBackupImporter {
    fun parse(archiveFile: File): BackupParsedArchive {
        if (!archiveFile.isFile) {
            throw BackupImportException.InvalidArchive("not a file")
        }
        return try {
            ZipFile(archiveFile).use { zip ->
                val manifestBytes =
                    zip.getEntry(BackupFormat.MANIFEST_FILE)?.let { entry ->
                        zip.getInputStream(entry).use { it.readBytes() }
                    } ?: throw BackupImportException.MissingEntry(BackupFormat.MANIFEST_FILE)

                val sightingsBytes =
                    zip.getEntry(BackupFormat.SIGHTINGS_FILE)?.let { entry ->
                        zip.getInputStream(entry).use { it.readBytes() }
                    } ?: throw BackupImportException.MissingEntry(BackupFormat.SIGHTINGS_FILE)

                val manifest =
                    BackupJsonReader.parseManifest(manifestBytes.decodeToString())
                val sightings =
                    BackupJsonReader.parseSightings(sightingsBytes.decodeToString())

                BackupParsedArchive(
                    manifest = manifest,
                    sightings = sightings,
                )
            }
        } catch (e: BackupImportException) {
            throw e
        } catch (e: Exception) {
            throw BackupImportException.InvalidArchive(e.message ?: "read failed", e)
        }
    }
}
