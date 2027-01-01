package com.wingmark.app.catalog

/** Одно фото вида с подписью автора и лицензии. */
data class SpeciesPhoto(
    val url: String,
    val author: String,
    val license: String,
    val sourceName: String,
    val sourceUrl: String? = null,
    val label: String = "",
    val width: Int = 0,
    val height: Int = 0,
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

    fun isNonLiveDepiction(): Boolean = BirdPhotoSubject.isNonLiveDepiction(label, author)

    fun isLiveBirdPhoto(): Boolean =
        hasOpenCredit() &&
            !isEggPhoto() &&
            !BirdPhotoSubject.isUnsuitable(label) &&
            !isNonLiveDepiction()

    fun isGalleryImage(): Boolean = hasOpenCredit() && !BirdPhotoSubject.isUnsuitable(label)

    fun isBirdPhoto(): Boolean = isLiveBirdPhoto()

    fun isCoverPhoto(): Boolean = isLiveBirdPhoto() && !BirdPhotoSubject.isWeakCover(label)

    fun coverScore(): Int = BirdPhotoSubject.coverScore(this)

    /** Крупный кадр для карточки и полного просмотра. */
    fun galleryUrl(): String = url

    /** Меньший файл для списка и мелких превью. */
    fun previewUrl(): String = SpeciesPhotoUrls.previewUrl(url)
}

/** Подмена URL на превью без повторного поиска источника. */
object SpeciesPhotoUrls {
    private val iNaturalistSize = Regex("/(original|large)\\.", RegexOption.IGNORE_CASE)
    private val commonsThumbWidth = Regex("/(\\d+)px-", RegexOption.IGNORE_CASE)

    fun previewUrl(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return trimmed
        if (trimmed.contains("inaturalist-open-data", ignoreCase = true)) {
            return trimmed.replace(iNaturalistSize, "/medium.")
        }
        if (trimmed.contains("wikimedia.org", ignoreCase = true)) {
            return commonsThumbWidth.replace(trimmed) { match ->
                val width = match.groupValues[1].toIntOrNull() ?: return@replace match.value
                if (width > COMMONS_PREVIEW_WIDTH) "/${COMMONS_PREVIEW_WIDTH}px-" else match.value
            }
        }
        return trimmed
    }

    /** Стандартная ширина превью Wikimedia; 480 px сервис отклоняет. */
    internal const val COMMONS_PREVIEW_WIDTH = 500
}

internal fun List<SpeciesPhoto>.withBirdPhotosFirst(): List<SpeciesPhoto> {
    val covers = filter { it.isCoverPhoto() }.sortedByDescending { it.coverScore() }
    val weakLive = filter { it.isLiveBirdPhoto() && !it.isCoverPhoto() }
    val nonLive = filter { it.isGalleryImage() && it.isNonLiveDepiction() && !it.isEggPhoto() }
    val eggs = filter { it.hasOpenCredit() && it.isEggPhoto() }
    return covers + weakLive + nonLive + eggs
}

internal fun List<SpeciesPhoto>.galleryForDisplay(): List<SpeciesPhoto> {
    val ordered = withBirdPhotosFirst()
    return if (ordered.any { it.isLiveBirdPhoto() || it.isNonLiveDepiction() }) ordered else emptyList()
}

internal fun List<SpeciesPhoto>.coverPhoto(): SpeciesPhoto? =
    filter { it.isCoverPhoto() }.maxByOrNull { it.coverScore() }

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
