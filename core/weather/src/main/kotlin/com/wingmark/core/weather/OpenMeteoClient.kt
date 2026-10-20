package com.wingmark.core.weather

import java.io.IOException
import java.net.SocketTimeoutException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Fetches hourly weather for a sighting via [Open-Meteo](https://open-meteo.com/).
 *
 * @see docs/INTEGRATIONS.md §3
 */
class OpenMeteoClient(
    private val okHttpClient: OkHttpClient,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) {
    suspend fun fetchForSighting(
        sightingId: String,
        latitude: Double,
        longitude: Double,
        observedAtEpochMs: Long,
    ): OpenMeteoResult =
        withContext(Dispatchers.IO) {
            val observedDate =
                Instant.ofEpochMilli(observedAtEpochMs).atZone(zoneId).toLocalDate()
            val daysAgo = ChronoUnit.DAYS.between(observedDate, LocalDate.now(zoneId))
            val baseUrl =
                if (daysAgo <= FORECAST_MAX_DAYS_AGO) {
                    FORECAST_API_BASE
                } else {
                    ARCHIVE_API_BASE
                }
            val url =
                baseUrl
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("latitude", latitude.toString())
                    .addQueryParameter("longitude", longitude.toString())
                    .addQueryParameter("start_date", observedDate.format(DATE_FORMAT))
                    .addQueryParameter("end_date", observedDate.format(DATE_FORMAT))
                    .addQueryParameter("hourly", HOURLY_PARAMS)
                    .addQueryParameter("timezone", "auto")
                    .build()

            val request =
                Request
                    .Builder()
                    .url(url)
                    .get()
                    .build()

            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext OpenMeteoResult.Failure(
                            retryable = response.code >= 500 || response.code == 429,
                            message = "Open-Meteo HTTP ${response.code}",
                        )
                    }
                    OpenMeteoResponseParser.parseHourlySnapshot(
                        sightingId = sightingId,
                        observedAtEpochMs = observedAtEpochMs,
                        responseBody = body,
                        zoneId = zoneId,
                    )
                }
            } catch (_: SocketTimeoutException) {
                OpenMeteoResult.Failure(retryable = true, message = "Open-Meteo timeout")
            } catch (_: IOException) {
                OpenMeteoResult.Failure(retryable = true, message = "Open-Meteo network error")
            }
        }

    companion object {
        private const val FORECAST_API_BASE = "https://api.open-meteo.com/v1/forecast"
        private const val ARCHIVE_API_BASE = "https://archive-api.open-meteo.com/v1/archive"
        private const val HOURLY_PARAMS = "temperature_2m,cloud_cover,wind_speed_10m"
        private const val FORECAST_MAX_DAYS_AGO = 92L
        private val DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE
    }
}
