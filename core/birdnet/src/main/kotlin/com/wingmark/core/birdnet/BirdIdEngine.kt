package com.wingmark.core.birdnet

import java.io.File

/**
 * Точка входа для определения по голосу: проверка сети и [SoundIdClient].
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

    /** Нет сети — определение по голосу недоступно. */
    data object UnavailableOffline : BirdIdResult

    data class Error(
        val message: String,
    ) : BirdIdResult
}
