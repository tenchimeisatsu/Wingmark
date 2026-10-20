package com.wingmark.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.SyncStatus

@Entity(
    tableName = "sightings",
    foreignKeys = [
        ForeignKey(
            entity = SpeciesEntity::class,
            parentColumns = ["id"],
            childColumns = ["species_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["species_id", "observed_at_epoch"], name = "idx_sightings_species_time"),
    ],
)
data class SightingEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "species_id")
    val speciesId: String,
    @ColumnInfo(name = "observed_at_epoch")
    val observedAtEpoch: Long,
    @ColumnInfo(name = "latitude")
    val latitude: Double,
    @ColumnInfo(name = "longitude")
    val longitude: Double,
    @ColumnInfo(name = "place_label")
    val placeLabel: String,
    @ColumnInfo(name = "note")
    val note: String,
    @ColumnInfo(name = "audio_file_path")
    val audioFilePath: String? = null,
    @ColumnInfo(name = "id_confidence")
    val idConfidence: Float? = null,
    @ColumnInfo(name = "id_source")
    val idSource: IdSource,
    @ColumnInfo(name = "sync_status")
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
