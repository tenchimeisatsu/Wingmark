package com.wingmark.core.model

/** Вид из локального каталога (~800 записей РФ), доступ offline после загрузки пакета. */
data class Species(
    val id: String,
    val scientificName: String,
    val commonNameRu: String,
    val ebirdCode: String,
    val familyRu: String,
    val orderName: String,
    val breedingStatus: BreedingStatus,
    val descriptionShort: String,
    val thumbnailAsset: String? = null,
)
