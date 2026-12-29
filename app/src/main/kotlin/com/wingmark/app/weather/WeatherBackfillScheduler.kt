package com.wingmark.app.weather

interface WeatherBackfillScheduler {
    fun enqueueForSighting(sightingId: String)

    fun enqueuePendingBackfill()
}
