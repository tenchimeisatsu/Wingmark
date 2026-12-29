package com.wingmark.core.database

import java.util.Locale

/**
 * Builds SQLite FTS `MATCH` expressions for [SpeciesDao.searchFts].
 */
object SpeciesFtsQuery {
    sealed interface Result {
        data object BrowseAll : Result

        data class Search(val matchQuery: String) : Result

        data object NoResults : Result
    }

    fun fromUserInput(input: String): Result {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return Result.BrowseAll
        }
        val tokens =
            trimmed
                .split(WHITESPACE)
                .map { it.filter { ch -> !ch.isISOControl() } }
                .filter { it.isNotEmpty() }
                .mapIndexed { index, token ->
                    if (index == 0) {
                        normalizeLeadingToken(token)
                    } else {
                        token
                    }
                }
        if (tokens.isEmpty()) {
            return Result.NoResults
        }
        val match =
            tokens.joinToString(" ") { token ->
                formatPrefixToken(token)
            }
        return Result.Search(match)
    }

    /** Префикс семейства: «синицевые» → «Синицевые». */
    fun familyPrefix(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val token =
            trimmed
                .split(WHITESPACE)
                .firstOrNull()
                ?.filter { ch -> !ch.isISOControl() }
                .orEmpty()
        if (token.isEmpty()) return null
        return normalizeLeadingToken(token)
    }

    private fun formatPrefixToken(token: String): String {
        val escaped = token.replace("\"", "\"\"")
        return if (escaped.any { it in FTS_SPECIAL_CHARS }) {
            "\"$escaped\"*"
        } else {
            "$escaped*"
        }
    }

    /**
     * Cyrillic names in the catalog are title-cased; [FtsOptions.TOKENIZER_UNICODE61] folds ASCII only.
     */
    /** Russian checklist names start with a capital letter; later words are often lowercase. */
    private fun normalizeLeadingToken(token: String): String =
        token.replaceFirstChar { ch ->
            if (ch.isLowerCase()) {
                ch.titlecase(RU_LOCALE)
            } else {
                ch.toString()
            }
        }

    private val WHITESPACE = Regex("\\s+")

    private val RU_LOCALE = Locale.forLanguageTag("ru")

    private val FTS_SPECIAL_CHARS = charArrayOf('"', '*', '(', ')', '-', '+', ':', '^', ' ')
}
