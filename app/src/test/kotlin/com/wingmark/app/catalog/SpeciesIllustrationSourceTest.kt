package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeciesIllustrationSourceTest {
    @Test
    fun parseSummaryThumbnail_returnsSource() {
        val json =
            """
            {
              "title": "Great tit",
              "thumbnail": {
                "source": "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a1/example.jpg/440px-example.jpg"
              }
            }
            """.trimIndent()
        assertEquals(
            "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a1/example.jpg/440px-example.jpg",
            SpeciesIllustrationSource.parseSummaryThumbnail(json),
        )
    }

    @Test
    fun parseSummaryThumbnail_missing() {
        assertNull(SpeciesIllustrationSource.parseSummaryThumbnail("{}"))
    }
}
