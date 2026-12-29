package com.wingmark.core.birdnet

import org.json.JSONArray
import org.json.JSONObject

internal object SoundIdResponseParser {
    fun parse(body: String): SoundIdAnalyzeResult {
        if (body.isBlank()) {
            return invalid("Сервис прислал пустой ответ.")
        }
        return try {
            val root = JSONObject(body)
            val predictionsArray: JSONArray =
                when {
                    root.has("predictions") -> root.getJSONArray("predictions")
                    root.has("results") -> root.getJSONArray("results")
                    else -> return invalid("Сервис не прислал список совпадений.")
                }
            val predictions = buildList {
                for (index in 0 until predictionsArray.length()) {
                    add(parsePrediction(predictionsArray.getJSONObject(index)))
                }
            }
            SoundIdAnalyzeResult.Success(predictions)
        } catch (_: Exception) {
            invalid("Не удалось разобрать ответ сервиса.")
        }
    }

    private fun parsePrediction(item: JSONObject): SoundPrediction {
        val label = item.optString("label").ifBlank { item.optString("common_name") }
        val scientificName =
            item.optString("scientific_name").ifBlank {
                label.substringBefore('_').trim().ifBlank { label }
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
