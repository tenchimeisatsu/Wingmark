package com.wingmark.app.catalog

import com.wingmark.core.model.Species

/** Ячейка факта на странице полевого определителя. */
data class SpeciesFact(
    val label: String,
    val value: String,
    val hint: String? = null,
)

/** Одна примета в блоке «Как узнать в поле». */
data class SpeciesFieldMark(
    val title: String,
    val detail: String? = null,
)

/** Содержимое страницы вида: только факты из каталога, признаков и справки. */
data class SpeciesIdentifierContent(
    val facts: List<SpeciesFact>,
    val fieldMarks: List<SpeciesFieldMark>,
    val song: String?,
)

/**
 * Собирает полевой определитель без выдуманных сведений.
 * Если факта нет, ячейка или блок не попадают в результат.
 */
object SpeciesIdentifierGuide {
    fun build(
        species: Species,
        traits: Map<String, Set<String>>,
        article: SpeciesReferenceArticle?,
    ): SpeciesIdentifierContent {
        val facts = facts(species, traits, article)
        val marks = fieldMarks(traits, article)
        val song = songText(article)
        return SpeciesIdentifierContent(
            facts = facts,
            fieldMarks = marks,
            song = song,
        )
    }

    internal fun facts(
        species: Species,
        traits: Map<String, Set<String>>,
        article: SpeciesReferenceArticle?,
    ): List<SpeciesFact> {
        val facts = ArrayList<SpeciesFact>(3)
        sizeFact(traits, article)?.let(facts::add)
        facts +=
            SpeciesFact(
                label = "Статус",
                value = SpeciesTraitLabels.breedingStatus(species),
            )
        SpeciesTraitLabels.beak(SpeciesTraitLabels.values(traits, SpeciesTraitLabels.BEAK_KEY))
            ?.let { beak ->
                facts += SpeciesFact(label = "Клюв", value = beak)
            }
        return facts
    }

    internal fun fieldMarks(
        traits: Map<String, Set<String>>,
        article: SpeciesReferenceArticle?,
    ): List<SpeciesFieldMark> {
        val marks = ArrayList<SpeciesFieldMark>()
        val appearance = appearanceMarks(article)
        marks += appearance
        if (appearance.isEmpty()) {
            catalogColorMark(traits)?.let(marks::add)
        }
        habitatMark(traits, article)?.let(marks::add)
        return marks
            .filterNot { mark ->
                isCatalogTemplateDescription(mark.title) ||
                    isCatalogTemplateDescription(mark.detail.orEmpty())
            }
            .take(MAX_MARKS)
    }

    internal fun songText(article: SpeciesReferenceArticle?): String? {
        val body = sectionBody(article, ::isSongTitle) ?: return null
        val sentences = splitSentences(body)
        val quoted = sentences.filter { it.contains('«') || it.contains('"') || it.contains('“') }
        val chosen =
            if (quoted.isNotEmpty()) {
                quoted.take(3)
            } else {
                sentences.take(3)
            }
        val text = chosen.joinToString(" ").trim()
        return text.takeIf { it.isNotBlank() }?.let { SpeciesFieldGuide.takeSentences(it, 3, 280) }
    }

    private fun sizeFact(
        traits: Map<String, Set<String>>,
        article: SpeciesReferenceArticle?,
    ): SpeciesFact? {
        val wikiText = wikiCorpus(article)
        val length = extractLengthCm(wikiText)
        val comparison = extractSizeComparison(wikiText)
        val catalogSize =
            SpeciesTraitLabels.size(SpeciesTraitLabels.values(traits, SpeciesTraitLabels.SIZE_KEY))
        return when {
            length != null ->
                SpeciesFact(
                    label = "Размер",
                    value = length,
                    hint = comparison,
                )
            comparison != null ->
                SpeciesFact(
                    label = "Размер",
                    value = comparison.replaceFirstChar { it.titlecase() },
                )
            catalogSize != null ->
                SpeciesFact(
                    label = "Размер",
                    value = catalogSize,
                )
            else -> null
        }
    }

    private fun appearanceMarks(article: SpeciesReferenceArticle?): List<SpeciesFieldMark> {
        val body = sectionBody(article, ::isAppearanceTitle) ?: return emptyList()
        val sentences =
            splitSentences(body).filterNot { sentence ->
                isGenericAppearance(sentence) ||
                    isSizeMeasurement(sentence) ||
                    isCatalogTemplateDescription(sentence)
            }
        if (sentences.isEmpty()) return emptyList()
        val distinctive = sentences.filter(::isDistinctiveAppearance)
        val pool = distinctive.ifEmpty { sentences }
        val marks = ArrayList<SpeciesFieldMark>()
        var index = 0
        while (index < pool.size && marks.size < MAX_APPEARANCE_MARKS) {
            val title = pool[index].trim().trimEnd('.')
            val next = pool.getOrNull(index + 1)
            val detail =
                next
                    ?.takeIf { candidate -> candidate.length <= SHORT_DETAIL }
                    ?.trim()
                    ?.trimEnd('.')
            marks += SpeciesFieldMark(title = title, detail = detail)
            index += if (detail != null) 2 else 1
        }
        return marks
    }

    private fun habitatMark(
        traits: Map<String, Set<String>>,
        article: SpeciesReferenceArticle?,
    ): SpeciesFieldMark? {
        val catalogHabitat =
            SpeciesTraitLabels.habitat(SpeciesTraitLabels.values(traits, SpeciesTraitLabels.HABITAT_KEY))
        val wikiHabitat =
            sectionBody(article, ::isHabitatTitle)
                ?.let { splitSentences(it).firstOrNull() }
                ?.takeUnless(::isCatalogTemplateDescription)
                ?.let { SpeciesFieldGuide.takeSentences(it, 2, 180) }
                ?.takeIf { it.isNotBlank() }
        return when {
            catalogHabitat != null && wikiHabitat != null ->
                SpeciesFieldMark(title = catalogHabitat, detail = wikiHabitat)
            catalogHabitat != null ->
                SpeciesFieldMark(title = catalogHabitat)
            wikiHabitat != null ->
                SpeciesFieldMark(title = wikiHabitat)
            else -> null
        }
    }

    private fun catalogColorMark(traits: Map<String, Set<String>>): SpeciesFieldMark? {
        val colors =
            SpeciesTraitLabels.colors(SpeciesTraitLabels.values(traits, SpeciesTraitLabels.COLOR_KEY))
                ?: return null
        return SpeciesFieldMark(title = colors, detail = "Основная окраска")
    }

    private fun wikiCorpus(article: SpeciesReferenceArticle?): String {
        if (article == null) return ""
        return buildString {
            append(article.lead)
            article.sections.forEach { section ->
                append(' ')
                append(section.body)
            }
        }
    }

    private fun sectionBody(
        article: SpeciesReferenceArticle?,
        titleMatch: (String) -> Boolean,
    ): String? {
        if (article == null) return null
        val matched =
            article.sections
                .filter { titleMatch(it.title) }
                .joinToString(" ") { it.body }
                .trim()
        return matched.takeIf { it.isNotEmpty() }
    }

    private fun isAppearanceTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("как выглядит") ||
            key.contains("внешн") ||
            key.contains("описан") ||
            key.contains("description") ||
            key.contains("appearance") ||
            key.contains("identification")
    }

    private fun isSongTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("пени") ||
            key.contains("голос") ||
            key.contains("voice") ||
            key.contains("song") ||
            key.contains("vocal")
    }

    private fun isHabitatTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("мест") ||
            key.contains("habitat") ||
            key.contains("среда")
    }

    internal fun extractLengthCm(text: String): String? {
        if (text.isBlank()) return null
        LENGTH_RANGE.find(text)?.let { match ->
            return "${normalizeNumber(match.groupValues[1])}–${normalizeNumber(match.groupValues[2])} см"
        }
        LENGTH_SINGLE.find(text)?.let { match ->
            return "${normalizeNumber(match.groupValues[1])} см"
        }
        LENGTH_EN_RANGE.find(text)?.let { match ->
            return "${normalizeNumber(match.groupValues[1])}–${normalizeNumber(match.groupValues[2])} см"
        }
        return null
    }

    internal fun extractSizeComparison(text: String): String? {
        if (text.isBlank()) return null
        val lower = text.lowercase()
        SIZE_COMPARISONS.forEach { (needle, label) ->
            if (lower.contains(needle)) return label
        }
        return null
    }

    internal fun splitSentences(text: String): List<String> =
        text
            .replace(Regex("\\s+"), " ")
            .trim()
            .split(SENTENCE)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun isGenericAppearance(sentence: String): Boolean {
        val key = sentence.lowercase()
        return GENERIC_APPEARANCE.any { key.contains(it) } && sentence.length < 48
    }

    private fun isSizeMeasurement(sentence: String): Boolean {
        val key = sentence.lowercase()
        return (key.contains("длина") || key.contains("length") || key.contains("масса") || key.contains("размах")) &&
            (key.contains("см") || key.contains("cm") || key.contains("г"))
    }

    private fun isDistinctiveAppearance(sentence: String): Boolean {
        val key = sentence.lowercase()
        return DISTINCTIVE_MARKS.any { key.contains(it) }
    }

    private fun normalizeNumber(raw: String): String = raw.replace(',', '.').trimEnd('.')

    private val SENTENCE = Regex("(?<=[.!?…])\\s+")
    private val LENGTH_RANGE =
        Regex(
            """(?:длин[аыеу]|length(?:\s+is)?)\s*(?:тела\s*)?(\d+(?:[.,]\d+)?)\s*[–—-]\s*(\d+(?:[.,]\d+)?)\s*(?:см|cm)""",
            RegexOption.IGNORE_CASE,
        )
    private val LENGTH_SINGLE =
        Regex(
            """(?:длин[аыеу]|length(?:\s+is)?)\s*(?:тела\s*)?(\d+(?:[.,]\d+)?)\s*(?:см|cm)""",
            RegexOption.IGNORE_CASE,
        )
    private val LENGTH_EN_RANGE =
        Regex(
            """(\d+(?:[.,]\d+)?)\s*[–—-]\s*(\d+(?:[.,]\d+)?)\s*cm""",
            RegexOption.IGNORE_CASE,
        )

    private val SIZE_COMPARISONS =
        listOf(
            "мельче воробья" to "мельче воробья",
            "меньше воробья" to "мельче воробья",
            "с воробья" to "с воробья",
            "размером с воробья" to "с воробья",
            "с дрозда" to "с дрозда",
            "с скворца" to "с дрозда",
            "со скворца" to "с дрозда",
            "с ворону" to "с ворону",
            "с вороны" to "с ворону",
            "с гуся" to "с гуся",
            "крупнее гуся" to "крупнее гуся",
            "sparrow-sized" to "с воробья",
            "size of a sparrow" to "с воробья",
        )

    private val GENERIC_APPEARANCE =
        listOf(
            "подвижн",
            "вертляв",
            "небольшая птица",
            "некрупная птица",
        )

    private val DISTINCTIVE_MARKS =
        listOf(
            "шапоч",
            "галстук",
            "брюшк",
            "груд",
            "щёк",
            "щек",
            "полос",
            "пятн",
            "хохол",
            "зеркал",
            "бров",
            "ошейник",
            "спин",
            "горл",
            "голов",
            "крыл",
            "хвост",
            "клюв",
            "оперен",
            "окраск",
            "брюх",
        )

    private const val MAX_APPEARANCE_MARKS = 3
    private const val MAX_MARKS = 4
    private const val SHORT_DETAIL = 28
}
