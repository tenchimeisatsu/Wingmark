package com.wingmark.core.database.dao

import androidx.room.ColumnInfo

/** Lightweight projection for Sound ID label mapping. */
data class SpeciesScientificIndexRow(
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "scientific_name")
    val scientificName: String,
)
