package com.wingmark.app.catalog

/** Скользящая скорость скачивания: байты за последние замеры. */
class DownloadSpeedMeter(
    private val windowMs: Long = 1_500L,
) {
    private var windowStartedAtMs: Long = 0L
    private var windowBytes: Long = 0L
    private var lastBytesPerSecond: Double = 0.0
    private var lastTotalBytes: Long = 0L

    @Synchronized
    fun add(bytes: Long): Double {
        if (bytes <= 0L) return lastBytesPerSecond
        val now = System.currentTimeMillis()
        if (windowStartedAtMs == 0L) {
            windowStartedAtMs = now
        }
        windowBytes += bytes
        val elapsed = (now - windowStartedAtMs).coerceAtLeast(1L)
        if (elapsed >= windowMs) {
            lastBytesPerSecond = windowBytes * 1000.0 / elapsed
            windowStartedAtMs = now
            windowBytes = 0L
        } else if (lastBytesPerSecond == 0.0) {
            lastBytesPerSecond = windowBytes * 1000.0 / elapsed
        }
        return lastBytesPerSecond
    }

    /** Для накопительного счётчика ZIP: на вход приходит уже скачанный объём. */
    @Synchronized
    fun onTotal(totalBytes: Long): Double {
        val delta = (totalBytes - lastTotalBytes).coerceAtLeast(0L)
        lastTotalBytes = totalBytes
        return add(delta)
    }

    fun label(bytesPerSecond: Double = lastBytesPerSecond): String {
        if (bytesPerSecond <= 0.0) return ""
        val mb = bytesPerSecond / (1024.0 * 1024.0)
        return if (mb >= 0.1) {
            String.format("%.1f МБ/с", mb).replace('.', ',')
        } else {
            val kb = (bytesPerSecond / 1024.0).coerceAtLeast(1.0)
            "${kb.toInt()} КБ/с"
        }
    }
}
