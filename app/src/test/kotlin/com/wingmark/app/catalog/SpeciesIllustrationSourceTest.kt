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
                  "taxon": {"id": 203153, "name": "Parus major", "rank": "species", "iconic_taxon_name": "Aves", "ancestor_ids": [1, 203153]},
                  "photos": [{
                    "url": "https://inaturalist-open-data.s3.amazonaws.com/photos/1/square.jpeg",
                    "original_dimensions": {"width": 2048, "height": 1536},
                    "attribution": "(c) Иван, CC BY",
                    "license_code": "cc-by"
                  }]
                },
                {
                  "taxon": {"id": 203153, "name": "Parus major", "rank": "species", "iconic_taxon_name": "Aves", "ancestor_ids": [1, 203153]},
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
        val photos =
            SpeciesIllustrationSource.parseINaturalistObservationPhotos(
                json,
                5,
                scientificName = "Parus major",
                acceptedName = "Parus major",
                expectedTaxonId = 203153,
            )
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
        val photos = SpeciesIllustrationSource.parseWikimediaGallery(json, 5, "Parus major")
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
        val photos = SpeciesIllustrationSource.parseWikimediaGallery(json, 5, "Parus major")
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
        assertTrue(SpeciesIllustrationSource.parseWikimediaGallery(json, 5, "Parus major").isEmpty())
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

    @Test
    fun genusArticle_isRejectedForSpeciesLookup() {
        val genus =
            SpeciesReferenceArticle(
                lead = "Лазоревки (лат. Cyanistes) — род птиц из семейства синицевых.",
                sections = listOf(SpeciesWikiSection("Виды", "Cyanistes caeruleus — обыкновенная лазоревка")),
                sourceTitle = "Лазоревки",
                sourceUrl = "https://ru.wikipedia.org/wiki/Лазоревки",
                language = "ru",
            )
        val species =
            SpeciesReferenceArticle(
                lead = "Обыкновенная лазоревка (лат. Cyanistes caeruleus) — небольшая синица.",
                sections = emptyList(),
                sourceTitle = "Обыкновенная лазоревка",
                sourceUrl = "https://ru.wikipedia.org/wiki/Обыкновенная_лазоревка",
                language = "ru",
            )
        assertTrue(SpeciesIllustrationSource.isSpeciesArticle(species, "Cyanistes caeruleus"))
        assertTrue(!SpeciesIllustrationSource.isSpeciesArticle(genus, "Cyanistes caeruleus"))
        val pheasantGenus =
            SpeciesReferenceArticle(
                lead = "Фазаны (Phasianus) — номинативный род трибы Phasianini.",
                sections = emptyList(),
                sourceTitle = "Фазаны",
                sourceUrl = "https://ru.wikipedia.org/wiki/Фазаны",
                language = "ru",
            )
        assertTrue(!SpeciesIllustrationSource.isSpeciesArticle(pheasantGenus, "Phasianus colchicus"))
        val family =
            SpeciesReferenceArticle(
                lead = "Скворцовые (лат. Sturnidae) — семейство некрупных певчих воробьиных.",
                sections = listOf(SpeciesWikiSection("Описание", "Небольшие птицы длиной 16,5—42 см.")),
                sourceTitle = "Скворцовые",
                sourceUrl = "https://ru.wikipedia.org/wiki/Скворцовые",
                language = "ru",
            )
        assertTrue(!SpeciesIllustrationSource.isSpeciesArticle(family, "Agropsar sturninus"))
        val genusNames =
            listOf(
                "Иглоногие совы (лат. Ninox) — род птиц семейства совиных." to "Ninox japonica",
                "Коньки (лат. Anthus) — род птиц семейства трясогузковых." to "Anthus japonicus",
                "Малые жаворонки (лат. Calandrella) — род воробьиных птиц из семейства жаворонковых." to "Calandrella dukhunensis",
                "Настоящие воробьи (лат. Passer) — род птиц семейства воробьиные." to "Passer cinnamomeus",
                "Пеночки (лат. Phylloscopus) — род мелких насекомоядных птиц." to "Phylloscopus examinandus",
                "Поползни (лат. Sitta) — род воробьинообразных птиц." to "Sitta arctica",
            )
        genusNames.forEach { (lead, scientific) ->
            val article =
                SpeciesReferenceArticle(
                    lead = lead,
                    sections = emptyList(),
                    sourceTitle = lead.substringBefore(" ("),
                    sourceUrl = "https://ru.wikipedia.org/wiki/${lead.substringBefore(" (")}",
                    language = "ru",
                )
            assertTrue(lead, !SpeciesIllustrationSource.isSpeciesArticle(article, scientific))
        }
        val nightjarGenus =
            SpeciesReferenceArticle(
                lead = "Козодои (лат. Caprimulgus) — наиболее многочисленный род птиц семейства настоящих козодоев.",
                sections = listOf(SpeciesWikiSection("Виды", "Caprimulgus jotaka")),
                sourceTitle = "Козодои",
                sourceUrl = "https://ru.wikipedia.org/wiki/Козодои",
                language = "ru",
            )
        assertTrue(!SpeciesIllustrationSource.isSpeciesArticle(nightjarGenus, "Caprimulgus jotaka"))
        val disambiguation =
            SpeciesReferenceArticle(
                lead = "Волчок может означать: игрушка; птица.",
                sections = emptyList(),
                sourceTitle = "Волчок",
                sourceUrl = "https://ru.wikipedia.org/wiki/Волчок",
                language = "ru",
            )
        assertTrue(!SpeciesIllustrationSource.isSpeciesArticle(disambiguation, "Botaurus minutus"))
        val subspecies =
            SpeciesReferenceArticle(
                lead = "Рыжий воробей (лат. Passer cinnamomeus rutilans) — птица семейства воробьиных.",
                sections = emptyList(),
                sourceTitle = "Рыжий воробей",
                sourceUrl = "https://ru.wikipedia.org/wiki/Рыжий_воробей",
                language = "ru",
            )
        val speciesHit =
            SpeciesReferenceArticle(
                lead = "The russet sparrow (Passer cinnamomeus) is a passerine bird of the sparrow family Passeridae.",
                sections = emptyList(),
                sourceTitle = "Russet sparrow",
                sourceUrl = "https://en.wikipedia.org/wiki/Russet_sparrow",
                language = "en",
            )
        assertTrue(SpeciesIllustrationSource.leadNamesThisSpecies(subspecies, "Passer cinnamomeus"))
        assertTrue(SpeciesIllustrationSource.isSpeciesArticle(subspecies, "Passer cinnamomeus"))
        assertTrue(SpeciesIllustrationSource.leadNamesThisSpecies(speciesHit, "Passer cinnamomeus"))
        val relatedWarbler =
            SpeciesReferenceArticle(
                lead =
                    "Пеночка-таловка (лат. Phylloscopus borealis) — птица из рода пеночки. " +
                        "Традиционно в состав вида включается камчатская пеночка (Phylloscopus examinandus).",
                sections = emptyList(),
                sourceTitle = "Пеночка-таловка",
                sourceUrl = "https://ru.wikipedia.org/wiki/Пеночка-таловка",
                language = "ru",
            )
        assertTrue(!SpeciesIllustrationSource.leadNamesThisSpecies(relatedWarbler, "Phylloscopus examinandus"))
        val searchJson =
            """
            {"query":{"search":[{"title":"Настоящие воробьи"},{"title":"Russet sparrow"}]}}
            """.trimIndent()
        assertEquals(
            listOf("Настоящие воробьи", "Russet sparrow"),
            SpeciesIllustrationSource.parseWikipediaSearchTitles(searchJson),
        )
    }

    @Test
    fun parseBirdTaxon_requiresAvesSpeciesAndExactName() {
        val json =
            """
            {
              "results": [
                {"id": 1, "name": "Parus", "rank": "genus", "iconic_taxon_name": "Aves", "matched_term": "Parus"},
                {"id": 99, "name": "Quercus robur", "rank": "species", "iconic_taxon_name": "Plantae", "matched_term": "Parus major"},
                {"id": 203153, "name": "Parus major", "rank": "species", "iconic_taxon_name": "Aves", "matched_term": "Parus major"}
              ]
            }
            """.trimIndent()
        val taxon = SpeciesIllustrationSource.parseBirdTaxon(json, "Parus major")
        assertEquals(203153, taxon?.id)
        assertEquals("Parus major", taxon?.name)
    }

    @Test
    fun parseINaturalistObservationPhotos_rejectsOtherTaxaAndInsects() {
        val json =
            """
            {
              "results": [
                {
                  "taxon": {"id": 555, "name": "Cyanistes caeruleus", "rank": "species", "iconic_taxon_name": "Aves", "ancestor_ids": [1, 555]},
                  "photos": [{
                    "url": "https://inaturalist-open-data.s3.amazonaws.com/photos/8/square.jpg",
                    "original_dimensions": {"width": 2048, "height": 1536},
                    "attribution": "(c) Иван, CC BY",
                    "license_code": "cc-by"
                  }]
                },
                {
                  "taxon": {"id": 777, "name": "Bombus terrestris", "rank": "species", "iconic_taxon_name": "Insecta", "ancestor_ids": [1, 777]},
                  "photos": [{
                    "url": "https://inaturalist-open-data.s3.amazonaws.com/photos/9/square.jpg",
                    "original_dimensions": {"width": 2048, "height": 1536},
                    "attribution": "(c) Иван, CC BY",
                    "license_code": "cc-by"
                  }]
                }
              ]
            }
            """.trimIndent()
        val photos =
            SpeciesIllustrationSource.parseINaturalistObservationPhotos(
                json,
                5,
                scientificName = "Parus major",
                acceptedName = "Parus major",
                expectedTaxonId = 203153,
            )
        assertTrue(photos.isEmpty())
    }

    @Test
    fun parseWikimediaGallery_rejectsPlantsOtherBirdsAndAudio() {
        val json =
            """
            {
              "query": {
                "pages": {
                  "1": {
                    "title": "File:2022-11-30 Meisenbirne.jpg",
                    "categories": [{"title": "Category:Pears"}, {"title": "Category:Parus major"}],
                    "imageinfo": [{
                      "thumburl": "https://upload.wikimedia.org/pear.jpg",
                      "thumbwidth": 1600,
                      "thumbheight": 900,
                      "url": "https://upload.wikimedia.org/pear-full.jpg",
                      "width": 3898,
                      "height": 2192,
                      "mime": "image/jpeg",
                      "user": "Author",
                      "extmetadata": {
                        "Artist": {"value": "Автор"},
                        "LicenseShortName": {"value": "CC BY-SA 4.0"}
                      }
                    }]
                  },
                  "2": {
                    "title": "File:Kessel Weerdbeemden Pimpelmees.jpg",
                    "categories": [{"title": "Category:Parus major"}],
                    "imageinfo": [{
                      "thumburl": "https://upload.wikimedia.org/blue.jpg",
                      "thumbwidth": 1600,
                      "thumbheight": 1067,
                      "url": "https://upload.wikimedia.org/blue-full.jpg",
                      "width": 5184,
                      "height": 3456,
                      "mime": "image/jpeg",
                      "user": "Author",
                      "extmetadata": {
                        "Artist": {"value": "Автор"},
                        "LicenseShortName": {"value": "CC BY 2.0"}
                      }
                    }]
                  },
                  "3": {
                    "title": "File:Parus major song.ogg",
                    "imageinfo": [{
                      "url": "https://upload.wikimedia.org/song.ogg",
                      "width": 0,
                      "height": 0,
                      "mime": "application/ogg",
                      "user": "Author",
                      "extmetadata": {
                        "Artist": {"value": "Автор"},
                        "LicenseShortName": {"value": "CC BY-SA 4.0"}
                      }
                    }]
                  },
                  "4": {
                    "title": "File:Parus major male.jpg",
                    "imageinfo": [{
                      "thumburl": "https://upload.wikimedia.org/bird.jpg",
                      "thumbwidth": 1600,
                      "thumbheight": 1067,
                      "url": "https://upload.wikimedia.org/bird-full.jpg",
                      "width": 3200,
                      "height": 2133,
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
        val photos = SpeciesIllustrationSource.parseWikimediaGallery(json, 5, "Parus major", "Большая синица")
        assertEquals(1, photos.size)
        assertEquals("https://upload.wikimedia.org/bird.jpg", photos[0].url)
    }
}
