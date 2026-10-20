package com.wingmark.core.audio

object RecordingDurationValidator {
    fun isLongEnough(durationMs: Long, config: BirdAudioConfig = BirdAudioConfig.Default): Boolean =
        durationMs >= config.minDurationMs

    fun clampDurationMs(durationMs: Long, config: BirdAudioConfig = BirdAudioConfig.Default): Long =
        durationMs.coerceIn(0, config.maxDurationMs)

    fun pcmByteCountForDuration(durationMs: Long, config: BirdAudioConfig = BirdAudioConfig.Default): Int {
        val samples = (config.sampleRateHz.toLong() * durationMs) / 1_000L
        return (samples * config.channelCount * config.bytesPerSample).toInt()
    }
}
