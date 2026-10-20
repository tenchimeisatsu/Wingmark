package com.wingmark.core.audio

import android.media.AudioFormat

/** BirdNET / Sound ID friendly capture settings (see docs/ARCHITECTURE.md §5). */
data class BirdAudioConfig(
    val sampleRateHz: Int = 48_000,
    val channelConfig: Int = AudioFormat.CHANNEL_IN_MONO,
    val encoding: Int = AudioFormat.ENCODING_PCM_16BIT,
    val minDurationMs: Long = 3_000,
    val maxDurationMs: Long = 30_000,
) {
    val bytesPerSample: Int
        get() = when (encoding) {
            AudioFormat.ENCODING_PCM_16BIT -> 2
            AudioFormat.ENCODING_PCM_8BIT -> 1
            else -> throw IllegalArgumentException("Unsupported encoding: $encoding")
        }

    val channelCount: Int
        get() = when (channelConfig) {
            AudioFormat.CHANNEL_IN_MONO -> 1
            AudioFormat.CHANNEL_IN_STEREO -> 2
            else -> throw IllegalArgumentException("Unsupported channel config: $channelConfig")
        }

    companion object {
        val Default = BirdAudioConfig()
    }
}
