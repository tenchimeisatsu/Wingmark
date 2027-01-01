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
        beakFact(species, traits)?.let(facts::add)
        return facts
    }

    private fun beakFact(
        species: Species,
        traits: Map<String, Set<String>>,
    ): SpeciesFact? {
        val label =
            SpeciesTraitLabels.beak(SpeciesTraitLabels.values(traits, SpeciesTraitLabels.BEAK_KEY))
                ?: return null
        if (!beakLabelFitsSpecies(label, species)) return null
        return SpeciesFact(label = "Клюв", value = label)
    }

    private fun beakLabelFitsSpecies(
        label: String,
        species: Species,
    ): Boolean {
        val key = label.lowercase()
        val family = species.familyRu.lowercase()
        val name = species.commonNameRu.lowercase()
        return when {
            key.contains("как у синиц") ->
                family.contains("синиц") ||
                    name.contains("синиц") ||
                    name.contains("лазорев") ||
                    name.contains("гаичк") ||
                    name.contains("московк")
            key.contains("как у хищник") ->
                species.orderName in PREDATORY_ORDERS ||
                    family.contains("ястреб") ||
                    family.contains("соколин") ||
                    family.contains("совин") ||
                    family.contains("скопин") ||
                    family.contains("сипух")
            key.contains("как у утк") -> family.contains("утин")
            key.contains("как у клёст") || key.contains("как у клест") ->
                name.contains("клёст") || name.contains("клест")
            else -> true
        }
    }

    internal fun fieldMarks(
        traits: Map<String, Set<String>>,
        article: SpeciesReferenceArticle?,
    ): List<SpeciesFieldMark> {
        val marks = ArrayList<SpeciesFieldMark>()
        val russianArticle = article?.takeIf { it.language.equals("ru", ignoreCase = true) }
        val appearance = appearanceMarks(russianArticle)
        marks += appearance
        habitatMark(traits, russianArticle)?.let(marks::add)
        return marks
            .filterNot { mark ->
                isCatalogTemplateDescription(mark.title) ||
                    isCatalogTemplateDescription(mark.detail.orEmpty()) ||
                    isSizeRelated(mark.title)
            }
            .take(MAX_MARKS)
    }

    internal fun songText(article: SpeciesReferenceArticle?): String? {
        if (article == null || !article.language.equals("ru", ignoreCase = true)) return null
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
        val shortened = text.takeIf { it.isNotBlank() }?.let { SpeciesFieldGuide.takeSentences(it, 3, 280) }
        return shortened?.takeIf { line -> line.any { it in 'А'..'я' || it == 'ё' || it == 'Ё' } }
    }

    private fun sizeFact(article: SpeciesReferenceArticle?): SpeciesFact? {
        val russianArticle = article?.takeIf { it.language.equals("ru", ignoreCase = true) }
        val appearanceText = appearanceCorpus(russianArticle)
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
        val appearance = appearanceBody(article).orEmpty()
        return appearance.ifBlank { article.lead }
    }

    private fun appearanceMarks(article: SpeciesReferenceArticle?): List<SpeciesFieldMark> {
        val body =
            appearanceBody(article)
                ?: article?.lead?.takeIf { it.isNotBlank() }
                ?: return emptyList()
        val sentences =
            splitSentences(body).filterNot { sentence ->
                isGenericAppearance(sentence) ||
                    isSizeRelated(sentence) ||
                    isCatalogTemplateDescription(sentence) ||
                    isJuvenileSentence(sentence)
            }
        if (sentences.isEmpty()) return emptyList()
        val extracted = ArrayList<ParsedAppearanceMark>()
        var index = 0
        while (index < sentences.size) {
            val parsed = shortAppearanceMarks(sentences[index], sentences.getOrNull(index + 1))
            if (parsed.isNotEmpty()) {
                extracted += parsed
                index += if (parsed.any { it.consumedNext }) 2 else 1
            } else {
                index++
            }
        }
        val ranked =
            extracted
                .sortedBy { it.priority }
                .distinctBy { it.noun }
        val strongHead = ranked.any { it.noun == "шапочка" || it.noun == "галстук" }
        val uniqueDetails = HashSet<String>()
        return ranked
            .filterNot { strongHead && it.noun == "голова" }
            .filterNot { mark -> mark.noun in DETAIL_REQUIRED && mark.mark.detail.isNullOrBlank() }
            .map { parsed ->
                val detail = parsed.mark.detail
                if (detail != null && !uniqueDetails.add(detail.lowercase())) {
                    parsed.mark.copy(detail = null)
                } else {
                    parsed.mark
                }
            }
            .filterNot { mark ->
                mark.detail.isNullOrBlank() &&
                    FEATURES.any { cue -> cue.noun in DETAIL_REQUIRED && mark.title.lowercase().contains(cue.noun) }
            }
            .take(MAX_APPEARANCE_MARKS)
    }

    private fun habitatMark(
        traits: Map<String, Set<String>>,
        article: SpeciesReferenceArticle?,
    ): SpeciesFieldMark? {
        val catalogHabitat =
            SpeciesTraitLabels.habitat(SpeciesTraitLabels.values(traits, SpeciesTraitLabels.HABITAT_KEY))
                ?.let(::compactHabitatTitle)
        val wikiHabitat = wikiHabitatDetail(article)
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
        val noun: String,
    )

    private fun shortAppearanceMarks(
        sentence: String,
        next: String?,
    ): List<ParsedAppearanceMark> {
        val key = sentence.lowercase()
        return FEATURES.mapNotNull { feature ->
            if (feature.needles.none { key.contains(it) } || !isReliableFeature(feature, key)) {
                null
            } else {
                shortAppearanceMark(sentence, next, feature)
            }
        }
    }

    private fun shortAppearanceMark(
        sentence: String,
        next: String?,
        feature: FeatureCue,
    ): ParsedAppearanceMark? {
        val key = sentence.lowercase()
        if (isNegatedFeature(key, feature)) return null
        val title = featureTitle(feature, sentence) ?: return null
        if (title.length > MAX_TITLE) return null
        val detailParts = ArrayList<String>()
        featureDetail(sentence, feature)?.let(detailParts::add)
        var consumedNext = false
        val follow = next?.trim()?.trimEnd('.')
        if (!follow.isNullOrBlank() && followExplainsFeature(follow, feature)) {
            detailParts += follow.replaceFirstChar { it.lowercase() }
            consumedNext = true
        }
        val detail =
            detailParts
                .joinToString(", ")
                .trim()
                .takeIf { it.isNotBlank() && isReadableDetail(it) }
                ?.let(::readablePhrase)
        return ParsedAppearanceMark(
            mark = SpeciesFieldMark(title = title, detail = detail),
            priority = feature.priority,
            consumedNext = consumedNext,
            noun = feature.noun,
        )
    }

    private fun featureTitle(
        feature: FeatureCue,
        sentence: String,
    ): String? {
        val sentenceKey = sentence.lowercase()
        val color = colorForFeature(sentence, feature)
        if (color == null && feature.noun !in COLOR_OPTIONAL) return null
        val extra =
            if (feature.noun == "галстук") {
                when {
                    sentenceKey.contains("брюшк") || sentenceKey.contains("брюх") -> "брюшко и галстук"
                    sentenceKey.contains("груд") -> "грудь и галстук"
                    else -> "галстук"
                }
            } else {
                feature.noun
            }
        val bellyColor =
            if (feature.noun == "галстук") {
                colorForNeedles(sentence, listOf("брюшк", "брюх"))
            } else {
                null
            }
        val title =
            when {
                bellyColor != null && extra.startsWith("брюшко") ->
                    "${agreeColor(bellyColor, Gender.NEUTER)} $extra"
                color != null && feature.noun != "галстук" ->
                    "${agreeColor(color, feature.gender)} ${feature.noun}"
                color != null && extra != "галстук" -> {
                    val extraGender = if (extra.startsWith("брюшко")) Gender.NEUTER else Gender.FEMININE
                    "${agreeColor(color, extraGender)} $extra"
                }
                else -> extra.replaceFirstChar { it.titlecase() }
            }
        return title.replaceFirstChar { it.titlecase() }
    }

    private fun featureDetail(
        sentence: String,
        feature: FeatureCue,
    ): String? {
        val dash = sentence.split(Regex("\\s+[—–-]\\s+"), limit = 2)
        if (dash.size == 2 && dash[1].length in 8..MAX_DETAIL && isReadableDetail(dash[1])) {
            return nominativeInstrumental(dash[1].trim().trimEnd('.'))
        }
        val key = sentence.lowercase()
        val color = colorForFeature(sentence, feature)
        val cutAt =
            listOfNotNull(
                feature.needles.mapNotNull { needle -> key.indexOf(needle).takeIf { it >= 0 } }.minOrNull(),
                color?.let { colorIndex(key, it) },
            ).maxOrNull() ?: return null
        val after = sentence.substring(cutAt).substringAfter(' ', missingDelimiterValue = "").trim()
        val cleaned =
            after
                .replace(Regex("^(или\\s+)?${Regex.escape(feature.noun)}\\s*,?\\s*", RegexOption.IGNORE_CASE), "")
                .replace(
                    Regex(
                        "^(чёрн|черн|бел|жёлт|желт|зелён|зелен|сер|бур|красн|рыж|син|голуб)[а-яё]*\\s*",
                        RegexOption.IGNORE_CASE,
                    ),
                    "",
                )
                .replace(Regex("^цвета\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
                .trimEnd('.')
        val firstClause = cleaned.substringBefore(',').trim()
        val phrase =
            firstClause.takeIf { detail ->
                detail.length in 8..MAX_DETAIL &&
                    isReadableDetail(detail) &&
                    !detailStartsWithOtherBodyPart(detail, feature)
            } ?: cleaned.takeIf { detail ->
                detail.length in 8..MAX_DETAIL &&
                    isReadableDetail(detail) &&
                    !detailStartsWithOtherBodyPart(detail, feature)
            }
        phrase?.let(::nominativeInstrumental)?.let(::readablePhrase)?.let { return it }
        return detailBetweenFeatureAndColor(sentence, feature)
    }

    private fun followExplainsFeature(
        follow: String,
        feature: FeatureCue,
    ): Boolean {
        if (follow.length > SHORT_DETAIL) return false
        if (isSizeRelated(follow) || isJuvenileSentence(follow) || isNegationText(follow)) return false
        val key = follow.lowercase()
        if (feature.needles.any { key.contains(it) }) return true
        return (feature.noun == "шапочка" || feature.noun == "голова") &&
            (key.contains("щёк") || key.contains("щек"))
    }

    private fun detailBetweenFeatureAndColor(
        sentence: String,
        feature: FeatureCue,
    ): String? {
        val key = sentence.lowercase()
        val featureAt =
            feature.needles.mapNotNull { needle -> key.indexOf(needle).takeIf { it >= 0 } }.minOrNull()
                ?: return null
        val color = colorForFeature(sentence, feature) ?: return null
        val colorAt = colorIndex(key, color) ?: return null
        if (colorAt <= featureAt) return null
        val between =
            sentence
                .substring(featureAt, colorAt)
                .substringAfter(' ', missingDelimiterValue = "")
                .trim()
                .trimEnd('.', ',')
        return between.takeIf { detail ->
            detail.length in 8..MAX_DETAIL &&
                isReadableDetail(detail) &&
                !detailStartsWithOtherBodyPart(detail, feature)
        }?.let(::readablePhrase)
    }

    private fun compactHabitatTitle(label: String): String =
        label
            .split(", ")
            .mapIndexed { index, part ->
                if (index == 0) part else part.replaceFirstChar { it.lowercase() }
            }
            .joinToString(", ")

    private fun wikiHabitatDetail(article: SpeciesReferenceArticle?): String? {
        val body = sectionBody(article, ::isHabitatTitle) ?: return null
        return splitSentences(body).firstNotNullOfOrNull(::completeHabitatPhrase)
    }

    private fun completeHabitatPhrase(sentence: String): String? {
        if (isCatalogTemplateDescription(sentence) || isJuvenileSentence(sentence)) return null
        val cleaned = sentence.trim().trimEnd('.')
        if (cleaned.isBlank() || isParticipialHabitat(cleaned) || isSpeciesBlurb(cleaned)) return null
        habitatCandidate(cleaned)?.let { return it }
        val key = cleaned.lowercase()
        val meets = key.indexOf("встречается")
        if (meets >= 0 && !key.substring(0, meets).contains("не ")) {
            habitatCandidate(cleaned.substring(meets))?.let { return it }
        }
        val firstClause = cleaned.substringBefore(',').trim()
        if (firstClause != cleaned) {
            habitatCandidate(firstClause)?.let { return it }
        }
        return null
    }

    private fun habitatCandidate(text: String): String? {
        val cleaned = text.trim().trimEnd('.', ',', ';')
        if (cleaned.length !in 12..MAX_DETAIL) return null
        if (!isPlaceSentence(cleaned) || !isCompletePhrase(cleaned)) return null
        return readablePhrase(cleaned)
    }

    private fun isParticipialHabitat(sentence: String): Boolean {
        val first = sentence.trim().substringBefore(' ').lowercase()
        return first.endsWith("ая") || first.endsWith("яя") || first.endsWith("вшись")
    }

    private fun isSpeciesBlurb(sentence: String): Boolean {
        val key = sentence.lowercase().trim().trimEnd('.')
        return key.endsWith(" вид") || key.contains("бореальный")
    }

    private fun isPlaceSentence(sentence: String): Boolean {
        val key = sentence.lowercase()
        return PLACE_WORDS.any { key.contains(it) }
    }

    private fun isCompletePhrase(text: String): Boolean {
        val key = text.lowercase().trim()
        if (key.endsWith("как правило") || key.endsWith("при этом")) return false
        val last = key.substringAfterLast(' ')
        if (last in TRAILING_CLIP_WORDS) return false
        return PLACE_WORDS.any { key.contains(it) } || HABITAT_VERBS.any { key.contains(it) }
    }

    private fun colorForFeature(
        sentence: String,
        feature: FeatureCue,
    ): ColorCue? = colorForNeedles(sentence, feature.needles)

    private fun colorForNeedles(
        sentence: String,
        needles: List<String>,
    ): ColorCue? {
        val key = sentence.lowercase()
        val featureAt =
            needles.mapNotNull { needle -> key.indexOf(needle).takeIf { it >= 0 } }.minOrNull()
                ?: return null
        colorFromSameClause(key, featureAt)?.let { return it }
        colorFromSharedList(key, featureAt)?.let { return it }
        colorFromFollowingColorClause(key, featureAt)?.let { return it }
        return colorAfterBreak(key, featureAt)
    }

    private fun colorFromSameClause(
        sentenceKey: String,
        featureAt: Int,
    ): ColorCue? {
        val start = sentenceKey.lastIndexOf(',', featureAt).let { if (it < 0) 0 else it + 1 }
        val end = sentenceKey.indexOf(',', featureAt).let { if (it < 0) sentenceKey.length else it }
        val clause = sentenceKey.substring(start, end).replace(CONTRAST_COLOR, " ")
        if (clause.contains("крапинк") || clause.contains("пятнами")) return null
        return preferredColor(clause, featureAt - start)
    }

    private fun colorFromSharedList(
        sentenceKey: String,
        featureAt: Int,
    ): ColorCue? {
        val before = sentenceKey.substring(0, featureAt)
        val parts = before.split(',')
        if (parts.size < 2) return null
        for (index in parts.lastIndex downTo 0) {
            val part = parts[index].replace(CONTRAST_COLOR, " ")
            val color = nearestColor(part, part.length)
            if (color != null) {
                val between = parts.subList(index + 1, parts.size).joinToString(",")
                if (between.isBlank() || BODY_PARTS.any { between.contains(it) } || between.contains("или")) {
                    return color
                }
                return null
            }
            if (part.isNotBlank() && BODY_PARTS.none { part.contains(it) } && !part.contains("или")) {
                return null
            }
        }
        return null
    }

    private fun colorFromFollowingColorClause(
        sentenceKey: String,
        featureAt: Int,
    ): ColorCue? {
        val comma = sentenceKey.indexOf(',', featureAt)
        if (comma < 0) return null
        val nextEnd = sentenceKey.indexOf(',', comma + 1).let { if (it < 0) sentenceKey.length else it }
        val next = sentenceKey.substring(comma + 1, nextEnd).trim().replace(CONTRAST_COLOR, " ")
        if (next.contains("а также") || BODY_PARTS.any { next.contains(it) }) return null
        val color = nearestColor(next, 0) ?: return null
        val colorAt = COLORS.firstNotNullOfOrNull { cue -> cue.pattern.find(next)?.range?.first } ?: return null
        return color.takeIf { colorAt <= 2 }
    }

    private fun colorAfterBreak(
        sentenceKey: String,
        featureAt: Int,
    ): ColorCue? {
        val breakAt =
            listOf(
                sentenceKey.indexOf('—', featureAt),
                sentenceKey.indexOf('–', featureAt),
                sentenceKey.indexOf(':', featureAt),
            ).filter { it >= 0 }.minOrNull() ?: return null
        val tail = sentenceKey.substring(breakAt + 1)
        if (tail.contains("крапинк") || isNegationText(tail)) return null
        return nearestColor(tail, 0)
    }

    private fun nearestColor(
        text: String,
        anchor: Int,
    ): ColorCue? = preferredColor(text, anchor)

    private fun preferredColor(
        text: String,
        anchor: Int,
    ): ColorCue? {
        if (text.contains("розовато-красн")) {
            return COLORS.first { it.masculine == "Красный" }
        }
        return COLORS
            .mapNotNull { color ->
                val match = color.pattern.find(text) ?: return@mapNotNull null
                color to kotlin.math.abs(match.range.first - anchor)
            }
            .minByOrNull { it.second }
            ?.first
    }

    private fun isReliableFeature(
        feature: FeatureCue,
        sentenceKey: String,
    ): Boolean {
        if (feature.noun == "пятно") {
            if (sentenceKey.contains("пятнами") || sentenceKey.contains("пятнах") || sentenceKey.contains("крапин")) {
                return false
            }
            return sentenceKey.contains("пятно") || sentenceKey.contains("пятна")
        }
        if (feature.noun == "полоса" && sentenceKey.contains("полосками")) return false
        if ((feature.noun == "грудь" || feature.noun == "голова") && sentenceKey.contains("крапинк")) {
            return false
        }
        if (feature.noun == "грудь" && sentenceKey.contains("не захват")) {
            return false
        }
        return true
    }

    private fun isNegatedFeature(
        sentenceKey: String,
        feature: FeatureCue,
    ): Boolean {
        if (!isNegationText(sentenceKey)) return false
        return feature.needles.any { sentenceKey.contains(it) }
    }

    private fun isNegationText(text: String): Boolean {
        val key = text.lowercase()
        return key.contains("отсутств") ||
            key.contains("не имеет") ||
            key.contains("не захват") ||
            Regex("""(?<![а-яё])нет(?![а-яё])""").containsMatchIn(key)
    }

    private fun isJuvenileSentence(sentence: String): Boolean {
        val key = sentence.lowercase()
        return key.contains("молод") || key.contains("птенц") || key.contains("слётк")
    }

    private fun isReadableDetail(text: String): Boolean {
        val key = text.lowercase().trim()
        if (key.length < 8) return false
        if (isNegationText(key) || isJuvenileSentence(key)) return false
        if (key.startsWith("либо ") || key.startsWith("или ") || key.startsWith("и ")) return false
        if (key.startsWith("ие ") || key.startsWith("ые ") || key.startsWith("ой ")) return false
        if (key.matches(Regex("[а-яё]+(ого|его|ому|ему)"))) return false
        if (key.matches(Regex("[а-яё]+(ого|его|ущего|ющего|ащего|ящего)(\\s+[а-яё]+){0,3}"))) return false
        if (key.contains("ушн") || key.contains("область") || key.contains("охватыва")) return false
        if (key.contains("полосками")) return false
        return true
    }

    private fun readablePhrase(text: String): String =
        text.trim().trimEnd('.', ',', ';').replaceFirstChar { it.titlecase() }

    private fun nominativeInstrumental(text: String): String {
        val words = text.trim().split(Regex("\\s+")).toMutableList()
        if (words.size < 2) return text
        var nounAt = -1
        var index = 0
        while (
            index < words.size &&
            (
                words[index].lowercase().matches(INSTRUMENTAL_ADJECTIVE) ||
                    words[index].lowercase().matches(INSTRUMENTAL_NOUN)
            )
        ) {
            nounAt = index
            index++
        }
        if (nounAt < 1) return text
        for (adj in 0 until nounAt) {
            words[adj] = adjectiveToNominative(words[adj])
        }
        words[nounAt] = nounToNominative(words[nounAt])
        return words.joinToString(" ")
    }

    private fun adjectiveToNominative(word: String): String {
        val lower = word.lowercase()
        val converted =
            when {
                lower.endsWith("ой") -> lower.dropLast(2) + "ая"
                lower.endsWith("ей") -> lower.dropLast(2) + "яя"
                lower.endsWith("ым") -> lower.dropLast(2) + "ый"
                lower.endsWith("им") -> lower.dropLast(2) + "ий"
                else -> lower
            }
        return converted.replaceFirstChar { it.titlecase() }.let { titled ->
            if (word.first().isUpperCase()) titled else converted
        }
    }

    private fun nounToNominative(word: String): String {
        val lower = word.lowercase()
        return when {
            lower.endsWith("ой") -> lower.dropLast(2) + "а"
            lower.endsWith("ей") -> lower.dropLast(2) + "я"
            lower.endsWith("ом") -> lower.dropLast(2)
            lower.endsWith("ем") -> lower.dropLast(2) + "ь"
            else -> lower
        }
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

    private fun appearanceBody(article: SpeciesReferenceArticle?): String? {
        sectionBody(article, ::isAppearanceTitle)?.let { return it }
        return sectionBody(article, ::isAppearanceFallbackTitle)
    }

    private fun detailStartsWithOtherBodyPart(
        detail: String,
        feature: FeatureCue,
    ): Boolean {
        val first = detail.lowercase().trim().substringBefore(' ')
        return BODY_PARTS.any { part ->
            first.contains(part) && feature.needles.none { needle -> first.contains(needle) }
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

    private fun isAppearanceFallbackTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("характеристик") || key.contains("облик")
    }

    private fun isSongTitle(title: String): Boolean {
        val key = title.lowercase()
        return key.contains("пени") ||
            key.contains("песн") ||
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

    private fun normalizeNumber(raw: String): String = raw.replace('.', ',').trimEnd('.', ',')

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
            FeatureCue(listOf("груд"), "грудь", Gender.FEMININE, 1),
            FeatureCue(listOf("брюшк", "брюх"), "брюшко", Gender.NEUTER, 1),
            FeatureCue(listOf("ошейник"), "ошейник", Gender.MASCULINE, 2),
            FeatureCue(listOf("зеркал"), "зеркальце", Gender.NEUTER, 2),
            FeatureCue(listOf("полос"), "полоса", Gender.FEMININE, 2),
            FeatureCue(listOf("пятн"), "пятно", Gender.NEUTER, 2),
            FeatureCue(listOf("щёк", "щек"), "щёки", Gender.PLURAL, 2),
            FeatureCue(listOf("голова", "голову", "головой"), "голова", Gender.FEMININE, 0),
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
            colorCue("рыж", "Рыжий", "Рыжая", "Рыжее", "Рыжие"),
            colorCue("оранж", "Оранжевый", "Оранжевая", "Оранжевое", "Оранжевые"),
            colorCue("розов", "Розовый", "Розовая", "Розовое", "Розовые"),
            ColorCue(
                pattern = Regex("""(?<![а-яё])син(?!иц)[а-яё-]*"""),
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

    private val COLOR_OPTIONAL = setOf("галстук", "хохол")
    private val PREDATORY_ORDERS = setOf("Accipitriformes", "Falconiformes", "Strigiformes")
    private val DETAIL_REQUIRED = setOf("полоса", "пятно")
    private val PLACE_WORDS =
        listOf(
            "лес",
            "парк",
            "сад",
            "поле",
            "полях",
            "опушк",
            "луг",
            "водоём",
            "водоем",
            "болот",
            "город",
            "рощ",
            "окраин",
            "подлеск",
            "пространств",
        )
    private val HABITAT_VERBS =
        listOf(
            "живёт",
            "живет",
            "населяет",
            "держится",
            "встречается",
            "уживается",
        )
    private val BODY_PARTS =
        listOf(
            "шапоч",
            "голов",
            "щёк",
            "щек",
            "груд",
            "брюш",
            "брюх",
            "спин",
            "крыл",
            "хвост",
            "клюв",
            "горл",
            "лоб",
            "затыл",
            "поясниц",
            "темен",
            "шея",
            "шеи",
            "бок",
        )
    private val CONTRAST_COLOR = Regex("""а не [а-яё\-]+""")
    private val INSTRUMENTAL_ADJECTIVE = Regex("""[а-яё]+(ой|ей|ым|им)""")
    private val INSTRUMENTAL_NOUN = Regex("""[а-яё]+(ой|ей|ом|ем)""")
    private val TRAILING_CLIP_WORDS =
        setOf("в", "на", "и", "с", "к", "от", "по", "для", "как", "а", "но", "или", "при", "из", "у", "о", "об", "со")

    private const val MAX_APPEARANCE_MARKS = 2
    private const val MAX_MARKS = 3
    private const val SHORT_DETAIL = 28
    private const val MAX_TITLE = 42
    private const val MAX_DETAIL = 90
}
