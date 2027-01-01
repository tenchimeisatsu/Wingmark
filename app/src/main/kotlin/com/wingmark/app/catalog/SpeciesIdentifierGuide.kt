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
        sizeFact(article)?.let(facts::add)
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
                    isCatalogTemplateDescription(mark.detail.orEmpty()) ||
                    isSizeRelated(mark.title)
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

    private fun sizeFact(article: SpeciesReferenceArticle?): SpeciesFact? {
        val appearanceText = appearanceCorpus(article)
        val length = extractLengthCm(appearanceText)
        val comparison = extractSizeComparison(appearanceText)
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
            else -> null
        }
    }

    private fun appearanceCorpus(article: SpeciesReferenceArticle?): String {
        if (article == null) return ""
        val appearance = sectionBody(article, ::isAppearanceTitle).orEmpty()
        return appearance.ifBlank { article.lead }
    }

    private fun appearanceMarks(article: SpeciesReferenceArticle?): List<SpeciesFieldMark> {
        val body =
            sectionBody(article, ::isAppearanceTitle)
                ?: article?.lead?.takeIf { it.isNotBlank() }
                ?: return emptyList()
        val sentences =
            splitSentences(body).filterNot { sentence ->
                isGenericAppearance(sentence) ||
                    isSizeRelated(sentence) ||
                    isCatalogTemplateDescription(sentence)
            }
        if (sentences.isEmpty()) return emptyList()
        val extracted = ArrayList<Pair<Int, SpeciesFieldMark>>()
        var index = 0
        while (index < sentences.size) {
            val parsed = shortAppearanceMark(sentences[index], sentences.getOrNull(index + 1))
            if (parsed != null) {
                extracted += parsed.priority to parsed.mark
                index += if (parsed.consumedNext) 2 else 1
            } else {
                index++
            }
        }
        return extracted
            .sortedBy { it.first }
            .map { it.second }
            .distinctBy { it.title }
            .take(MAX_APPEARANCE_MARKS)
    }

    private fun habitatMark(
        traits: Map<String, Set<String>>,
        article: SpeciesReferenceArticle?,
    ): SpeciesFieldMark? {
        val catalogHabitat =
            SpeciesTraitLabels.habitat(SpeciesTraitLabels.values(traits, SpeciesTraitLabels.HABITAT_KEY))
                ?.let(::compactHabitatTitle)
        val wikiHabitat =
            sectionBody(article, ::isHabitatTitle)
                ?.let { splitSentences(it).firstOrNull() }
                ?.takeUnless(::isCatalogTemplateDescription)
                ?.let(::shortHabitatDetail)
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

    private data class ParsedAppearanceMark(
        val mark: SpeciesFieldMark,
        val priority: Int,
        val consumedNext: Boolean,
    )

    private fun shortAppearanceMark(
        sentence: String,
        next: String?,
    ): ParsedAppearanceMark? {
        val key = sentence.lowercase()
        val feature = FEATURES.firstOrNull { cue -> cue.needles.any { key.contains(it) } } ?: return null
        val title = featureTitle(feature, key) ?: return null
        if (title.length > MAX_TITLE) return null
        val detailParts = ArrayList<String>()
        featureDetail(sentence, feature)?.let(detailParts::add)
        var consumedNext = false
        val follow = next?.trim()?.trimEnd('.')
        if (!follow.isNullOrBlank() &&
            follow.length <= SHORT_DETAIL &&
            !isSizeRelated(follow) &&
            FEATURES.none { cue -> cue.needles.any { follow.lowercase().contains(it) } && cue.noun != feature.noun }
        ) {
            detailParts += follow.replaceFirstChar { it.lowercase() }
            consumedNext = true
        } else if (!follow.isNullOrBlank() &&
            follow.length <= SHORT_DETAIL &&
            follow.lowercase().let { text -> text.contains("щёк") || text.contains("щек") }
        ) {
            detailParts += follow.replaceFirstChar { it.lowercase() }
            consumedNext = true
        }
        val detail =
            detailParts
                .joinToString(", ")
                .trim()
                .takeIf { it.isNotBlank() }
                ?.replaceFirstChar { it.titlecase() }
        return ParsedAppearanceMark(
            mark = SpeciesFieldMark(title = title, detail = detail),
            priority = feature.priority,
            consumedNext = consumedNext,
        )
    }

    private fun featureTitle(
        feature: FeatureCue,
        sentenceKey: String,
    ): String? {
        val color = colorNearFeature(sentenceKey, feature)
        val adjective = color?.let { agreeColor(it, feature.gender) }
        val extra =
            if (feature.noun == "галстук") {
                when {
                    sentenceKey.contains("брюшк") -> "брюшко и галстук"
                    sentenceKey.contains("груд") -> "грудь и галстук"
                    else -> "галстук"
                }
            } else {
                feature.noun
            }
        val title =
            if (adjective != null && feature.noun != "галстук") {
                "$adjective ${feature.noun}"
            } else if (adjective != null && extra != "галстук") {
                val extraGender = if (extra.startsWith("брюшко")) Gender.NEUTER else Gender.FEMININE
                "${agreeColor(color!!, extraGender)} $extra"
            } else {
                extra.replaceFirstChar { it.titlecase() }
            }
        return title.replaceFirstChar { it.titlecase() }
    }

    private fun featureDetail(
        sentence: String,
        feature: FeatureCue,
    ): String? {
        val dash = sentence.split(Regex("\\s+[—–-]\\s+"), limit = 2)
        if (dash.size == 2 && dash[1].length in 8..MAX_DETAIL) {
            return dash[1].trim().trimEnd('.')
        }
        val key = sentence.lowercase()
        val color = colorNearFeature(key, feature)
        val cutAt =
            listOfNotNull(
                feature.needles.mapNotNull { needle -> key.indexOf(needle).takeIf { it >= 0 } }.minOrNull(),
                color?.let { colorIndex(key, it) },
            ).maxOrNull() ?: return null
        val after = sentence.substring(cutAt).substringAfter(' ', missingDelimiterValue = "").trim()
        val cleaned =
            after
                .replace(Regex("^(или\\s+)?${Regex.escape(feature.noun)}\\s*,?\\s*", RegexOption.IGNORE_CASE), "")
                .replace(Regex("^(чёрн|черн|бел|жёлт|желт|зелён|зелен|сер|бур|красн|син|голуб)\\w*\\s*", RegexOption.IGNORE_CASE), "")
                .trim()
                .trimEnd('.')
        return cleaned.takeIf { it.length in 8..MAX_DETAIL }
    }

    private fun compactHabitatTitle(label: String): String =
        label
            .split(", ")
            .mapIndexed { index, part ->
                if (index == 0) part else part.replaceFirstChar { it.lowercase() }
            }
            .joinToString(", ")

    private fun shortHabitatDetail(sentence: String): String? {
        val key = sentence.lowercase()
        val start =
            listOf("открыт", "опушк", "парк", "сад", "город")
                .mapNotNull { needle -> key.indexOf(needle).takeIf { it >= 0 } }
                .minOrNull()
        val slice =
            if (start != null) {
                sentence.substring(start)
            } else {
                sentence
            }
        return SpeciesFieldGuide.takeSentences(slice, 1, MAX_DETAIL).takeIf { it.isNotBlank() }
    }

    private fun colorNearFeature(
        sentenceKey: String,
        feature: FeatureCue,
    ): ColorCue? {
        val featureAt =
            feature.needles.mapNotNull { needle -> sentenceKey.indexOf(needle).takeIf { it >= 0 } }.minOrNull()
                ?: return null
        return COLORS
            .mapNotNull { color ->
                val index = colorIndex(sentenceKey, color) ?: return@mapNotNull null
                color to kotlin.math.abs(index - featureAt)
            }
            .minByOrNull { it.second }
            ?.first
    }

    private fun colorIndex(
        sentenceKey: String,
        color: ColorCue,
    ): Int? {
        val match = color.pattern.find(sentenceKey) ?: return null
        return match.range.first
    }

    private fun agreeColor(
        color: ColorCue,
        gender: Gender,
    ): String =
        when (gender) {
            Gender.MASCULINE -> color.masculine
            Gender.FEMININE -> color.feminine
            Gender.NEUTER -> color.neuter
            Gender.PLURAL -> color.plural
        }

    private fun catalogColorMark(traits: Map<String, Set<String>>): SpeciesFieldMark? {
        val colors =
            SpeciesTraitLabels.colors(SpeciesTraitLabels.values(traits, SpeciesTraitLabels.COLOR_KEY))
                ?: return null
        return SpeciesFieldMark(title = colors, detail = "Основная окраска")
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
            key.contains("вокализ") ||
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
        LENGTH_RANGE.findAll(text).forEach { match ->
            if (!isWingOrTailLength(text, match.range.first)) {
                return "${normalizeNumber(match.groupValues[1])}–${normalizeNumber(match.groupValues[2])} см"
            }
        }
        LENGTH_SINGLE.findAll(text).forEach { match ->
            if (!isWingOrTailLength(text, match.range.first)) {
                return "${normalizeNumber(match.groupValues[1])} см"
            }
        }
        LENGTH_EN_RANGE.find(text)?.let { match ->
            return "${normalizeNumber(match.groupValues[1])}–${normalizeNumber(match.groupValues[2])} см"
        }
        return null
    }

    private fun isWingOrTailLength(
        text: String,
        index: Int,
    ): Boolean {
        val window = text.substring(index, (index + 28).coerceAtMost(text.length)).lowercase()
        return window.contains("крыл") || window.contains("хвост") || window.contains("wing")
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

    private fun isSizeRelated(sentence: String): Boolean {
        val key = sentence.lowercase()
        return isSizeMeasurement(sentence) ||
            key.contains("размером") ||
            key.contains("с воробья") ||
            key.contains("с дрозда") ||
            key.contains("с скворца") ||
            key.contains("со скворца") ||
            key.contains("с ворону") ||
            key.contains("с гуся") ||
            key.contains("мельче воробья") ||
            key.contains("крупнее гуся") ||
            key.contains("самая крупная") ||
            key.contains("очень мелк")
    }

    private fun normalizeNumber(raw: String): String = raw.replace(',', '.').trimEnd('.')

    private enum class Gender { MASCULINE, FEMININE, NEUTER, PLURAL }

    private data class FeatureCue(
        val needles: List<String>,
        val noun: String,
        val gender: Gender,
        val priority: Int,
    )

    private data class ColorCue(
        val pattern: Regex,
        val masculine: String,
        val feminine: String,
        val neuter: String,
        val plural: String,
    )

    private val SENTENCE = Regex("(?<=[.!?…])\\s+")
    private val LENGTH_RANGE =
        Regex(
            """(?:длин(?:а|ой|ы|е|у)|length(?:\s+is)?)(?:\s+тела)?(?:\s+[а-яё]+){0,4}\s*(\d+(?:[.,]\d+)?)\s*[–—-]\s*(\d+(?:[.,]\d+)?)\s*(?:см|cm)""",
            RegexOption.IGNORE_CASE,
        )
    private val LENGTH_SINGLE =
        Regex(
            """(?:длин(?:а|ой|ы|е|у)|length(?:\s+is)?)(?:\s+тела)?(?:\s+[а-яё]+){0,4}\s*(\d+(?:[.,]\d+)?)\s*(?:см|cm)""",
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
            "со скворца" to "со скворца",
            "с скворца" to "с скворца",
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

    private val FEATURES =
        listOf(
            FeatureCue(listOf("шапоч"), "шапочка", Gender.FEMININE, 0),
            FeatureCue(listOf("хохол"), "хохол", Gender.MASCULINE, 0),
            FeatureCue(listOf("бров"), "бровь", Gender.FEMININE, 0),
            FeatureCue(listOf("галстук"), "галстук", Gender.MASCULINE, 1),
            FeatureCue(listOf("брюшк"), "брюшко", Gender.NEUTER, 1),
            FeatureCue(listOf("груд"), "грудь", Gender.FEMININE, 1),
            FeatureCue(listOf("ошейник"), "ошейник", Gender.MASCULINE, 2),
            FeatureCue(listOf("зеркал"), "зеркальце", Gender.NEUTER, 2),
            FeatureCue(listOf("полос"), "полоса", Gender.FEMININE, 2),
            FeatureCue(listOf("пятн"), "пятно", Gender.NEUTER, 2),
            FeatureCue(listOf("щёк", "щек"), "щёки", Gender.PLURAL, 2),
            FeatureCue(listOf("голов"), "голова", Gender.FEMININE, 0),
        )

    private val COLORS =
        listOf(
            colorCue("чёрн|черн", "Чёрный", "Чёрная", "Чёрное", "Чёрные"),
            colorCue("бел", "Белый", "Белая", "Белое", "Белые"),
            colorCue("жёлт|желт", "Жёлтый", "Жёлтая", "Жёлтое", "Жёлтые"),
            colorCue("зелён|зелен", "Зелёный", "Зелёная", "Зелёное", "Зелёные"),
            colorCue("сер", "Серый", "Серая", "Серое", "Серые"),
            colorCue("бур", "Бурый", "Бурая", "Бурое", "Бурые"),
            colorCue("красн", "Красный", "Красная", "Красное", "Красные"),
            ColorCue(
                pattern = Regex("""(?<![а-яё])син(ий|яя|ее|ие|им|ем|юю|их|ими|его|ему)"""),
                masculine = "Синий",
                feminine = "Синяя",
                neuter = "Синее",
                plural = "Синие",
            ),
            colorCue("голуб", "Голубой", "Голубая", "Голубое", "Голубые"),
            colorCue("оливк", "Оливковый", "Оливковая", "Оливковое", "Оливковые"),
        )

    private fun colorCue(
        stem: String,
        masculine: String,
        feminine: String,
        neuter: String,
        plural: String,
    ): ColorCue =
        ColorCue(
            pattern = Regex("""(?<![а-яё])(?:$stem)[а-яё]*"""),
            masculine = masculine,
            feminine = feminine,
            neuter = neuter,
            plural = plural,
        )

    private const val MAX_APPEARANCE_MARKS = 2
    private const val MAX_MARKS = 3
    private const val SHORT_DETAIL = 28
    private const val MAX_TITLE = 42
    private const val MAX_DETAIL = 90
}
