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

/**
 * В каталоге все description_short собраны одним шаблоном.
 * Размер пишут по-разному: «размером с …», «очень мелкая», «крупная, с орла».
 */
internal fun isCatalogTemplateBlurb(text: String): Boolean = isCatalogTemplateDescription(text)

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
