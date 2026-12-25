package com.wingmark.core.birdnet

/**
 * Один кандидат из сервиса распознавания голоса.
 *
 * [catalogSpeciesId] заполняет [SpeciesLabelMapper] после ответа HTTP API.
 */
data class SoundPrediction(
    val label: String,
    val scientificName: String,
    val confidence: Float,
    val catalogSpeciesId: String? = null,
)
