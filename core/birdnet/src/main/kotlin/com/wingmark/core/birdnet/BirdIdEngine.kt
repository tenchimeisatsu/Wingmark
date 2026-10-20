package com.wingmark.core.birdnet

import java.io.File

/**
 * App-facing entry for identify-by-sound: network gate + [SoundIdClient].
 */
interface BirdIdEngine {
    suspend fun identify(
        audioFile: File,
        geoHint: GeoHint? = null,
    ): BirdIdResult
}

sealed interface BirdIdResult {
    data class Success(
        val predictions: List<SoundPrediction>,
    ) : BirdIdResult

    /** No connectivity — Sound ID is unavailable (offline UX). */
    data object UnavailableOffline : BirdIdResult

    data class Error(
        val message: String,
    ) : BirdIdResult
}
