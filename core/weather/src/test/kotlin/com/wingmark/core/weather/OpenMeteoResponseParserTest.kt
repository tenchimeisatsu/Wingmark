package com.wingmark.core.weather

import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoResponseParserTest {
    private val zone = ZoneId.of("Europe/Moscow")

    @Test
    fun parseHourlySnapshot_picksClosestHour() {
        val body =
            """
            {
              "hourly": {
                "time": ["2026-06-01T11:00", "2026-06-01T12:00", "2026-06-01T13:00"],
                "temperature_2m": [18.1, 19.4, 20.0],
                "cloud_cover": [40, 55, 70],
                "wind_speed_10m": [2.5, 3.1, 4.0]
              }
            }
            """.trimIndent()
        val observedAt =
            java.time.LocalDateTime
                .of(2026, 6, 1, 12, 20)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()

        val result =
            OpenMeteoResponseParser.parseHourlySnapshot(
                sightingId = "sg-1",
                observedAtEpochMs = observedAt,
                responseBody = body,
                zoneId = zone,
            )

        assertTrue(result is OpenMeteoResult.Success)
        val snapshot = (result as OpenMeteoResult.Success).snapshot
        assertEquals("sg-1", snapshot.sightingId)
        assertEquals(19.4f, snapshot.tempC, 0.01f)
        assertEquals(55, snapshot.cloudCoverPct)
        assertEquals(3.1f, snapshot.windMs, 0.01f)
    }
}
