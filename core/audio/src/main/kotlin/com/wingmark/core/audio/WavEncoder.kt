package com.wingmark.core.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavEncoder {
    fun writePcm16Le(
        pcmData: ByteArray,
        outputFile: File,
        config: BirdAudioConfig = BirdAudioConfig.Default,
    ) {
        outputFile.parentFile?.mkdirs()
        RandomAccessFile(outputFile, "rw").use { raf ->
            val header = buildHeader(
                pcmByteLength = pcmData.size,
                config = config,
            )
            raf.write(header)
            raf.write(pcmData)
        }
    }

    internal fun buildHeader(
        pcmByteLength: Int,
        config: BirdAudioConfig,
    ): ByteArray {
        val blockAlign = (config.channelCount * config.bytesPerSample).toShort()
        val byteRate = config.sampleRateHz * config.channelCount * config.bytesPerSample
        val buffer = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + pcmByteLength)
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(config.channelCount.toShort())
        buffer.putInt(config.sampleRateHz)
        buffer.putInt(byteRate)
        buffer.putShort(blockAlign)
        buffer.putShort((config.bytesPerSample * 8).toShort())
        buffer.put("data".toByteArray())
        buffer.putInt(pcmByteLength)
        return buffer.array()
    }
}
