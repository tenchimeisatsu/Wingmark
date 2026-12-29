package com.wingmark.core.birdnet

import java.io.File

/**
 * HTTP Sound ID API boundary (online only). See [HttpSoundIdClient].
 */
interface SoundIdClient {
    suspend fun analyze(
        audioFile: File,
        geoHint: GeoHint? = null,
    ): SoundIdAnalyzeResult
}

sealed interface SoundIdAnalyzeResult {
    data class Success(
        val predictions: List<SoundPrediction>,
    ) : SoundIdAnalyzeResult

    data class Failure(
        val kind: Kind,
        val message: String,
    ) : SoundIdAnalyzeResult {
        enum class Kind {
            Network,
            Http,
            PayloadTooLarge,
            ServiceUnavailable,
            InvalidResponse,
        }
    }
}
