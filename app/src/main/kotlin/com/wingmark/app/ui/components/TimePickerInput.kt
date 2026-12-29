package com.wingmark.app.ui.components

internal fun sanitizeTimeDigits(raw: String): String = raw.filter { it.isDigit() }.take(2)

internal fun parseTimePart(
    text: String,
    range: IntRange,
): Int? {
    if (text.isEmpty()) return null
    val value = text.toIntOrNull() ?: return null
    return value.takeIf { it in range }
}

internal fun formatTimePart(value: Int): String = "%02d".format(value)
