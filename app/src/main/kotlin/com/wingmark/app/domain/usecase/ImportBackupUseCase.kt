package com.wingmark.app.domain.usecase

import android.content.Context
import android.net.Uri
import com.wingmark.app.backup.BackupImportApplier
import com.wingmark.core.backup.BackupApplyResult
import com.wingmark.core.backup.BackupImportMode
import com.wingmark.core.backup.BackupParsedArchive
import com.wingmark.core.backup.WingmarkBackupArtifacts
import com.wingmark.core.backup.WingmarkBackupImporter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

class ImportBackupUseCase
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val importer: WingmarkBackupImporter,
        private val applier: BackupImportApplier,
    ) {
        suspend fun parseArchive(uri: Uri): BackupParsedArchive {
            val file = copyToCache(uri)
            return importer.parse(file)
        }

        suspend fun import(
            uri: Uri,
            mode: BackupImportMode,
        ): BackupApplyResult {
            val file = copyToCache(uri)
            val parsed = importer.parse(file)
            return applier.apply(archiveFile = file, parsed = parsed, mode = mode)
        }

        private fun copyToCache(uri: Uri): File {
            val target =
                File(
                    context.cacheDir,
                    "import-${System.currentTimeMillis()}${WingmarkBackupArtifacts.FILE_EXTENSION}",
                )
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Не удалось открыть файл резервной копии")
            return target
        }
    }
