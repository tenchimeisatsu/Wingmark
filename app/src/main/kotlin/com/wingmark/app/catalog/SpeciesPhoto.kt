package com.wingmark.app.catalog

/** Одно фото вида с подписью автора и лицензии. */
data class SpeciesPhoto(
    val url: String,
    val author: String,
    val license: String,
    val sourceName: String,
    val sourceUrl: String? = null,
    val label: String = "",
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

    fun hasOpenCredit(): Boolean = OpenPhotoLicense.isAllowed(license = license, author = author)

    fun isEggPhoto(): Boolean = EggPhotoHint.matches(url, sourceUrl, label)

    fun isBirdPhoto(): Boolean = hasOpenCredit() && !isEggPhoto() && !BirdPhotoSubject.isUnsuitable(label)
}

internal fun List<SpeciesPhoto>.withBirdPhotosFirst(): List<SpeciesPhoto> {
    val birds = filter { it.isBirdPhoto() }
    val eggs = filter { it.hasOpenCredit() && it.isEggPhoto() }
    return birds + eggs
}

internal fun List<SpeciesPhoto>.galleryForDisplay(): List<SpeciesPhoto> {
    val ordered = withBirdPhotosFirst()
    return if (ordered.any { it.isBirdPhoto() }) ordered else emptyList()
}

internal fun List<SpeciesPhoto>.coverPhoto(): SpeciesPhoto? = firstOrNull { it.isBirdPhoto() }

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
