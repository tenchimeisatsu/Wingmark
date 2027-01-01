package com.wingmark.app.catalog

/** Короткий рассказ о виде из русской Wikipedia. */
data class SpeciesReadingChapter(
    val title: String,
    val body: String,
)

/** Врезка и главы для блока «О виде». */
data class SpeciesReading(
    val lead: String,
    val chapters: List<SpeciesReadingChapter>,
    val sourceTitle: String,
    val sourceUrl: String,
)

/** Полевая справка из Wikipedia: больше полезного текста, без простыни. */
object SpeciesFieldGuide {
    fun shorten(article: SpeciesReferenceArticle): SpeciesReferenceArticle {
        val sections =
            article.sections
                .mapNotNull { section ->
                    val title = mapTitle(section.title) ?: return@mapNotNull null
                    val sentenceLimit = if (title == "Пение") 4 else 6
                    val charLimit = if (title == "Пение") 420 else 720
                    val body = takeSentences(section.body, sentenceLimit, charLimit)
                    if (body.isBlank()) null else SpeciesWikiSection(title, body)
                }
                .distinctBy { it.title }
                .take(7)
        return article.copy(
            lead = takeSentences(article.lead, 6, 900),
            sections = sections,
        )
    }

    /**
     * Собирает рассказ для страницы вида.
     * Берёт только русскую статью: введение и главы без внешности и пения.
     */
    fun reading(article: SpeciesReferenceArticle?): SpeciesReading? {
        val russian = article?.takeIf { it.language.equals("ru", ignoreCase = true) } ?: return null
        val lead = readingLead(russian.lead)
        val chapters = readingChapters(russian)
        if (lead.isBlank() && chapters.isEmpty()) return null
        return SpeciesReading(
            lead = lead,
            chapters = chapters,
            sourceTitle = russian.sourceTitle,
            sourceUrl = russian.sourceUrl,
        )
    }

    fun sourceLine(article: SpeciesReferenceArticle): String {
        val title = article.sourceTitle.trim()
        return if (title.isNotEmpty() && !title.equals("Wikipedia", ignoreCase = true)) {
            "Текст сокращён · русская Wikipedia, статья «$title» · CC BY-SA 4.0"
        } else {
            "Текст сокращён · Wikipedia · CC BY-SA 4.0"
        }
    }

    const val LICENSE_URL = "https://creativecommons.org/licenses/by-sa/4.0/"

    internal fun takeSentences(
        text: String,
        maxSentences: Int,
        maxChars: Int,
    ): String {
        val cleaned = cleanWikiText(text)
        if (cleaned.isEmpty()) return ""
        val parts = splitSentences(cleaned)
        val taken = StringBuilder()
        var count = 0
        for (part in parts) {
            if (count >= maxSentences) break
            val next = if (taken.isEmpty()) part else "${taken} $part"
            if (next.length > maxChars && taken.isNotEmpty()) break
            taken.clear()
            taken.append(next)
            count++
            if (taken.length >= maxChars) break
        }
        val result =
            taken.toString().ifBlank {
                val cut = cleaned.take(maxChars)
                val lastStop = cut.indexOfLast { it == '.' || it == '!' || it == '?' }
                if (lastStop > 40) cut.take(lastStop + 1) else cut.trim()
            }
        return result.trim()
    }

    internal fun cleanWikiText(text: String): String =
        text
            .replace(COMBINING_MARKS, "")
            .replace(CITATION, "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun readingLead(lead: String): String {
        val sentences = splitSentences(lead)
        if (sentences.isEmpty()) return ""
        val usable =
            if (sentences.size >= 3 && isTaxonomicOpening(sentences.first())) {
                sentences.drop(1)
            } else {
                sentences
            }
        return takeSentences(usable.joinToString(" "), 3, 360)
    }

    private fun readingChapters(article: SpeciesReferenceArticle): List<SpeciesReadingChapter> {
        val sections =
            article.sections.map { section ->
                SpeciesWikiSection(section.title.trim(), cleanWikiText(section.body))
            }
        val habitat = sections.firstOrNull { isHabitatTitle(it.title) && it.body.isNotBlank() }
        val range = sections.firstOrNull { isRangeTitle(it.title) && it.body.isNotBlank() }
        val diet = sections.firstOrNull { isDietTitle(it.title) && it.body.isNotBlank() }
        val breeding = sections.firstOrNull { isBreedingTitle(it.title) && it.body.isNotBlank() }
        val behavior = sections.firstOrNull { isBehaviorTitle(it.title) && it.body.isNotBlank() }
        val humanSentences =
            humanSentences(
                article.lead,
                habitat?.body,
                diet?.body,
                range?.body,
            )
        val chapters = ArrayList<SpeciesReadingChapter>(5)
        if (habitat != null) {
            habitatBody(habitat.body, humanSentences)?.let { body ->
                chapters += SpeciesReadingChapter("Где живёт", body)
            }
        } else if (range != null) {
            takeSentences(range.body, 3, 320).takeIf { it.isNotBlank() }?.let { body ->
                chapters += SpeciesReadingChapter("Где встречается", body)
            }
        }
        diet?.let { section ->
            dietBody(section.body)?.let { body ->
                chapters += SpeciesReadingChapter("Чем кормится", body)
            }
        }
        breeding?.let { section ->
            nestBody(section.body)?.let { body ->
                chapters += SpeciesReadingChapter("Гнездо и птенцы", body)
            }
        }
        if (humanSentences.isNotEmpty()) {
            takeSentences(humanSentences.joinToString(" "), 3, 280).takeIf { it.isNotBlank() }?.let { body ->
                chapters += SpeciesReadingChapter("Рядом с человеком", body)
            }
        }
        behavior?.let { section ->
            takeSentences(section.body, 3, 320).takeIf { it.isNotBlank() }?.let { body ->
                chapters += SpeciesReadingChapter("Повадки", body)
            }
        }
        return chapters
    }

    private fun habitatBody(
        body: String,
        humanSentences: List<String>,
    ): String? {
        val human = humanSentences.map { it.lowercase() }.toSet()
        val kept =
            splitSentences(body).filterNot { sentence ->
                sentence.lowercase() in human
            }
        val source = kept.ifEmpty { splitSentences(body) }
        return takeSentences(source.joinToString(" "), 3, 320).takeIf { it.isNotBlank() }
    }

    private fun dietBody(body: String): String? {
        val sentences = splitSentences(body)
        if (sentences.isEmpty()) return null
        val head = sentences.take(2)
        val extra =
            sentences.drop(2).firstOrNull { sentence ->
                val key = sentence.lowercase()
                WINTER_DIET.any { key.contains(it) }
            }
        val chosen = if (extra != null) head + extra else sentences.take(3)
        return takeSentences(chosen.joinToString(" "), 3, 320).takeIf { it.isNotBlank() }
    }

    private fun nestBody(body: String): String? {
        val sentences = splitSentences(body)
        if (sentences.isEmpty()) return null
        val preferred = sentences.filter { sentence -> NEST_CUES.any { sentence.lowercase().contains(it) } }
        val chosen = if (preferred.size >= 2) preferred.take(3) else sentences.take(3)
        return takeSentences(chosen.joinToString(" "), 3, 320).takeIf { it.isNotBlank() }
    }

    private fun humanSentences(vararg texts: String?): List<String> {
        val seen = LinkedHashSet<String>()
        texts.filterNotNull().forEach { text ->
            splitSentences(text).forEach { sentence ->
                val key = sentence.lowercase()
                if (HUMAN_CUES.any { key.contains(it) } && seen.none { it.equals(sentence, ignoreCase = true) }) {
                    seen += sentence
                }
            }
        }
        return seen.toList()
    }

    private fun splitSentences(text: String): List<String> {
        var protected = cleanWikiText(text)
        ABBREVIATIONS.forEach { abbreviation ->
            protected = protected.replace(abbreviation, abbreviation.replace(".", ABBR_DOT))
        }
        return protected
            .split(SENTENCE)
            .map { it.replace(ABBR_DOT, ".").trim() }
            .filter { it.isNotEmpty() }
    }

    private fun isTaxonomicOpening(sentence: String): Boolean {
        val key = sentence.lowercase()
        return key.contains("лат.") || key.contains("лат ")
    }

    private fun mapTitle(title: String): String? {
        val key = title.lowercase()
        return when {
            key.contains("описан") || key.contains("description") || key.contains("внешн") -> "Как выглядит"
            key.contains("ареал") || key.contains("распростран") ||
                key.contains("distribution") || key.contains("range") -> "Где встречается"
            key.contains("поведен") || key.contains("образ жизни") ||
                key.contains("behavior") || key.contains("behaviour") -> "Повадки"
            key.contains("голос") || key.contains("пени") || key.contains("вокализ") ||
                key.contains("voice") || key.contains("song") || key.contains("vocal") -> "Пение"
            key.contains("местооб") || key.contains("среда") || key.contains("habitat") -> "Места"
            key.contains("сезон") || key.contains("миграц") || key.contains("размнож") ||
                key.contains("breeding") || key.contains("nest") -> "Когда бывает"
            key.contains("питан") || key.contains("пища") || key.contains("diet") ||
                key.contains("food") -> "Чем кормится"
            else -> null
        }
    }

    private fun isHabitatTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("местооб") ||
            key.contains("обитан") ||
            key.contains("среда") ||
            key.contains("habitat")
    }

    private fun isRangeTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("ареал") ||
            key.contains("распростран") ||
            key.contains("distribution") ||
            key.contains("range")
    }

    private fun isDietTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("питан") || key.contains("пища") || key.contains("diet") || key.contains("food")
    }

    private fun isBreedingTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("размнож") || key.contains("гнезд") || key.contains("breeding") || key.contains("nest")
    }

    private fun isBehaviorTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("поведен") ||
            key.contains("активност") ||
            key.contains("образ жизни") ||
            key.contains("behavior") ||
            key.contains("behaviour")
    }

    private val SENTENCE = Regex("(?<=[.!?…])\\s+")
    private val COMBINING_MARKS = Regex("\\p{M}+")
    private val CITATION = Regex("""\[[^\]]{1,24}]""")
    private const val ABBR_DOT = "\u0000"
    private val ABBREVIATIONS =
        listOf(
            "лат.",
            "т. п.",
            "т. д.",
            "т. е.",
            "см.",
            "г.",
            "др.",
            "рис.",
        )
    private val HUMAN_CUES =
        listOf(
            "город",
            "пригород",
            "садах",
            "сады",
            "парк",
            "кормуш",
            "населён",
            "населен",
            "подкорм",
            "антропоген",
        )
    private val NEST_CUES =
        listOf(
            "гнезд",
            "дупл",
            "нор",
            "яйц",
            "кладк",
            "птенц",
            "насиж",
        )
    private val WINTER_DIET =
        listOf(
            "зимой",
            "осень",
            "семен",
            "кормуш",
            "ягод",
            "плод",
        )
}
