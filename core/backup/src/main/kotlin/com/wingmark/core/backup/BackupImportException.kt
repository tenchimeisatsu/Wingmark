package com.wingmark.core.backup

sealed class BackupImportException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class UnsupportedFormatVersion(
        val version: Int,
    ) : BackupImportException("Unsupported backup format version: $version")

    class InvalidArchive(
        detail: String,
        cause: Throwable? = null,
    ) : BackupImportException("Invalid backup archive: $detail", cause)

    class MissingEntry(
        entryName: String,
    ) : BackupImportException("Missing required entry: $entryName")
}
