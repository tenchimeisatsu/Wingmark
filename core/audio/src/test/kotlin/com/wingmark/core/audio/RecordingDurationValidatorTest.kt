package com.wingmark.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingDurationValidatorTest {
    private val config = BirdAudioConfig.Default

    @Test
    fun isLongEnough_requiresThreeSeconds() {
        assertFalse(RecordingDurationValidator.isLongEnough(2_999, config))
        assertTrue(RecordingDurationValidator.isLongEnough(3_000, config))
    }

    @Test
    fun clampDuration_respectsMax() {
        assertEquals(15_000L, RecordingDurationValidator.clampDurationMs(45_000, config))
    }

    @Test
    fun pcmByteCount_matches48kMono16bit() {
        val oneSecond = RecordingDurationValidator.pcmByteCountForDuration(1_000, config)
        assertEquals(48_000 * 2, oneSecond)
    }
}
