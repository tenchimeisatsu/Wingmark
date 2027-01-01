package com.wingmark.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sighting_photos",
    foreignKeys = [
        ForeignKey(
            entity = SightingEntity::class,
            parentColumns = ["id"],
            childColumns = ["sighting_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["sighting_id", "sort_order"], name = "idx_sighting_photos_sighting_order"),
    ],
)
data class SightingPhotoEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "sighting_id")
    val sightingId: String,
    @ColumnInfo(name = "file_path")
    val filePath: String,
    @ColumnInfo(name = "created_at_epoch")
    val createdAtEpoch: Long,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
)
