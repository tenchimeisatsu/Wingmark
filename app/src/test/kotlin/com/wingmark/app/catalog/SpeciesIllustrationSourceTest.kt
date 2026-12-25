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

    @Test
    fun parseSummaryImage_prefersOriginal() {
        val json =
            """
            {
              "originalimage": {"source": "https://upload.wikimedia.org/original.jpg"},
              "thumbnail": {"source": "https://upload.wikimedia.org/thumb.jpg"}
            }
            """.trimIndent()
        assertEquals(
            "https://upload.wikimedia.org/original.jpg",
            SpeciesIllustrationSource.parseSummaryImage(json),
        )
    }

    @Test
    fun parseINaturalistPhoto_readsMediumUrl() {
        val json =
            """
            {"results":[{"default_photo":{"medium_url":"https://inaturalist-open-data.s3.amazonaws.com/photos/1/medium.jpg"}}]}
            """.trimIndent()
        assertEquals(
            "https://inaturalist-open-data.s3.amazonaws.com/photos/1/medium.jpg",
            SpeciesIllustrationSource.parseINaturalistPhoto(json),
        )
    }
}
