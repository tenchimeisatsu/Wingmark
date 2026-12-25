package com.wingmark.core.backup

sealed class BackupImportException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class UnsupportedFormatVersion(
        val version: Int,
    ) : BackupImportException("Неподдерживаемая версия архива: $version")

    class InvalidArchive(
        detail: String,
        cause: Throwable? = null,
    ) : BackupImportException("Повреждённый архив: $detail", cause)

    class MissingEntry(
        entryName: String,
    ) : BackupImportException("В архиве нет обязательного файла: $entryName")
}
