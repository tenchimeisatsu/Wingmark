package com.wingmark.app.catalog

/** Одно фото вида с подписью автора и лицензии. */
data class SpeciesPhoto(
    val url: String,
    val author: String,
    val license: String,
    val sourceName: String,
    val sourceUrl: String? = null,
) {
    val creditLine: String
        get() =
            buildString {
                if (author.isNotBlank()) append(author)
                if (license.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(license)
                }
                if (sourceName.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(sourceName)
                }
            }
}

/** Короткий текст Wikipedia со ссылкой на статью. */
data class SpeciesWikiExtract(
    val text: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val language: String,
)
