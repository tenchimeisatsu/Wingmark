package com.wingmark.app.backup

import android.content.Context
import com.wingmark.app.data.photo.SightingPhotoStore
import com.wingmark.core.backup.BackupApplyResult
import com.wingmark.core.backup.BackupImportMode
import com.wingmark.core.backup.BackupParsedArchive
import com.wingmark.core.backup.WingmarkBackupArtifacts
import com.wingmark.core.database.WingmarkDatabase
import com.wingmark.core.database.dao.SightingDao
import com.wingmark.core.database.dao.SightingPhotoDao
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.WeatherSnapshotDao
import com.wingmark.app.weather.WeatherBackfillScheduler
import com.wingmark.core.database.mapper.toEntity
import com.wingmark.core.model.SightingPhoto
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.zip.ZipFile
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.room.withTransaction

@Singleton
class BackupImportApplier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val database: WingmarkDatabase,
        private val sightingDao: SightingDao,
        private val sightingPhotoDao: SightingPhotoDao,
        private val speciesDao: SpeciesDao,
        private val weatherSnapshotDao: WeatherSnapshotDao,
        private val weatherBackfillScheduler: WeatherBackfillScheduler,
        private val photoStore: SightingPhotoStore,
    ) {
        suspend fun apply(
            archiveFile: File,
            parsed: BackupParsedArchive,
            mode: BackupImportMode,
        ): BackupApplyResult =
            withContext(Dispatchers.IO) {
                val recordingsDir = File(context.filesDir, RECORDINGS_DIR).apply { mkdirs() }
                var imported = 0
                var skippedConflicts = 0
                var overwritten = 0
                var skippedUnknownSpecies = 0
                var audioFilesRestored = 0
                var photoFilesRestored = 0

                ZipFile(archiveFile).use { zip ->
                    database.withTransaction {
                        if (mode == BackupImportMode.REPLACE_ALL) {
                            sightingDao.getAllOrdered().forEach { existing ->
                                existing.audioFilePath?.takeIf { it.isNotBlank() }?.let { path ->
                                    runCatching { File(path).delete() }
                                }
                            }
                            sightingDao.deleteAll()
                            photoStore.deleteAllPhotos()
                        }

                        parsed.sightings.forEach { row ->
                            if (speciesDao.getById(row.sighting.speciesId) == null) {
                                skippedUnknownSpecies++
                                return@forEach
                            }

                            val existing = sightingDao.getById(row.sighting.id)
                            when (mode) {
                                BackupImportMode.MERGE_SKIP_CONFLICTS -> {
                                    if (existing != null) {
                                        skippedConflicts++
                                        return@forEach
                                    }
                                }
                                BackupImportMode.MERGE_OVERWRITE_CONFLICTS -> {
                                    if (existing != null) {
                                        overwritten++
                                        sightingPhotoDao.getBySightingId(existing.id).forEach { photo ->
                                            photoStore.deletePhotoFile(photo.filePath)
                                        }
                                        photoStore.deleteSightingPhotos(existing.id)
                                        sightingPhotoDao.deleteBySightingId(existing.id)
                                    }
                                }
                                BackupImportMode.REPLACE_ALL -> Unit
                            }

                            var sighting = row.sighting
                            row.audioZipPath?.let { zipPath ->
                                if (!zipPath.startsWith(WingmarkBackupArtifacts.AUDIO_DIR)) return@let
                                val entry = zip.getEntry(zipPath) ?: return@let
                                val fileName = zipPath.removePrefix(WingmarkBackupArtifacts.AUDIO_DIR)
                                if (fileName.isBlank() || fileName.contains("..")) return@let
                                val target = File(recordingsDir, fileName)
                                zip.getInputStream(entry).use { input ->
                                    target.outputStream().use { output -> input.copyTo(output) }
                                }
                                sighting = sighting.copy(audioFilePath = target.absolutePath)
                                audioFilesRestored++
                            }

                            sightingDao.insert(sighting.toEntity())
                            row.weather?.let { weatherSnapshotDao.insert(it.toEntity()) }
                            row.photos.forEach { photo ->
                                val entry = zip.getEntry(photo.zipPath) ?: return@forEach
                                val fileName = photo.zipPath.substringAfterLast('/')
                                val restored =
                                    photoStore.restorePhotoFile(
                                        sightingId = sighting.id,
                                        fileName = fileName,
                                    ) { target ->
                                        zip.getInputStream(entry).use { input ->
                                            target.outputStream().use { output -> input.copyTo(output) }
                                        }
                                    }
                                sightingPhotoDao.insert(
                                    SightingPhoto(
                                        id = photo.id,
                                        sightingId = sighting.id,
                                        filePath = restored.absolutePath,
                                        createdAtEpoch = photo.createdAtEpoch,
                                        sortOrder = photo.sortOrder,
                                    ).toEntity(),
                                )
                                photoFilesRestored++
                            }
                            imported++
                        }
                    }
                }

                if (imported > 0) {
                    weatherBackfillScheduler.enqueuePendingBackfill()
                }

                BackupApplyResult(
                    imported = imported,
                    skippedConflicts = skippedConflicts,
                    overwritten = overwritten,
                    skippedUnknownSpecies = skippedUnknownSpecies,
                    audioFilesRestored = audioFilesRestored,
                    photoFilesRestored = photoFilesRestored,
                )
            }

        private companion object {
            const val RECORDINGS_DIR = "recordings"
        }
    }
