package com.wingmark.core.backup

import java.io.File

internal object BackupPaths {
    fun safeSegment(value: String): String {
        val cleaned = value.replace(Regex("[^A-Za-z0-9._-]"), "_")
        require(cleaned.isNotBlank() && cleaned != "." && cleaned != "..") {
            "Некорректный сегмент пути копии."
        }
        return cleaned
    }

    fun safeFileName(value: String): String {
        val name = File(value).name
        require(!name.contains("..") && name.isNotBlank()) {
            "Некорректное имя файла копии."
        }
        return safeSegment(name)
    }

    fun isSafePhotoZipPath(
        zipPath: String,
        sightingId: String,
    ): Boolean {
        if (!zipPath.startsWith(BackupFormat.PHOTOS_DIR)) return false
        if (zipPath.contains("..")) return false
        val relative = zipPath.removePrefix(BackupFormat.PHOTOS_DIR)
        val parts = relative.split('/')
        if (parts.size != 2) return false
        val folder = parts[0]
        val fileName = parts[1]
        if (folder.isBlank() || fileName.isBlank()) return false
        return folder == safeSegment(sightingId) && fileName == safeFileName(fileName)
    }
}
