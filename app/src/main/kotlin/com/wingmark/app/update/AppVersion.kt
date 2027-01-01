package com.wingmark.app.update

/**
 * Сравнение видимых номеров версии: `1.0.3`, `v1.0.4`.
 * Суффиксы вроде `-debug` отбрасываются.
 */
object AppVersion {
    fun normalize(raw: String): String =
        raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()

    fun isNewer(
        candidate: String,
        current: String,
    ): Boolean = compare(candidate, current) > 0

    fun compare(
        left: String,
        right: String,
    ): Int {
        val leftParts = parts(left)
        val rightParts = parts(right)
        val size = maxOf(leftParts.size, rightParts.size)
        for (index in 0 until size) {
            val leftValue = leftParts.getOrElse(index) { 0 }
            val rightValue = rightParts.getOrElse(index) { 0 }
            if (leftValue != rightValue) {
                return leftValue.compareTo(rightValue)
            }
        }
        return 0
    }

    private fun parts(raw: String): List<Int> {
        val normalized = normalize(raw)
        if (normalized.isEmpty()) return listOf(0)
        return normalized.split('.').map { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }
}
