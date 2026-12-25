package com.wingmark.app.domain.usecase

import android.content.Context
import android.net.Uri
import com.wingmark.app.backup.BackupSnapshotFactory
import com.wingmark.core.backup.BackupExportOptions
import com.wingmark.core.backup.BackupExportResult
import com.wingmark.core.backup.WingmarkBackupExporter
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ExportBackupUseCase
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val snapshotFactory: BackupSnapshotFactory,
        private val exporter: WingmarkBackupExporter,
    ) {
        suspend fun invoke(
            destination: Uri,
            appVersion: String,
            options: BackupExportOptions,
        ): BackupExportResult {
            val payload = snapshotFactory.build(appVersion = appVersion, options = options)
            val outputStream =
                context.contentResolver.openOutputStream(destination, "w")
                    ?: error("Не удалось открыть файл для записи.")
            return outputStream.use { stream -> exporter.export(stream, payload) }
        }
    }
