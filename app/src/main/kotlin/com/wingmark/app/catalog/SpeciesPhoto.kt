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

    /** Автор и лицензия без источника: для строки рядом с маленьким кадром. */
    val attributionLine: String
        get() =
            buildString {
                if (author.isNotBlank()) append(author)
                if (license.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(license)
                }
            }

    fun hasOpenCredit(): Boolean = OpenPhotoLicense.isAllowed(license = license, author = author)
}

/** Короткий текст Wikipedia со ссылкой на статью. */
data class SpeciesWikiExtract(
    val text: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val language: String,
) {
    fun toArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead = text,
            sections = emptyList(),
            sourceTitle = sourceTitle,
            sourceUrl = sourceUrl,
            language = language,
        )
}

data class SpeciesWikiSection(
    val title: String,
    val body: String,
)

/** Развёрнутая справка для страницы птицы: разделы и источник. */
data class SpeciesReferenceArticle(
    val lead: String,
    val sections: List<SpeciesWikiSection>,
    val sourceTitle: String,
    val sourceUrl: String,
    val language: String,
    val sourceName: String = "Wikipedia",
)
