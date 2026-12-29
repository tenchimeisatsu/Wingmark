package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeciesIllustrationSourceTest {
    @Test
    fun commonsCategoryNames_addsKnownSynonyms() {
        assertEquals(
            listOf("Leucogeranus leucogeranus", "Grus leucogeranus"),
            SpeciesIllustrationSource.commonsCategoryNames("Leucogeranus leucogeranus"),
        )
        assertEquals(
            listOf("Ketupa blakistoni", "Bubo blakistoni"),
            SpeciesIllustrationSource.commonsCategoryNames("Ketupa blakistoni"),
        )
        assertEquals(
            listOf("Parus major"),
            SpeciesIllustrationSource.commonsCategoryNames("Parus major"),
        )
    }

    @Test
    fun parseINaturalistObservationPhotos_usesOriginalAndRejectsSmall() {
        val json =
            """
            {
              "results": [
                {
                  "photos": [{
                    "url": "https://inaturalist-open-data.s3.amazonaws.com/photos/1/square.jpeg",
                    "original_dimensions": {"width": 2048, "height": 1536},
                    "attribution": "(c) Иван, CC BY",
                    "license_code": "cc-by"
                  }]
                },
                {
                  "photos": [{
                    "url": "https://inaturalist-open-data.s3.amazonaws.com/photos/2/square.jpeg",
                    "original_dimensions": {"width": 750, "height": 426},
                    "attribution": "(c) Пётр, CC BY",
                    "license_code": "cc-by"
                  }]
                }
              ]
            }
            """.trimIndent()
        val photos = SpeciesIllustrationSource.parseINaturalistObservationPhotos(json, 5)
        assertEquals(1, photos.size)
        assertEquals(
            "https://inaturalist-open-data.s3.amazonaws.com/photos/1/original.jpeg",
            photos[0].url,
        )
        assertTrue(photos[0].creditLine.contains("Иван"))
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
                    "url": "https://inaturalist-open-data.s3.amazonaws.com/photos/1/square.jpg",
                    "original_url": "https://inaturalist-open-data.s3.amazonaws.com/photos/1/original.jpg",
                    "original_dimensions": {"width": 2048, "height": 1365},
                    "attribution": "(c) Иван, CC BY",
                    "license_code": "cc-by"
                  }
                }]
              }]
            }
            """.trimIndent()
        val photos = SpeciesIllustrationSource.parseINaturalistTaxonPhotos(json, 5)
        assertEquals(1, photos.size)
        assertEquals("https://inaturalist-open-data.s3.amazonaws.com/photos/1/original.jpg", photos[0].url)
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
                      "thumbwidth": 1600,
                      "thumbheight": 1067,
                      "url": "https://upload.wikimedia.org/full.jpg",
                      "width": 3200,
                      "height": 2133,
                      "mime": "image/jpeg",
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
                      "thumbwidth": 1600,
                      "thumbheight": 1200,
                      "url": "https://upload.wikimedia.org/egg-full.jpg",
                      "width": 2400,
                      "height": 1800,
                      "mime": "image/jpeg",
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
                      "thumbwidth": 1600,
                      "thumbheight": 1200,
                      "url": "https://upload.wikimedia.org/bird-full.jpg",
                      "width": 2400,
                      "height": 1800,
                      "mime": "image/jpeg",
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
                      "thumbwidth": 1600,
                      "thumbheight": 1067,
                      "url": "https://upload.wikimedia.org/full.jpg",
                      "width": 3200,
                      "height": 2133,
                      "mime": "image/jpeg",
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
                    "url": "https://inaturalist-open-data.s3.amazonaws.com/photos/1/square.jpg",
                    "original_url": "https://inaturalist-open-data.s3.amazonaws.com/photos/1/original.jpg",
                    "original_dimensions": {"width": 2048, "height": 1365},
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
