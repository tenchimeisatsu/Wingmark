package com.wingmark.core.audio

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WavEncoderTest {
    @Test
    fun header_containsSampleRateAndPcmLength() {
        val pcmLength = 960
        val header = WavEncoder.buildHeader(pcmLength, BirdAudioConfig.Default)
        assertEquals(44, header.size)

        val buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
        buffer.position(24)
        assertEquals(48_000, buffer.int)
        buffer.position(40)
        assertEquals(pcmLength, buffer.int)
    }
}
