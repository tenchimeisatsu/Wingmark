package com.wingmark.core.birdnet

/**
 * One candidate from the Sound ID API (BirdNET-compatible shape).
 *
 * [catalogSpeciesId] is filled by [SpeciesLabelMapper] after the HTTP API response.
 */
data class SoundPrediction(
    val label: String,
    val scientificName: String,
    val confidence: Float,
    val catalogSpeciesId: String? = null,
)
