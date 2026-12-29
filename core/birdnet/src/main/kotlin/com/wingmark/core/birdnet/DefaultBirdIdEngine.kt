package com.wingmark.core.birdnet

import java.io.File

class DefaultBirdIdEngine(
    private val soundIdClient: SoundIdClient,
    private val networkStatus: NetworkStatusProvider,
    private val labelMapper: SpeciesLabelMapper,
    private val catalogIndexSource: CatalogSpeciesIndexSource,
) : BirdIdEngine {
    override suspend fun identify(
        audioFile: File,
        geoHint: GeoHint?,
    ): BirdIdResult {
        if (!networkStatus.isOnline()) {
            return BirdIdResult.UnavailableOffline
        }
        return when (val result = soundIdClient.analyze(audioFile, geoHint)) {
            is SoundIdAnalyzeResult.Success -> {
                val index = catalogIndexSource.getIndex()
                val mapped = labelMapper.mapPredictions(result.predictions, index)
                val ruOnly = RuChecklistPredictionFilter.filter(mapped, index)
                BirdIdResult.Success(ruOnly)
            }
            is SoundIdAnalyzeResult.Failure ->
                BirdIdResult.Error(result.message)
        }
    }
}
