package com.wingmark.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.wingmark.core.model.BreedingStatus

@Entity(
    tableName = "species",
    indices = [
        Index(value = ["common_name_ru"], name = "idx_species_common_name"),
        Index(value = ["scientific_name"], name = "idx_species_scientific"),
        Index(value = ["ebird_code"], unique = true),
    ],
)
data class SpeciesEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "scientific_name")
    val scientificName: String,
    @ColumnInfo(name = "common_name_ru")
    val commonNameRu: String,
    @ColumnInfo(name = "ebird_code")
    val ebirdCode: String,
    @ColumnInfo(name = "family_ru")
    val familyRu: String,
    @ColumnInfo(name = "order_name")
    val orderName: String,
    @ColumnInfo(name = "breeding_status")
    val breedingStatus: BreedingStatus,
    @ColumnInfo(name = "description_short")
    val descriptionShort: String,
    @ColumnInfo(name = "thumbnail_asset")
    val thumbnailAsset: String? = null,
)
