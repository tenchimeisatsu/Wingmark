package com.wingmark.app.catalog

/**
 * Короткий текст каталога годится как справка, только если это не шаблон
 * из размера, места, окраски и клюва.
 */
fun handbookBlurb(descriptionShort: String): String? {
    val text = descriptionShort.trim()
    if (text.isEmpty()) return null
    return if (isCatalogTemplateBlurb(text)) null else text
}

/**
 * В каталоге все description_short собраны одним шаблоном.
 * Размер пишут по-разному: «размером с …», «очень мелкая», «крупная, с орла».
 */
internal fun isCatalogTemplateBlurb(text: String): Boolean {
    val hasHabitat = text.contains("Держится:")
    val hasCatalogSize =
        text.contains("Птица размером") ||
            text.contains("Птица очень мелкая") ||
            text.contains("Птица крупная")
    val hasCatalogTrait = text.contains("Основная окраска") || text.contains("Клюв:")
    return hasHabitat && hasCatalogSize && hasCatalogTrait
}
