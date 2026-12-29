package com.wingmark.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions

@Fts4(
    contentEntity = SpeciesEntity::class,
    tokenizer = FtsOptions.TOKENIZER_UNICODE61,
)
@Entity(tableName = "species_fts")
data class SpeciesFtsEntity(
    @ColumnInfo(name = "common_name_ru")
    val commonNameRu: String,
    @ColumnInfo(name = "scientific_name")
    val scientificName: String,
)
