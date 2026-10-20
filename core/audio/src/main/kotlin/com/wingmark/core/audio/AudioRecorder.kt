package com.wingmark.core.audio

import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Captures microphone PCM via [AudioRecord], keeps a rolling window up to [BirdAudioConfig.maxDurationMs],
 * and on stop writes a WAV clip (FLAC when [FlacClipWriter.isAvailable]) if duration ≥
 * [BirdAudioConfig.minDurationMs].
 */
class AudioRecorder(
    private val config: BirdAudioConfig = BirdAudioConfig.Default,
    private val clipWriter: AudioClipWriter = DefaultAudioClipWriter(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val recording = AtomicBoolean(false)
    private var audioRecord: AudioRecord? = null
    private var captureJob: Job? = null
    private var pcmBuffer = ByteArrayOutputStream()
    private var recordingStartedAtMs: Long = 0L

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _level = MutableStateFlow(0f)
    /** Normalized RMS level in [0, 1] for waveform UI (step 2.2). */
    val level: StateFlow<Float> = _level.asStateFlow()

    val isRecording: Boolean
        get() = recording.get()

    fun start(outputDirectory: File): AudioRecorderStartResult {
        if (recording.get()) {
            return AudioRecorderStartResult.Failed(AudioRecordingResult.Failure.AlreadyRecording)
        }
        pcmBuffer = ByteArrayOutputStream()
        recordingStartedAtMs = System.currentTimeMillis()
        _durationMs.value = 0L
        _level.value = 0f

        val minBufferSize = AudioRecord.getMinBufferSize(
            config.sampleRateHz,
            config.channelConfig,
            config.encoding,
        )
        if (minBufferSize == AudioRecord.ERROR || minBufferSize == AudioRecord.ERROR_BAD_VALUE) {
            return AudioRecorderStartResult.Failed(
                AudioRecordingResult.Failure.Error("Invalid AudioRecord buffer size: $minBufferSize"),
            )
        }
        val bufferSize = minBufferSize * 4

        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            config.sampleRateHz,
            config.channelConfig,
            config.encoding,
            bufferSize,
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return AudioRecorderStartResult.Failed(
                AudioRecordingResult.Failure.Error("AudioRecord failed to initialize"),
            )
        }

        outputDirectory.mkdirs()
        audioRecord = record
        recording.set(true)

        captureJob = scope.launch {
            val readBuffer = ByteArray(bufferSize)
            record.startRecording()
            try {
                while (isActive && recording.get()) {
                    val read = record.read(readBuffer, 0, readBuffer.size)
                    if (read > 0) {
                        appendPcm(readBuffer, read)
                        _level.value = rmsLevel(readBuffer, read)
                        _durationMs.value = currentDurationMs()
                        if (_durationMs.value >= config.maxDurationMs) {
                            recording.set(false)
                        }
                    }
                }
            } finally {
                try {
                    record.stop()
                } catch (_: IllegalStateException) {
                }
                record.release()
                if (audioRecord === record) {
                    audioRecord = null
                }
            }
        }
        return AudioRecorderStartResult.Started
    }

    /**
     * Stops capture and writes a clip under [outputDirectory].
     * @return [AudioRecordingResult.Success] with file path, or failure if clip is too short.
     */
    fun stop(outputDirectory: File): AudioRecordingResult {
        if (!recording.get() && pcmBuffer.size() == 0) {
            return AudioRecordingResult.Failure.NotRecording
        }
        recording.set(false)
        waitForCaptureJob()
        return finalizeClip(outputDirectory)
    }

    fun cancel() {
        recording.set(false)
        captureJob?.cancel()
        captureJob = null
        audioRecord?.release()
        audioRecord = null
        pcmBuffer = ByteArrayOutputStream()
        recordingStartedAtMs = 0L
        _durationMs.value = 0L
        _level.value = 0f
    }

    fun release() {
        cancel()
        scope.cancel()
    }

    private fun waitForCaptureJob() {
        var attempts = 0
        while (captureJob?.isActive == true && attempts < 200) {
            Thread.sleep(10)
            attempts++
        }
    }

    private fun finalizeClip(outputDirectory: File): AudioRecordingResult {
        val durationMs = currentDurationMs()
        val pcm = pcmBuffer.toByteArray()
        pcmBuffer = ByteArrayOutputStream()
        recordingStartedAtMs = 0L

        if (!RecordingDurationValidator.isLongEnough(durationMs, config)) {
            return AudioRecordingResult.Failure.TooShort(
                durationMs = durationMs,
                minDurationMs = config.minDurationMs,
            )
        }

        val maxBytes = RecordingDurationValidator.pcmByteCountForDuration(config.maxDurationMs, config)
        val trimmed = if (pcm.size > maxBytes) pcm.copyOfRange(pcm.size - maxBytes, pcm.size) else pcm
        val effectiveDuration = RecordingDurationValidator.clampDurationMs(durationMs, config)

        return try {
            val clip = clipWriter.write(trimmed, outputDirectory, effectiveDuration, config)
            AudioRecordingResult.Success(clip)
        } catch (e: Exception) {
            AudioRecordingResult.Failure.Error(e.message ?: "Failed to write audio clip", e)
        }
    }

    private fun appendPcm(readBuffer: ByteArray, read: Int) {
        pcmBuffer.write(readBuffer, 0, read)
        val maxBytes = RecordingDurationValidator.pcmByteCountForDuration(config.maxDurationMs, config)
        if (pcmBuffer.size() > maxBytes) {
            val all = pcmBuffer.toByteArray()
            pcmBuffer.reset()
            pcmBuffer.write(all, all.size - maxBytes, maxBytes)
        }
    }

    private fun currentDurationMs(): Long {
        if (recordingStartedAtMs == 0L) return 0L
        return (System.currentTimeMillis() - recordingStartedAtMs).coerceAtMost(config.maxDurationMs)
    }

    private fun rmsLevel(buffer: ByteArray, readBytes: Int): Float {
        if (readBytes < 2) return 0f
        var sum = 0.0
        var samples = 0
        var i = 0
        while (i + 1 < readBytes) {
            val sample = (buffer[i].toInt() and 0xFF) or (buffer[i + 1].toInt() shl 8)
            val signed = sample.toShort().toInt()
            sum += signed * signed.toDouble()
            samples++
            i += 2
        }
        if (samples == 0) return 0f
        val rms = sqrt(sum / samples)
        return (rms / Short.MAX_VALUE).toFloat().coerceIn(0f, 1f)
    }
}

sealed interface AudioRecorderStartResult {
    data object Started : AudioRecorderStartResult
    data class Failed(val reason: AudioRecordingResult.Failure) : AudioRecorderStartResult
}
