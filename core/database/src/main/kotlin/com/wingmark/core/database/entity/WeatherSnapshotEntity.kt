package com.wingmark.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "weather_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = SightingEntity::class,
            parentColumns = ["id"],
            childColumns = ["sighting_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WeatherSnapshotEntity(
    @PrimaryKey
    @ColumnInfo(name = "sighting_id")
    val sightingId: String,
    @ColumnInfo(name = "temp_c")
    val tempC: Float,
    @ColumnInfo(name = "cloud_cover_pct")
    val cloudCoverPct: Int,
    @ColumnInfo(name = "wind_ms")
    val windMs: Float,
    @ColumnInfo(name = "raw_json")
    val rawJson: String,
)
