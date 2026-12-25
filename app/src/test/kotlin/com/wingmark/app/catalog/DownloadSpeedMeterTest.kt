package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadSpeedMeterTest {
    @Test
    fun label_formatsMegabytesPerSecond() {
        val meter = DownloadSpeedMeter()
        assertEquals("1,5 МБ/с", meter.label(1.5 * 1024 * 1024))
        assertEquals("50 КБ/с", meter.label(50 * 1024.0))
        assertEquals("", meter.label(0.0))
    }

    @Test
    fun add_reportsPositiveSpeed() {
        val meter = DownloadSpeedMeter(windowMs = 1L)
        val speed = meter.add(256 * 1024)
        assertTrue(speed > 0.0)
        assertTrue(meter.label(speed).isNotBlank())
    }
}
