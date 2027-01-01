package com.wingmark.app.catalog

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

    fun sourceLine(article: SpeciesReferenceArticle): String =
        if (article.language.equals("en", ignoreCase = true)) {
            "Текст сокращён · Wikipedia · CC BY-SA"
        } else {
            "Текст сокращён · Wikipedia · CC BY-SA"
        }

    const val LICENSE_URL = "https://creativecommons.org/licenses/by-sa/4.0/"

    internal fun takeSentences(
        text: String,
        maxSentences: Int,
        maxChars: Int,
    ): String {
        val cleaned = text.replace(Regex("\\s+"), " ").trim()
        if (cleaned.isEmpty()) return ""
        val parts =
            cleaned
                .split(SENTENCE)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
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
        val result = taken.toString().ifBlank {
            val cut = cleaned.take(maxChars)
            val lastStop = cut.indexOfLast { it == '.' || it == '!' || it == '?' }
            if (lastStop > 40) cut.take(lastStop + 1) else cut.trim()
        }
        return result.trim()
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

    private val SENTENCE = Regex("(?<=[.!?…])\\s+")
}
