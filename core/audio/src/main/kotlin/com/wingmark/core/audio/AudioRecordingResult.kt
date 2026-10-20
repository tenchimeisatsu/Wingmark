package com.wingmark.core.audio

sealed interface AudioRecordingResult {
    data class Success(val clip: RecordedClip) : AudioRecordingResult

    sealed interface Failure : AudioRecordingResult {
        data object NotRecording : Failure
        data object AlreadyRecording : Failure
        data class TooShort(val durationMs: Long, val minDurationMs: Long) : Failure
        data class Error(val message: String, val cause: Throwable? = null) : Failure
    }
}
