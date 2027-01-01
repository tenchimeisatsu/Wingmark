package com.wingmark.core.model

/** Своё фото конкретной встречи. Файл лежит в закрытой папке приложения. */
data class SightingPhoto(
    val id: String,
    val sightingId: String,
    val filePath: String,
    val createdAtEpoch: Long,
    val sortOrder: Int,
)
