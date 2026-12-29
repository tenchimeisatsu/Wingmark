package com.wingmark.core.weather

import com.wingmark.core.model.WeatherSnapshot

sealed interface OpenMeteoResult {
    data class Success(
        val snapshot: WeatherSnapshot,
    ) : OpenMeteoResult

    data class Failure(
        val retryable: Boolean,
        val message: String,
    ) : OpenMeteoResult
}
