package com.wingmark.core.birdnet

import java.io.File
import kotlinx.coroutines.delay

/**
 * Stand-in for the online Sound ID API: fixed top-5 from the RU catalog (dev / UI wiring).
 */
class FakeSoundIdClient(
    private val simulatedLatencyMs: Long = DEFAULT_LATENCY_MS,
) : SoundIdClient {
    override suspend fun analyze(
        audioFile: File,
        geoHint: GeoHint?,
    ): SoundIdAnalyzeResult {
        require(audioFile.isFile) { "Audio file missing: ${audioFile.path}" }
        delay(simulatedLatencyMs)
        return SoundIdAnalyzeResult.Success(FAKE_PREDICTIONS)
    }

    companion object {
        const val DEFAULT_LATENCY_MS = 900L

        /** Five catalog species (ids from `species_ru_v1.json`). */
        val FAKE_PREDICTIONS: List<SoundPrediction> =
            listOf(
                SoundPrediction(
                    label = "Parus major_Great Tit",
                    scientificName = "Parus major",
                    confidence = 0.84f,
                    catalogSpeciesId = "gretit1",
                ),
                SoundPrediction(
                    label = "Erithacus rubecula_European Robin",
                    scientificName = "Erithacus rubecula",
                    confidence = 0.71f,
                    catalogSpeciesId = "eurrob1",
                ),
                SoundPrediction(
                    label = "Dendrocopos major_Great Spotted Woodpecker",
                    scientificName = "Dendrocopos major",
                    confidence = 0.58f,
                    catalogSpeciesId = "grswoo",
                ),
                SoundPrediction(
                    label = "Passer domesticus_House Sparrow",
                    scientificName = "Passer domesticus",
                    confidence = 0.41f,
                    catalogSpeciesId = "houspa",
                ),
                SoundPrediction(
                    label = "Corvus corone_Carrion Crow",
                    scientificName = "Corvus corone",
                    confidence = 0.29f,
                    catalogSpeciesId = "carcro1",
                ),
            )
    }
}
