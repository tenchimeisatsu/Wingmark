package com.wingmark.core.birdnet

/**
 * One candidate from the Sound ID API (BirdNET-compatible shape).
 *
 * [catalogSpeciesId] is filled by [FakeSoundIdClient] or [SpeciesLabelMapper] (step 2.6), not by the HTTP API.
 */
data class SoundPrediction(
    val label: String,
    val scientificName: String,
    val confidence: Float,
    val catalogSpeciesId: String? = null,
)
