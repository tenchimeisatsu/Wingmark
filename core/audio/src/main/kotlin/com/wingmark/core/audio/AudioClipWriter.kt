package com.wingmark.core.audio

import java.io.File
import java.util.UUID

data class RecordedClip(
    val file: File,
    val format: AudioClipFormat,
    val durationMs: Long,
)

interface AudioClipWriter {
    fun write(
        pcmData: ByteArray,
        outputDirectory: File,
        durationMs: Long,
        config: BirdAudioConfig = BirdAudioConfig.Default,
    ): RecordedClip
}

class DefaultAudioClipWriter(
    private val preferredFormat: AudioClipFormat = AudioClipFormat.WAV,
) : AudioClipWriter {

    override fun write(
        pcmData: ByteArray,
        outputDirectory: File,
        durationMs: Long,
        config: BirdAudioConfig,
    ): RecordedClip {
        val format = when (preferredFormat) {
            AudioClipFormat.FLAC -> if (FlacClipWriter.isAvailable) AudioClipFormat.FLAC else AudioClipFormat.WAV
            AudioClipFormat.WAV -> AudioClipFormat.WAV
        }
        val fileName = "bird_${UUID.randomUUID()}.${format.fileExtension}"
        val outFile = File(outputDirectory, fileName)
        when (format) {
            AudioClipFormat.WAV -> WavEncoder.writePcm16Le(pcmData, outFile, config)
            AudioClipFormat.FLAC -> FlacClipWriter.writePcm16Le(pcmData, outFile, config)
        }
        return RecordedClip(file = outFile, format = format, durationMs = durationMs)
    }
}

/** Placeholder for a future native FLAC encoder; keeps API stable for Sound ID uploads. */
internal object FlacClipWriter {
    const val isAvailable: Boolean = false

    fun writePcm16Le(pcmData: ByteArray, outputFile: File, config: BirdAudioConfig) {
        error("FLAC encoding is not bundled yet; use AudioClipFormat.WAV")
    }
}
