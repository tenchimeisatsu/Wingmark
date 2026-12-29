package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeciesFieldGuideTest {
    @Test
    fun shorten_keepsLeadToAFewSentences() {
        val article =
            SpeciesReferenceArticle(
                lead =
                    "Первое предложение. Второе предложение. Третье предложение. " +
                        "Четвёртое предложение. Пятое предложение про лишнее.",
                sections =
                    listOf(
                        SpeciesWikiSection("Голос", "Звонкое пинь. Короткий крик. Длинная третья фраза."),
                        SpeciesWikiSection("Литература", "Не показывать."),
                    ),
                sourceTitle = "Большая синица",
                sourceUrl = "https://ru.wikipedia.org/wiki/Большая_синица",
                language = "ru",
            )

        val short = SpeciesFieldGuide.shorten(article)

        assertTrue(short.lead.contains("Первое предложение"))
        assertTrue(short.lead.contains("Пятое предложение"))
        assertEquals(listOf("Пение"), short.sections.map { it.title })
        assertEquals("Текст сокращён · Wikipedia · CC BY-SA", SpeciesFieldGuide.sourceLine(short))
    }

    @Test
    fun englishSource_isMarked() {
        val article =
            SpeciesReferenceArticle(
                lead = "A small bird.",
                sections = emptyList(),
                sourceTitle = "Great tit",
                sourceUrl = "https://en.wikipedia.org/wiki/Great_tit",
                language = "en",
            )
        assertEquals("Текст сокращён · Wikipedia · CC BY-SA", SpeciesFieldGuide.sourceLine(article))
    }
}
