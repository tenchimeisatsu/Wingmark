package com.wingmark.core.backup

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object WingmarkBackupArtifacts {
    const val FORMAT_VERSION: Int = BackupFormat.FORMAT_VERSION
    const val MIME_TYPE: String = BackupFormat.ZIP_MIME_TYPE
    const val FILE_EXTENSION: String = BackupFormat.ZIP_EXTENSION
    const val AUDIO_DIR: String = BackupFormat.AUDIO_DIR
    const val PHOTOS_DIR: String = BackupFormat.PHOTOS_DIR

    fun suggestedFileName(exportedAtEpochMillis: Long = System.currentTimeMillis()): String {
        val date =
            DateTimeFormatter.BASIC_ISO_DATE.format(
                Instant.ofEpochMilli(exportedAtEpochMillis).atZone(ZoneOffset.UTC),
            )
        return "wingmark-backup-$date$FILE_EXTENSION"
    }
}
