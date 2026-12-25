package com.wingmark.core.birdnet

import org.json.JSONObject

internal object WildEchoResponseParser {
    fun parse(body: String): SoundIdAnalyzeResult {
        if (body.isBlank()) {
            return invalid("Сервис прислал пустой ответ.")
        }
        return try {
            val root = JSONObject(body)
            val predictionsArray =
                when {
                    root.has("predictions") -> root.getJSONArray("predictions")
                    root.has("results") -> root.getJSONArray("results")
                    else -> return invalid("Сервис не прислал список совпадений.")
                }
            val predictions =
                buildList {
                    for (index in 0 until predictionsArray.length()) {
                        val item = predictionsArray.getJSONObject(index)
                        val group = item.optString("taxonomic_group").lowercase()
                        if (group.isNotBlank() && group != "bird" && group != "aves") {
                            continue
                        }
                        add(parsePrediction(item))
                    }
                }
            SoundIdAnalyzeResult.Success(predictions)
        } catch (_: Exception) {
            invalid("Не удалось разобрать ответ сервиса.")
        }
    }

    private fun parsePrediction(item: JSONObject): SoundPrediction {
        val scientificName =
            item.optString("scientific_name").ifBlank {
                item.optString("label").substringBefore('_').trim()
            }
        val commonName = item.optString("common_name")
        val label =
            when {
                commonName.isNotBlank() && scientificName.isNotBlank() ->
                    "${scientificName}_$commonName"
                item.optString("label").isNotBlank() -> item.optString("label")
                else -> scientificName
            }
        val confidenceRaw =
            when {
                item.has("confidence") -> item.getDouble("confidence").toFloat()
                item.has("score") -> item.getDouble("score").toFloat()
                else -> 0f
            }
        val confidence =
            if (confidenceRaw > 1f) {
                (confidenceRaw / 100f).coerceIn(0f, 1f)
            } else {
                confidenceRaw.coerceIn(0f, 1f)
            }
        return SoundPrediction(
            label = label,
            scientificName = scientificName,
            confidence = confidence,
            catalogSpeciesId = null,
        )
    }

    private fun invalid(message: String): SoundIdAnalyzeResult.Failure =
        SoundIdAnalyzeResult.Failure(
            kind = SoundIdAnalyzeResult.Failure.Kind.InvalidResponse,
            message = message,
        )
}
