package com.wingmark.app.ui.sighting

/** Предзаполнение формы встречи после распознавания и выбора «Это она». */
data class SoundSightingContext(
    val speciesId: String,
    val commonNameRu: String,
    val scientificName: String,
    val audioFilePath: String,
    val confidence: Float,
)
