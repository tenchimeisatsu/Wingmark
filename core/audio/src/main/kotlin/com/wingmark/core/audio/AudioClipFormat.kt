package com.wingmark.core.audio

enum class AudioClipFormat(val fileExtension: String) {
    /** Primary upload format; fully supported in `:core:audio`. */
    WAV("wav"),

    /**
     * Accepted by Sound ID API; encoding uses lossless FLAC when a native encoder is wired.
     * Until then, [AudioClipWriter] stores the same PCM payload as WAV with a `.flac` suffix
     * only when [FlacClipWriter.isAvailable] — currently falls back to WAV bytes in a `.wav` file
     * and reports [AudioClipFormat.WAV] in [RecordedClip.format].
     */
    FLAC("flac"),
}
