package com.wingmark.core.weather

import com.wingmark.core.model.WeatherSnapshot
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import org.json.JSONObject

internal object OpenMeteoResponseParser {
    private val hourlyTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    fun parseHourlySnapshot(
        sightingId: String,
        observedAtEpochMs: Long,
        responseBody: String,
        zoneId: ZoneId,
    ): OpenMeteoResult {
        return try {
            val root = JSONObject(responseBody)
            val hourly = root.optJSONObject("hourly") ?: return missingField("hourly")
            val times = hourly.optJSONArray("time") ?: return missingField("hourly.time")
            if (times.length() == 0) {
                return OpenMeteoResult.Failure(
                    retryable = true,
                    message = "Open-Meteo returned empty hourly series",
                )
            }
            val temperatures = hourly.optJSONArray("temperature_2m") ?: return missingField("temperature_2m")
            val cloudCover = hourly.optJSONArray("cloud_cover") ?: return missingField("cloud_cover")
            val windSpeed = hourly.optJSONArray("wind_speed_10m") ?: return missingField("wind_speed_10m")

            val target = Instant.ofEpochMilli(observedAtEpochMs)
            val index = pickClosestHourIndex(times, target, zoneId) ?: return parseFailure("No matching hour")
            if (index >= temperatures.length() || index >= cloudCover.length() || index >= windSpeed.length()) {
                return parseFailure("Hourly arrays length mismatch")
            }

            val temp = temperatures.optDouble(index, Double.NaN)
            val clouds = cloudCover.optInt(index, -1)
            val wind = windSpeed.optDouble(index, Double.NaN)
            if (temp.isNaN() || clouds < 0 || wind.isNaN()) {
                return OpenMeteoResult.Failure(
                    retryable = true,
                    message = "Open-Meteo returned incomplete hourly values",
                )
            }

            OpenMeteoResult.Success(
                WeatherSnapshot(
                    sightingId = sightingId,
                    tempC = temp.toFloat(),
                    cloudCoverPct = clouds.coerceIn(0, 100),
                    windMs = wind.toFloat(),
                    rawJson = responseBody,
                ),
            )
        } catch (e: Exception) {
            OpenMeteoResult.Failure(
                retryable = false,
                message = e.message ?: "Failed to parse Open-Meteo response",
            )
        }
    }

    private fun pickClosestHourIndex(
        times: org.json.JSONArray,
        target: Instant,
        zoneId: ZoneId,
    ): Int? {
        var bestIndex: Int? = null
        var bestDeltaMinutes = Long.MAX_VALUE
        for (i in 0 until times.length()) {
            val raw = times.optString(i, "")
            if (raw.isBlank()) continue
            val parsed =
                runCatching {
                    LocalDateTime.parse(raw, hourlyTimeFormatter).atZone(zoneId).toInstant()
                }.getOrNull() ?: continue
            val delta = kotlin.math.abs(ChronoUnit.MINUTES.between(parsed, target))
            if (delta < bestDeltaMinutes) {
                bestDeltaMinutes = delta
                bestIndex = i
            }
        }
        return bestIndex
    }

    private fun missingField(field: String): OpenMeteoResult.Failure =
        OpenMeteoResult.Failure(
            retryable = false,
            message = "Open-Meteo response missing $field",
        )

    private fun parseFailure(message: String): OpenMeteoResult.Failure =
        OpenMeteoResult.Failure(retryable = false, message = message)
}
