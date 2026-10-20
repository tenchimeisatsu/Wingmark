package com.wingmark.core.birdnet

/**
 * Maps BirdNET-style API labels to local catalog [SoundPrediction.catalogSpeciesId].
 */
class SpeciesLabelMapper(
    private val logger: LabelMappingLogger = LabelMappingLogger.NoOp,
) {
    fun mapPredictions(
        predictions: List<SoundPrediction>,
        index: CatalogSpeciesIndex,
    ): List<SoundPrediction> =
        predictions.map { mapPrediction(it, index) }

    fun mapPrediction(
        prediction: SoundPrediction,
        index: CatalogSpeciesIndex,
    ): SoundPrediction {
        val resolved = index.resolveSpeciesId(prediction.label, prediction.scientificName)
        if (resolved == null) {
            logger.logUnmapped(prediction.label, prediction.scientificName)
            return prediction
        }
        return prediction.copy(catalogSpeciesId = resolved)
    }
}
