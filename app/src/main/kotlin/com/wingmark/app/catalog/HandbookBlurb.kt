package com.wingmark.app.catalog

/**
 * Короткий текст каталога годится как справка, только если это не шаблон
 * из размера, места, окраски и клюва.
 */
fun handbookBlurb(descriptionShort: String): String? {
    val text = descriptionShort.trim()
    if (text.isEmpty()) return null
    return if (isCatalogTemplateDescription(text)) null else text
}

/** Все 820 коротких описаний каталога собраны по одному шаблону размера. */
fun isCatalogTemplateDescription(descriptionShort: String): Boolean {
    val text = descriptionShort.trim()
    if (text.isEmpty()) return false
    val sizeTemplate =
        text.contains("Птица размером") ||
            text.contains("Птица очень мелкая") ||
            text.contains("Птица крупная")
    val traitTemplate =
        text.contains("Держится:") ||
            text.contains("Клюв:") ||
            text.contains("Основная окраска")
    return sizeTemplate && traitTemplate
}
