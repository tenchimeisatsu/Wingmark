package com.wingmark.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "species_traits",
    primaryKeys = ["species_id", "trait_key", "trait_value"],
    foreignKeys = [
        ForeignKey(
            entity = SpeciesEntity::class,
            parentColumns = ["id"],
            childColumns = ["species_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["trait_key", "trait_value"], name = "idx_traits_key_value"),
    ],
)
data class SpeciesTraitEntity(
    @ColumnInfo(name = "species_id")
    val speciesId: String,
    @ColumnInfo(name = "trait_key")
    val traitKey: String,
    @ColumnInfo(name = "trait_value")
    val traitValue: String,
)
