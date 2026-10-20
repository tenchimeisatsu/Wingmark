package com.wingmark.app.ui.sighting

/** Prefill for SaveSightingSheet after Sound ID «Это она». */
data class SoundSightingContext(
    val speciesId: String,
    val commonNameRu: String,
    val scientificName: String,
    val audioFilePath: String,
    val confidence: Float,
)
