package com.wingmark.app.catalog

/**
 * Короткий текст каталога годится как справка, только если это не шаблон
 * из размера, места, окраски и клюва.
 */
fun handbookBlurb(descriptionShort: String): String? {
    val text = descriptionShort.trim()
    if (text.isEmpty()) return null
    val template =
        text.contains("Птица размером") &&
            (text.contains("Держится:") || text.contains("Клюв:"))
    return if (template) null else text
}
