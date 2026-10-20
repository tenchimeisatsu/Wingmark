package com.wingmark.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.wingmark.core.database.entity.SpeciesEntity

data class LifeListRow(
    @Embedded
    val species: SpeciesEntity,
    @ColumnInfo(name = "sighting_count")
    val sightingCount: Int,
    @ColumnInfo(name = "last_seen")
    val lastSeen: Long,
)
