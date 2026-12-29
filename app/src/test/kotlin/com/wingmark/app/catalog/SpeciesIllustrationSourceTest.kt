package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun parseWikiExtract_readsTextAndSource() {
        val json =
            """
            {
              "title": "Большая синица",
              "extract": "Большая синица — птица семейства синицевых.",
              "content_urls": {"desktop": {"page": "https://ru.wikipedia.org/wiki/Большая_синица"}}
            }
            """.trimIndent()
        val extract = SpeciesIllustrationSource.parseWikiExtract(json, "ru")
        assertEquals("Большая синица — птица семейства синицевых.", extract?.text)
        assertEquals("https://ru.wikipedia.org/wiki/Большая_синица", extract?.sourceUrl)
    }

    @Test
    fun parseINaturalistTaxonPhotos_readsAuthor() {
        val json =
            """
            {
              "results": [{
                "taxon_photos": [{
                  "photo": {
                    "large_url": "https://example.com/large.jpg",
                    "attribution": "(c) Иван, CC BY",
                    "license_code": "cc-by"
                  }
                }]
              }]
            }
            """.trimIndent()
        val photos = SpeciesIllustrationSource.parseINaturalistTaxonPhotos(json, 5)
        assertEquals(1, photos.size)
        assertEquals("https://example.com/large.jpg", photos[0].url)
        assertTrue(photos[0].creditLine.contains("Иван"))
    }

    @Test
    fun parseWikimediaGallery_readsThumbAndArtist() {
        val json =
            """
            {
              "query": {
                "pages": {
                  "1": {
                    "title": "File:Parus major.jpg",
                    "imageinfo": [{
                      "thumburl": "https://upload.wikimedia.org/thumb.jpg",
                      "url": "https://upload.wikimedia.org/full.jpg",
                      "user": "Author",
                      "extmetadata": {
                        "Artist": {"value": "<a>Автор</a>"},
                        "LicenseShortName": {"value": "CC BY-SA 4.0"}
                      }
                    }]
                  }
                }
              }
            }
            """.trimIndent()
        val photos = SpeciesIllustrationSource.parseWikimediaGallery(json, 5)
        assertEquals(1, photos.size)
        assertEquals("https://upload.wikimedia.org/thumb.jpg", photos[0].url)
        assertEquals("Автор", photos[0].author)
        assertEquals("CC BY-SA 4.0", photos[0].license)
    }

    @Test
    fun parseWikimediaGallery_putsBirdBeforeEgg() {
        val json =
            """
            {
              "query": {
                "pages": {
                  "1": {
                    "title": "File:Parus major eggs.jpg",
                    "imageinfo": [{
                      "thumburl": "https://upload.wikimedia.org/egg.jpg",
                      "url": "https://upload.wikimedia.org/egg-full.jpg",
                      "user": "Author",
                      "extmetadata": {
                        "Artist": {"value": "Автор"},
                        "LicenseShortName": {"value": "CC BY-SA 4.0"}
                      }
                    }]
                  },
                  "2": {
                    "title": "File:Parus major male.jpg",
                    "imageinfo": [{
                      "thumburl": "https://upload.wikimedia.org/bird.jpg",
                      "url": "https://upload.wikimedia.org/bird-full.jpg",
                      "user": "Author",
                      "extmetadata": {
                        "Artist": {"value": "Автор"},
                        "LicenseShortName": {"value": "CC BY-SA 4.0"}
                      }
                    }]
                  }
                }
              }
            }
            """.trimIndent()
        val photos = SpeciesIllustrationSource.parseWikimediaGallery(json, 5)
        assertEquals("https://upload.wikimedia.org/bird.jpg", photos[0].url)
        assertTrue(photos[1].isEggPhoto())
        assertEquals("https://upload.wikimedia.org/bird.jpg", photos.coverPhoto()?.url)
    }

    @Test
    fun parseWikimediaGallery_skipsNonOpenLicense() {
        val json =
            """
            {
              "query": {
                "pages": {
                  "1": {
                    "title": "File:Parus major.jpg",
                    "imageinfo": [{
                      "thumburl": "https://upload.wikimedia.org/thumb.jpg",
                      "url": "https://upload.wikimedia.org/full.jpg",
                      "user": "Author",
                      "extmetadata": {
                        "Artist": {"value": "Автор"},
                        "LicenseShortName": {"value": "CC BY-NC 4.0"}
                      }
                    }]
                  }
                }
              }
            }
            """.trimIndent()
        assertTrue(SpeciesIllustrationSource.parseWikimediaGallery(json, 5).isEmpty())
    }

    @Test
    fun parseINaturalistTaxonPhotos_skipsMissingAuthor() {
        val json =
            """
            {
              "results": [{
                "taxon_photos": [{
                  "photo": {
                    "large_url": "https://example.com/large.jpg",
                    "attribution": "",
                    "license_code": "cc-by"
                  }
                }]
              }]
            }
            """.trimIndent()
        assertTrue(SpeciesIllustrationSource.parseINaturalistTaxonPhotos(json, 5).isEmpty())
    }

    @Test
    fun splitWikiSections_keepsBirdwatcherHeadings() {
        val extract =
            """
            Большая синица — певчая птица.
            == Описание ==
            Крупная синица с чёрной шапочкой.
            == Распространение ==
            Европа и Азия.
            == Голос ==
            Звонкое «ци-ци-фи».
            == Литература ==
            Не показывать.
            """.trimIndent()
        val (lead, sections) = SpeciesIllustrationSource.splitWikiSections(extract)
        assertEquals("Большая синица — певчая птица.", lead)
        assertEquals(listOf("Описание", "Распространение", "Голос"), sections.map { it.title })
        assertTrue(sections.none { it.title == "Литература" })
    }

    @Test
    fun parseWikiArticle_readsExtractAndUrl() {
        val json =
            """
            {
              "query": {
                "pages": {
                  "12": {
                    "pageid": 12,
                    "title": "Большая синица",
                    "fullurl": "https://ru.wikipedia.org/wiki/Большая_синица",
                    "extract": "Певчая птица.\n== Ареал ==\nПалеарктика."
                  }
                }
              }
            }
            """.trimIndent()
        val article = SpeciesIllustrationSource.parseWikiArticle(json, "ru")
        assertEquals("Певчая птица.", article?.lead)
        assertEquals("Ареал", article?.sections?.first()?.title)
        assertEquals("https://ru.wikipedia.org/wiki/Большая_синица", article?.sourceUrl)
    }
}
