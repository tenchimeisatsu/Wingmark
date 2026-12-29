package com.wingmark.core.birdnet

/**
 * Оставляет только кандидатов, которые есть в локальном справочнике птиц РФ.
 */
object RuChecklistPredictionFilter {
    const val MAX_CANDIDATES = 5

    fun filter(
        predictions: List<SoundPrediction>,
        index: CatalogSpeciesIndex,
    ): List<SoundPrediction> =
        predictions
            .asSequence()
            .filter { prediction ->
                val id = prediction.catalogSpeciesId ?: return@filter false
                index.isInRuChecklist(id)
            }
            .take(MAX_CANDIDATES)
            .toList()
}
