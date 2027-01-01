package com.wingmark.app.catalog

import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.Species
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeciesIdentifierGuideTest {
    @Test
    fun greatTit_usesWikiSizeAppearanceAndSong() {
        val content =
            SpeciesIdentifierGuide.build(
                species = greatTit(),
                traits = greatTitTraits(),
                article = greatTitArticle(),
            )

        val size = content.facts.first { it.label == "Размер" }
        assertEquals("13–17 см", size.value)
        assertEquals("с воробья", size.hint)

        val status = content.facts.first { it.label == "Статус" }
        assertEquals("Гнездится в России", status.value)

        val beak = content.facts.first { it.label == "Клюв" }
        assertEquals("Тонкий, как у синицы", beak.value)

        assertEquals(3, content.fieldMarks.size)
        assertEquals("Чёрная шапочка", content.fieldMarks[0].title)
        assertEquals(
            "С синим металлическим блеском, щёки белые",
            content.fieldMarks[0].detail,
        )
        assertEquals("Жёлтое брюшко и галстук", content.fieldMarks[1].title)
        assertEquals(
            "Широкая чёрная полоса от груди до гузки",
            content.fieldMarks[1].detail,
        )
        assertEquals("Лес и опушка, город и парк", content.fieldMarks[2].title)
        assertTrue(content.fieldMarks[2].detail.orEmpty().startsWith("Встречается на открытых участках"))
        assertFalse(content.fieldMarks[2].detail.orEmpty().startsWith("открытых"))
        content.fieldMarks.forEach { mark ->
            assertTrue(mark.title.length <= 42)
            assertFalse(mark.title.contains("с воробья"))
            assertFalse(mark.title.contains("Самая крупная"))
            assertFalse(mark.title.contains("размером"))
        }

        val song = content.song.orEmpty()
        assertTrue(song.contains("ци-ци-ци-пи") || song.contains("зин-зи-вер"))
        assertFalse(song.contains("богатым голосовым"))
    }

    @Test
    fun catalogOnly_hidesMissingFactsAndUsesTraits() {
        val content =
            SpeciesIdentifierGuide.build(
                species = greatTit(),
                traits =
                    mapOf(
                        SpeciesTraitLabels.SIZE_KEY to setOf("tiny"),
                        SpeciesTraitLabels.COLOR_KEY to setOf("green", "yellow"),
                    ),
                article = null,
            )

        assertEquals(listOf("Статус"), content.facts.map { it.label })
        assertFalse(content.facts.any { it.label == "Размер" })
        assertFalse(content.fieldMarks.any { it.detail == "Основная окраска" })
        assertNull(content.song)
    }

    @Test
    fun missingBeakAndSong_areOmitted() {
        val content =
            SpeciesIdentifierGuide.build(
                species = greatTit(),
                traits = mapOf(SpeciesTraitLabels.HABITAT_KEY to setOf("forest")),
                article =
                    SpeciesReferenceArticle(
                        lead = "Птица лесов.",
                        sections = emptyList(),
                        sourceTitle = "Большая синица",
                        sourceUrl = "https://ru.wikipedia.org/wiki/Большая_синица",
                        language = "ru",
                    ),
            )

        assertFalse(content.facts.any { it.label == "Клюв" })
        assertFalse(content.facts.any { it.label == "Размер" })
        assertEquals(listOf("Статус"), content.facts.map { it.label })
        assertEquals("Лес и опушка", content.fieldMarks.single().title)
        assertNull(content.song)
    }

    @Test
    fun catalogTemplate_isNotUsedAsFieldMarks() {
        val templates =
            listOf(
                "Большая синица (Parus major) — Синицевые. Гнездится в России. Птица очень мелкая. Держится: лес и города и посёлки. Основная окраска зелёная и жёлтая. Клюв: тонкий.",
                "Беркут (Aquila chrysaetos) — Ястребиные. Гнездится в России. Птица крупная, с орла. Держится: лес и поля. Основная окраска бурая. Клюв: крючковатый.",
                "Авдотка (Burhinus oedicnemus) — Авдотковые. Гнездится в России. Птица размером с ворону. Держится: болота, водоёмы и поля. Основная окраска серая. Клюв: средний.",
            )
        templates.forEach { template ->
            assertTrue(isCatalogTemplateDescription(template))
            assertNull(handbookBlurb(template))
        }

        val withoutTraitsOrWiki =
            SpeciesIdentifierGuide.build(
                species = greatTit(),
                traits = emptyMap(),
                article = null,
            )
        assertTrue(withoutTraitsOrWiki.fieldMarks.isEmpty())
        assertFalse(
            withoutTraitsOrWiki.fieldMarks.any { mark ->
                mark.title.contains("Птица") || mark.detail.orEmpty().contains("Держится:")
            },
        )

        val fromTraits =
            SpeciesIdentifierGuide.build(
                species = greatTit(),
                traits = greatTitTraits(),
                article = null,
            )
        assertTrue(fromTraits.fieldMarks.isNotEmpty())
        fromTraits.fieldMarks.forEach { mark ->
            assertFalse(mark.title.contains("Птица очень мелкая"))
            assertFalse(mark.title.contains("Птица крупная"))
            assertFalse(mark.title.contains("Держится:"))
            assertFalse(mark.detail.orEmpty().contains("Держится:"))
        }
        assertTrue(fromTraits.fieldMarks.any { it.title.contains("Лес") || it.title.contains("Город") })
        assertFalse(fromTraits.fieldMarks.any { it.detail == "Основная окраска" })
        assertFalse(fromTraits.facts.any { it.label == "Размер" })
    }

    @Test
    fun length_readsLiveWikipediaWordingFromAppearanceOnly() {
        assertEquals("14–18 см", SpeciesIdentifierGuide.extractLengthCm("Длина тела составляет 14—18 см."))
        assertEquals("20–25 см", SpeciesIdentifierGuide.extractLengthCm("Скворец длиной 20—25 см."))
        assertEquals("13–17 см", SpeciesIdentifierGuide.extractLengthCm("Длина 13–17 см, масса 14–21 г."))
        assertEquals("14,6–23 см", SpeciesIdentifierGuide.extractLengthCm("Длина тела 14,6—23 см."))
        assertEquals("14,6 см", SpeciesIdentifierGuide.extractLengthCm("Длина тела составляет 14.6 см."))

        val article =
            SpeciesReferenceArticle(
                lead = "Птица городов.",
                sections =
                    listOf(
                        SpeciesWikiSection("Размножение", "Длина яйца составляет 2—3 см."),
                        SpeciesWikiSection("Внешний вид", "Длина тела составляет 14—18 см. Оперение бурое."),
                    ),
                sourceTitle = "Домовый воробей",
                sourceUrl = "https://ru.wikipedia.org/wiki/Домовый_воробей",
                language = "ru",
            )
        val content =
            SpeciesIdentifierGuide.build(
                species = greatTit(),
                traits = greatTitTraits(),
                article = article,
            )
        assertEquals("14–18 см", content.facts.first { it.label == "Размер" }.value)
    }

    @Test
    fun starlingComparison_keepsSourceWording() {
        assertEquals("со скворца", SpeciesIdentifierGuide.extractSizeComparison("Птица размером со скворца."))
        assertEquals("с скворца", SpeciesIdentifierGuide.extractSizeComparison("Птица размером с скворца."))
        assertEquals("с дрозда", SpeciesIdentifierGuide.extractSizeComparison("Птица размером с дрозда."))
    }

    @Test
    fun vocalizationSection_isTreatedAsSong() {
        val content =
            SpeciesIdentifierGuide.build(
                species = greatTit(),
                traits = greatTitTraits(),
                article =
                    SpeciesReferenceArticle(
                        lead = "Скворец.",
                        sections =
                            listOf(
                                SpeciesWikiSection(
                                    title = "Вокализация",
                                    body = "Песня включает свисты и скрипы. Часто слышно «сквор-сквор».",
                                ),
                            ),
                        sourceTitle = "Обыкновенный скворец",
                        sourceUrl = "https://ru.wikipedia.org/wiki/Обыкновенный_скворец",
                        language = "ru",
                    ),
            )
        assertTrue(content.song.orEmpty().contains("сквор-сквор"))
    }

    @Test
    fun englishArticle_doesNotShowEnglishSongOrCatalogColor() {
        val content =
            SpeciesIdentifierGuide.build(
                species = russetSparrow(),
                traits = russetSparrowTraits(),
                article =
                    SpeciesReferenceArticle(
                        lead = "The russet sparrow (Passer cinnamomeus) is a passerine bird.",
                        sections =
                            listOf(
                                SpeciesWikiSection(
                                    title = "Description",
                                    body = "The male has a chestnut crown and white cheeks.",
                                ),
                                SpeciesWikiSection(
                                    title = "Voice",
                                    body = "The song is a series of cheeps.",
                                ),
                            ),
                        sourceTitle = "Russet sparrow",
                        sourceUrl = "https://en.wikipedia.org/wiki/Russet_sparrow",
                        language = "en",
                    ),
            )
        assertNull(content.song)
        assertFalse(content.fieldMarks.any { it.detail == "Основная окраска" })
        assertFalse(content.fieldMarks.any { it.title.contains("Жёлтый") || it.title.contains("Коричневый") })
        assertTrue(content.fieldMarks.any { it.title.contains("Лес") || it.title.contains("Поле") })
    }

    @Test
    fun russetSparrow_usesRussianSubspeciesArticle() {
        val marks =
            SpeciesIdentifierGuide.fieldMarks(
                russetSparrowTraits(),
                liveRussetSparrowArticle(),
            )
        assertFalse(marks.any { it.detail == "Основная окраска" })
        assertTrue(marks.any { it.title.contains("щёк") || it.title.contains("Щёк") || it.title.contains("Щеки") })
        assertFalse(marks.any { it.detail.orEmpty().contains("Низ тела") })
        assertEquals(marks.mapNotNull { it.detail }.distinct().size, marks.mapNotNull { it.detail }.size)
        marks.filter { it.title.contains("полос") || it.title.contains("щёк") || it.title.contains("Щёк") }.forEach { mark ->
            val detail = mark.detail ?: return@forEach
            assertTrue(
                detail.contains("клюв") || detail.contains("глаз") || detail.contains("щек") || detail.contains("щёк"),
            )
        }
        assertTrue(
            SpeciesIllustrationSource.leadNamesThisSpecies(
                liveRussetSparrowArticle(),
                "Passer cinnamomeus",
            ),
        )
    }

    @Test
    fun songSectionTitle_isTreatedAsSong() {
        val content =
            SpeciesIdentifierGuide.build(
                species = robin(),
                traits = robinTraits(),
                article = liveRobinArticle(),
            )
        assertTrue(content.song.orEmpty().contains("красивых птичьих песен") || content.song.orEmpty().contains("Песня"))
        assertFalse(content.facts.any { it.label == "Клюв" })
    }

    @Test
    fun catalogBeak_hiddenWhenComparisonIsNotThisSpecies() {
        val bull =
            SpeciesIdentifierGuide.build(
                species = bullfinch(),
                traits = bullfinchTraits(),
                article = liveBullfinchArticle(),
            )
        val starlingContent =
            SpeciesIdentifierGuide.build(
                species = starling(),
                traits = starlingTraits(),
                article = liveStarlingArticle(),
            )
        assertFalse(bull.facts.any { it.label == "Клюв" })
        assertFalse(starlingContent.facts.any { it.label == "Клюв" })
        assertFalse(bull.facts.any { it.value.contains("как у синицы") })
        assertFalse(starlingContent.facts.any { it.value.contains("как у синицы") })
    }

    @Test
    fun predatorBeak_keptForOspreyAndBarnOwl() {
        val osprey =
            SpeciesIdentifierGuide.build(
                species =
                    Species(
                        id = "osprey",
                        scientificName = "Pandion haliaetus",
                        commonNameRu = "Скопа",
                        ebirdCode = "osprey",
                        familyRu = "Скопиные",
                        orderName = "Accipitriformes",
                        breedingStatus = BreedingStatus.NESTING,
                        descriptionShort = "Скопа (Pandion haliaetus) — Скопиные. Гнездится в России. Птица крупная, с орла.",
                    ),
                traits = mapOf(SpeciesTraitLabels.BEAK_KEY to setOf("hooked")),
                article = null,
            )
        val owl =
            SpeciesIdentifierGuide.build(
                species =
                    Species(
                        id = "webowl1",
                        scientificName = "Tyto alba",
                        commonNameRu = "Сипуха",
                        ebirdCode = "webowl1",
                        familyRu = "Сипуховые",
                        orderName = "Strigiformes",
                        breedingStatus = BreedingStatus.NESTING,
                        descriptionShort = "Сипуха (Tyto alba) — Сипуховые. Гнездится в России. Птица размером с ворону.",
                    ),
                traits = mapOf(SpeciesTraitLabels.BEAK_KEY to setOf("hooked")),
                article = null,
            )
        assertEquals("Крючковатый, как у хищника", osprey.facts.first { it.label == "Клюв" }.value)
        assertEquals("Крючковатый, как у хищника", owl.facts.first { it.label == "Клюв" }.value)
    }

    @Test
    fun treeSparrow_doesNotUseNeighborColorOrNegation() {
        val marks =
            SpeciesIdentifierGuide.fieldMarks(
                treeSparrowTraits(),
                liveTreeSparrowArticle(),
            )
        assertFalse(marks.any { it.title == "Чёрная грудь" })
        assertFalse(marks.any { it.detail.orEmpty().contains("не захватывает") })
        assertFalse(marks.any { it.title.contains("брюш") && it.detail.orEmpty().contains("Горло") })
        marks.forEach { mark ->
            assertFalse(mark.detail.orEmpty().contains("Горло и уздечка"))
        }
    }

    @Test
    fun liveWikipedia_fieldMarksStayAdultAndReadable() {
        val cases =
            listOf(
                LiveCase("Большая синица", greatTit(), greatTitTraits(), liveGreatTitArticle()),
                LiveCase("Лазоревка", blueTit(), blueTitTraits(), liveBlueTitArticle()),
                LiveCase("Снегирь", bullfinch(), bullfinchTraits(), liveBullfinchArticle()),
                LiveCase("Зарянка", robin(), robinTraits(), liveRobinArticle()),
                LiveCase("Домовый воробей", houseSparrow(), houseSparrowTraits(), liveHouseSparrowArticle()),
                LiveCase("Скворец", starling(), starlingTraits(), liveStarlingArticle()),
                LiveCase("Полевой воробей", treeSparrow(), treeSparrowTraits(), liveTreeSparrowArticle()),
            )
        cases.forEach { case ->
            val marks =
                SpeciesIdentifierGuide.fieldMarks(case.traits, case.article)
            assertTrue("${case.name}: пустой блок", marks.isNotEmpty())
            marks.mapNotNull { it.detail }.forEach { detail ->
                assertFalse("${case.name}: вторая строка с «И …» «$detail»", detail.startsWith("И "))
            }
            marks.mapNotNull { it.detail }.forEach { detail ->
                assertFalse("${case.name}: обрывок падежа «$detail»", detail.matches(Regex("[А-ЯЁ]?[а-яё]+ого")))
            }
            marks.forEach { mark ->
                val detail = mark.detail.orEmpty()
                assertFalse("${case.name}: молодые в «${mark.title}»", mark.title.contains("Бур") && mark.title.contains("шапоч"))
                assertFalse("${case.name}: отрицание в заголовке", mark.title.contains("нет", ignoreCase = true))
                assertFalse("${case.name}: отрицание во второй строке «$detail»", detail.contains("Отсутств") || detail.contains("нет"))
                assertFalse("${case.name}: молодые во второй строке «$detail»", detail.contains("птенц") || detail.contains("молод"))
                if (detail.isNotBlank()) {
                    assertTrue("${case.name}: вторая строка со строчной «$detail»", detail.first().isUpperCase())
                    assertFalse("${case.name}: обрывок «$detail»", detail.startsWith("открытых"))
                }
            }
        }

        val tit = SpeciesIdentifierGuide.fieldMarks(greatTitTraits(), liveGreatTitArticle())
        assertEquals("Чёрная шапочка", tit[0].title)
        assertTrue(tit[0].detail.orEmpty().contains("синим металлическим блеском"))
        assertEquals("Жёлтое брюшко и галстук", tit[1].title)
        assertFalse(tit.any { it.title.contains("Бурая шапочка") })
        assertTrue(tit[2].detail.orEmpty().startsWith("Встречается на открытых участках"))
        assertFalse(tit[2].detail.orEmpty().startsWith("Открытых"))

        val pheasant = SpeciesIdentifierGuide.fieldMarks(pheasantTraits(), livePheasantArticle())
        assertFalse(pheasant.any { it.detail == "Основная окраска" })
        assertTrue(pheasant.any { it.title == "Зелёная голова" && it.detail == "С чёрно-фиолетовым отливом внизу" })

        val blue = SpeciesIdentifierGuide.fieldMarks(blueTitTraits(), liveBlueTitArticle())
        assertTrue(blue.any { it.title.contains("шапочка") })
        assertTrue(blue.any { it.title == "Синяя полоса" && it.detail == "Проходит вокруг шеи" })
        assertFalse(blue.any { it.title == "Синяя полоса" && it.detail.isNullOrBlank() })
        assertFalse(blue.any { it.detail.orEmpty().startsWith("Населяя") })
        assertFalse(blue.any { it.detail.orEmpty().contains("полосками") })
        assertFalse(blue.any { it.detail.orEmpty().contains("Отсутств") })
        assertFalse(blue.any { it.title.contains("Голубая шапочка") && it.detail.orEmpty().contains("Отсутств") })

        val bull = SpeciesIdentifierGuide.fieldMarks(bullfinchTraits(), liveBullfinchArticle())
        assertFalse(bull.any { it.title.contains("шапочка", ignoreCase = true) })
        assertTrue(bull.any { it.title.contains("голова") })
        assertFalse(bull.any { it.detail.orEmpty().contains("Буровато") })
        assertFalse(bull.any { it.detail.orEmpty().contains("бореальный") || it.title.contains("бореальный") })

        val robinMarks = SpeciesIdentifierGuide.fieldMarks(robinTraits(), liveRobinArticle())
        assertFalse(robinMarks.joinToString { it.title }, robinMarks.any { it.title == "Белая грудь" })
        assertEquals("Рыжая грудь", robinMarks[0].title)
        assertTrue(
            robinMarks.joinToString { "${it.title} / ${it.detail}" },
            robinMarks.any { it.title.contains("груд") && it.title.contains("Рыж") },
        )

        val sparrow = SpeciesIdentifierGuide.fieldMarks(houseSparrowTraits(), liveHouseSparrowArticle())
        assertFalse(sparrow.any { it.title == "Чёрное пятно" })
        assertFalse(sparrow.any { it.title == "Серая грудь" })
        assertFalse(sparrow.any { it.detail.orEmpty().contains("Ушная") || it.detail.orEmpty().contains("ушная") })
        assertFalse(sparrow.any { it.detail.orEmpty().contains("Охватывающ") })
        assertTrue(sparrow.any { it.title.contains("галстук") || it.title.contains("щёк") || it.title.contains("Щёк") })

        val starlingMarks = SpeciesIdentifierGuide.fieldMarks(starlingTraits(), liveStarlingArticle())
        assertFalse(starlingMarks.any { it.title == "Белая грудь" })
        assertFalse(starlingMarks.any { it.detail.orEmpty().contains("как правило") })
        assertFalse(starlingMarks.any { it.detail.orEmpty().startsWith("Встречается высоко") })
        starlingMarks.mapNotNull { it.detail }.forEach { detail ->
            assertFalse(detail.endsWith("лазоревк"))
            assertTrue(detail.last().isLetter() || detail.last() == 'ё')
        }
    }

    private fun greatTit(): Species =
        Species(
            id = "gretit1",
            scientificName = "Parus major",
            commonNameRu = "Большая синица",
            ebirdCode = "gretit1",
            familyRu = "Синицевые",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort =
                "Большая синица (Parus major) — Синицевые. Гнездится в России. " +
                    "Птица очень мелкая. Держится: лес и города и посёлки. " +
                    "Основная окраска зелёная и жёлтая. Клюв: тонкий.",
        )

    private fun greatTitTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.SIZE_KEY to setOf("tiny"),
            SpeciesTraitLabels.HABITAT_KEY to setOf("forest", "urban"),
            SpeciesTraitLabels.COLOR_KEY to setOf("green", "yellow"),
            SpeciesTraitLabels.BEAK_KEY to setOf("thin"),
        )

    private fun greatTitArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead =
                "Большая синица выделяется чёрной головой и шеей, бросающимися в глаза белыми щеками, " +
                    "оливковым верхом и жёлтым низом.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Внешний вид",
                        body =
                            "Подвижная, вертлявая птица. Самая крупная синица в Европе — размером примерно с воробья; " +
                                "имеет достаточно длинный хвост. Длина 13–17 см, масса 14–21 г, размах крыльев 22–26 см. " +
                                "Имеет довольно яркое оперение, среди других птиц выделяясь прежде всего ярко-жёлтым брюшком " +
                                "с «галстуком» — широкой чёрной полосой от груди до гузки. " +
                                "Верх головы, или шапочка, чёрный с синим металлическим блеском. Щёки белые. " +
                                "На затылке желтовато-белое пятно. " +
                                "Молодые птицы похожи на самок, однако шапочка у них скорее буроватая либо буровато-оливковая, " +
                                "а пятно на затылке маленькое и расплывчатое.",
                    ),
                    SpeciesWikiSection(
                        title = "Пение",
                        body =
                            "Большая синица обладает богатым голосовым репертуаром — специалисты выделяют до 40 вариаций. " +
                                "Песня — громкий перезвон «ци-ци-ци-пи», «ин-чи-ин-чи», крик — звонкое «пинь-пинь-чрррж». " +
                                "Весной однообразная песня «зин-зи-вер», «зинь-зинь».",
                    ),
                    SpeciesWikiSection(
                        title = "Места обитания",
                        body =
                            "В гнездовой период населяет леса самых разных типов, чаще всего лиственные и смешанные, " +
                                "где встречается на открытых участках, опушках, вдоль речных долин и по берегам озёр.",
                    ),
                ),
            sourceTitle = "Большая синица",
            sourceUrl = "https://ru.wikipedia.org/wiki/Большая_синица",
            language = "ru",
        )

    private data class LiveCase(
        val name: String,
        val species: Species,
        val traits: Map<String, Set<String>>,
        val article: SpeciesReferenceArticle,
    )

    private fun liveGreatTitArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead = "Большая синица.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Внешний вид",
                        body =
                            "Подвижная, вертлявая птица. Самая крупная синица в Европе — размером примерно с воробья; " +
                                "имеет достаточно длинный хвост. Длина 13—17 см, масса 14—21 г, размах крыльев 22—26 см. " +
                                "Имеет довольно яркое оперение, среди других птиц выделяясь прежде всего ярко-жёлтым брюшком " +
                                "с «галстуком» — широкой чёрной полосой от груди до гузки. " +
                                "Верх головы, или шапочка, чёрный с синим металлическим блеском. Щёки белые. " +
                                "На затылке желтовато-белое пятно. Вокруг шеи чёрная полоса-ошейник, горло и грудь чёрные " +
                                "с небольшим голубоватым отливом. " +
                                "Самки похожи на самцов, однако в целом немного более тусклые. " +
                                "Молодые птицы похожи на самок, однако шапочка у них скорее буроватая либо буровато-оливковая, " +
                                "а пятно на затылке маленькое и расплывчатое.",
                    ),
                    SpeciesWikiSection(
                        title = "Места обитания",
                        body =
                            "В гнездовой период населяет леса самых разных типов, чаще всего лиственные и смешанные, " +
                                "где встречается на открытых участках, опушках, вдоль речных долин и по берегам озёр.",
                    ),
                ),
            sourceTitle = "Большая синица",
            sourceUrl = "https://ru.wikipedia.org/wiki/Большая_синица",
            language = "ru",
        )

    private fun blueTit(): Species =
        Species(
            id = "blutit",
            scientificName = "Cyanistes caeruleus",
            commonNameRu = "Лазоревка",
            ebirdCode = "blutit",
            familyRu = "Синицевые",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort =
                "Лазоревка (Cyanistes caeruleus) — Синицевые. Гнездится в России. " +
                    "Птица очень мелкая. Держится: лес и города и посёлки. Основная окраска синяя и жёлтая. Клюв: тонкий.",
        )

    private fun blueTitTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.HABITAT_KEY to setOf("forest", "urban"),
            SpeciesTraitLabels.COLOR_KEY to setOf("blue", "yellow"),
            SpeciesTraitLabels.BEAK_KEY to setOf("thin"),
        )

    private fun liveBlueTitArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead = "Обыкновенная лазоревка.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Описание",
                        body =
                            "Мелкая синица с коротким тонким клювом и относительно коротким хвостом. " +
                                "Размерами значительно уступает большой синице, однако немного крупнее московки — " +
                                "длина тела 11—12 см, масса 7,5—14,7 г. В окрасе заметно отличается от других видов синиц, " +
                                "прежде всего, сине-лазоревой шапочкой и тёмно-синими тонкими полосками по обеим сторонам клюва, " +
                                "которые проходят через глаза и далее смыкаются на затылке. Ещё одна тёмно-синяя полоса проходит " +
                                "вокруг шеи, образуя подобие ошейника. Щёчки и лоб белые; затылок, крылья и хвост голубовато-синие. " +
                                "Самки в среднем несколько менее контрастные, чем самцы, однако в остальном ничем от них не отличаются. " +
                                "У молодых птиц окраска более тусклая, в целом желтовато-зелёная. " +
                                "Голубая шапочка отсутствует, верх головы и щёчки серовато-бурые, лоб, брови и затылок бледно-жёлтые.",
                    ),
                    SpeciesWikiSection(
                        title = "Место обитания",
                        body =
                            "Населяя достаточно обширную область с разнообразными ландшафтами, лазоревка приспособилась " +
                                "к широкому спектру биотопов, общим признаком которых служит наличие лиственных пород деревьев. " +
                                "В Европе наибольшей численности достигает в лиственных либо смешанных лесах, обычно с доминированием дуба и берёзы. " +
                                "При этом встречается как в глубине леса, так и на его окраинах, опушках, в небольших рощах, " +
                                "поросших ивой поймах рек, лесопосадках, садах и парках, и даже пустошах с редкими деревьями.",
                    ),
                ),
            sourceTitle = "Обыкновенная лазоревка",
            sourceUrl = "https://ru.wikipedia.org/wiki/Обыкновенная_лазоревка",
            language = "ru",
        )

    private fun bullfinch(): Species =
        Species(
            id = "eurbul",
            scientificName = "Pyrrhula pyrrhula",
            commonNameRu = "Обыкновенный снегирь",
            ebirdCode = "eurbul",
            familyRu = "Вьюрковые",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort =
                "Обыкновенный снегирь (Pyrrhula pyrrhula) — Вьюрковые. Гнездится в России. " +
                    "Птица размером с воробья. Держится: лес и поля. Основная окраска жёлтая и зелёная. Клюв: тонкий.",
        )

    private fun bullfinchTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.HABITAT_KEY to setOf("forest", "field"),
            SpeciesTraitLabels.COLOR_KEY to setOf("yellow", "green"),
            SpeciesTraitLabels.BEAK_KEY to setOf("thin"),
        )

    private fun liveBullfinchArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead = "Снегирь.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Описание",
                        body =
                            "Птица мелких размеров, чуть больше воробья. Голова сверху, вокруг клюва и глаз — чёрная. " +
                                "Маховые и рулевые перья тоже чёрные, с синим металлическим отливом. Поясница и подхвостье — белые. " +
                                "Спина, плечи и зашеек у самца серые. Щёки, шея снизу, брюхо и бока — красные. " +
                                "Оперение птенцов преимущественно охристо-коричневого цвета. " +
                                "«Чёрной шапочки», как у взрослых особей, на голове у птенцов нет. " +
                                "У самцов снегирей грудка розовато-красного цвета, у самок — буровато-серого.",
                    ),
                    SpeciesWikiSection(
                        title = "Распространение и места обитания",
                        body =
                            "Евроазиатский бореальный лесной вид. Снегири населяют всю Европу, Переднюю Азию, Восточную Азию, " +
                                "включая Сибирь, Камчатку, а также Японию. " +
                                "Снегирь живёт в лесах с густым подлеском, также его можно встретить в садах и парках городов " +
                                "(особенно во время кочёвок).",
                    ),
                ),
            sourceTitle = "Снегирь",
            sourceUrl = "https://ru.wikipedia.org/wiki/Снегирь",
            language = "ru",
        )

    private fun robin(): Species =
        Species(
            id = "eurrob1",
            scientificName = "Erithacus rubecula",
            commonNameRu = "Зарянка",
            ebirdCode = "eurrob1",
            familyRu = "Мухоловковые",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort =
                "Зарянка (Erithacus rubecula) — Мухоловковые. Гнездится в России. " +
                    "Птица очень мелкая. Держится: лес и города и посёлки. Основная окраска бурая. Клюв: тонкий.",
        )

    private fun robinTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.HABITAT_KEY to setOf("forest", "urban"),
            SpeciesTraitLabels.COLOR_KEY to setOf("orange", "brown"),
            SpeciesTraitLabels.BEAK_KEY to setOf("thin"),
        )

    private fun liveRobinArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead = "Зарянка.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Описание",
                        body =
                            "Зарянки окрашены сверху в серо-зеленоватый цвет. У этой птицы белое брюхо, рыжие лоб, горло, " +
                                "грудь и бока головы. Птица относительно длинноногая. " +
                                "Молодые особи имеют пятнистую коричнево-белую окраску с постепенно появляющимися оранжевыми пятнами.",
                    ),
                    SpeciesWikiSection(
                        title = "Места обитания",
                        body =
                            "Влажные лиственные и смешанные леса с густым подлеском, парки, заросшие кустарниками сады, " +
                                "предпочитает близость воды.",
                    ),
                    SpeciesWikiSection(
                        title = "Песня",
                        body =
                            "Самцы начинают петь рано утром, открывая концерт после горихвостки-чернушки вместе с чёрным дроздом. " +
                                "Вечером поют даже в сумерках. Песня звенящая и является одной из самых красивых птичьих песен.",
                    ),
                ),
            sourceTitle = "Зарянка",
            sourceUrl = "https://ru.wikipedia.org/wiki/Зарянка",
            language = "ru",
        )

    private fun houseSparrow(): Species =
        Species(
            id = "houspa",
            scientificName = "Passer domesticus",
            commonNameRu = "Домовый воробей",
            ebirdCode = "houspa",
            familyRu = "Воробьиные",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort =
                "Домовый воробей (Passer domesticus) — Воробьиные. Гнездится в России. " +
                    "Птица размером с воробья. Держится: города и посёлки и поля. Основная окраска бурая и чёрная. Клюв: средний.",
        )

    private fun houseSparrowTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.HABITAT_KEY to setOf("urban", "field"),
            SpeciesTraitLabels.COLOR_KEY to setOf("brown", "black"),
            SpeciesTraitLabels.BEAK_KEY to setOf("medium"),
        )

    private fun russetSparrow(): Species =
        Species(
            id = "russpa2",
            scientificName = "Passer cinnamomeus",
            commonNameRu = "Настоящие воробьи",
            ebirdCode = "russpa2",
            familyRu = "Воробьиные",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort =
                "Настоящие воробьи (Passer cinnamomeus) — Воробьиные. Гнездится в России. " +
                    "Птица размером с воробья. Держится: лес и поля. Основная окраска чёрная. Клюв: тонкий.",
        )

    private fun russetSparrowTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.HABITAT_KEY to setOf("forest", "field"),
            SpeciesTraitLabels.COLOR_KEY to setOf("black"),
            SpeciesTraitLabels.BEAK_KEY to setOf("thin"),
        )

    private fun liveRussetSparrowArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead =
                "Рыжий воробей (лат. Passer cinnamomeus rutilans) — птица семейства воробьиных. " +
                    "Подвид Passer cinnamomeus.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Внешний вид",
                        body =
                            "Размерами и окраской напоминает полевого воробья. Для вида характерен половой диморфизм. " +
                                "Длина крыла у взрослых особей обычно составляет 70—74 мм. У самца верх головы и спина коричнево-рыжие, " +
                                "щёки белые, горло и полоска от клюва к глазу чёрные. Низ тела серовато-белый. " +
                                "Самка окрашена более скромно: верх тела у неё серовато-бурый, низ светло-серый.",
                    ),
                ),
            sourceTitle = "Рыжий воробей",
            sourceUrl = "https://ru.wikipedia.org/wiki/Рыжий_воробей",
            language = "ru",
        )

    private fun liveHouseSparrowArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead = "Домовый воробей.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Внешний вид",
                        body =
                            "Длина тела составляет 14—18 см, масса — 21—37 г. Общая окраска оперения — сверху коричневато-бурая, " +
                                "ржавчинного цвета с чёрными пятнами, снизу беловатая или серая. Щёки белые, ушная область бледно-серая. " +
                                "Крылья с желтовато-белой поперечной полосой. Самец отличается от самки наличием большого чёрного пятна " +
                                "(«галстука»), охватывающего подбородок, горло, зоб и верхнюю часть груди, а также тёмно-серым " +
                                "(а не тёмно-бурым) верхом головы. У самки голова и горло серые, а над глазом имеется бледная серо-жёлтая полоса.",
                    ),
                ),
            sourceTitle = "Домовый воробей",
            sourceUrl = "https://ru.wikipedia.org/wiki/Домовый_воробей",
            language = "ru",
        )

    private fun starling(): Species =
        Species(
            id = "eursta",
            scientificName = "Sturnus vulgaris",
            commonNameRu = "Обыкновенный скворец",
            ebirdCode = "eursta",
            familyRu = "Скворцовые",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort =
                "Обыкновенный скворец (Sturnus vulgaris) — Скворцовые. Гнездится в России. " +
                    "Птица размером с воробья. Держится: лес и поля. Основная окраска чёрная и белая. Клюв: тонкий.",
        )

    private fun starlingTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.HABITAT_KEY to setOf("forest", "field"),
            SpeciesTraitLabels.COLOR_KEY to setOf("black", "white"),
            SpeciesTraitLabels.BEAK_KEY to setOf("thin"),
        )

    private fun liveStarlingArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead = "Обыкновенный скворец.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Описание",
                        body =
                            "Небольшая птица длиной 20—25 см, размахом крыльев около 34—42 см и массой 60—90 г. " +
                                "Оперение темени, задней части шеи, грудки и спины у самок и самцов взрослых птиц не отличается " +
                                "друг от друга: чёрные перья с металлическим блеском, который может иметь фиолетовый, зеленоватый, " +
                                "синеватый или бронзовый оттенок. В зимнее время, когда кончики перьев истачиваются, на теле появляются " +
                                "многочисленные белые либо кремовые крапинки, более крупные на грудке и внешней части крыльев и мелкие на голове. " +
                                "У молодых птиц глянец на теле не столь ярко выражен.",
                    ),
                    SpeciesWikiSection(
                        title = "Места обитания",
                        body =
                            "В выборе биотопов достаточно толерантен, при этом, как правило, не встречается высоко в горах, " +
                                "и держится вблизи от водоёмов. Для кормёжки отдаёт предпочтение открытым травянистым пространствам, " +
                                "в том числе модифицированным в результате человеческой деятельности. " +
                                "Хорошо уживается на окраинах населённых пунктов и в сельской местности вблизи от ферм и пастбищ, " +
                                "на территории городов держится возле парков, лесопарков и аллей с большим количеством деревьев.",
                    ),
                ),
            sourceTitle = "Обыкновенный скворец",
            sourceUrl = "https://ru.wikipedia.org/wiki/Обыкновенный_скворец",
            language = "ru",
        )

    private fun treeSparrow(): Species =
        Species(
            id = "eutspa",
            scientificName = "Passer montanus",
            commonNameRu = "Полевой воробей",
            ebirdCode = "eutspa",
            familyRu = "Воробьиные",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort =
                "Полевой воробей (Passer montanus) — Воробьиные. Гнездится в России. " +
                    "Птица размером с воробья. Держится: лес и поля. Основная окраска чёрная. Клюв: тонкий.",
        )

    private fun treeSparrowTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.HABITAT_KEY to setOf("forest", "field"),
            SpeciesTraitLabels.COLOR_KEY to setOf("black"),
            SpeciesTraitLabels.BEAK_KEY to setOf("thin"),
        )

    private fun liveTreeSparrowArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead =
                "Полевой воробей отличается от домового коричневой шапочкой.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Описание",
                        body =
                            "Мелкий, изящный воробей. Длина тела 12,5 — 14 см. Имеет внешнее сходство с самцом домового воробья, " +
                                "с которым его объединяют буровато-рыжая спина с широкими чёрными полосками, беловатое брюхо, " +
                                "чёрные горло и уздечка, а также белая полоса на крыле. Верх головы и затылок каштанового цвета, " +
                                "щёки белые с отчётливым чёрным пятном на кроющих уха. Передняя часть шеи («нагрудник») тоже чёрная, " +
                                "однако в отличие от домового воробья пятно не такое большое и не захватывает грудь. " +
                                "Поясница и надхвостье охристо-бурые. Брюхо серовато-белое.",
                    ),
                ),
            sourceTitle = "Полевой воробей",
            sourceUrl = "https://ru.wikipedia.org/wiki/Полевой_воробей",
            language = "ru",
        )

    private fun pheasantTraits(): Map<String, Set<String>> =
        mapOf(
            SpeciesTraitLabels.HABITAT_KEY to setOf("forest", "field"),
            SpeciesTraitLabels.COLOR_KEY to setOf("brown"),
            SpeciesTraitLabels.BEAK_KEY to setOf("medium"),
        )

    private fun livePheasantArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead =
                "Обыкновенный фазан (лат. Phasianus colchicus) — вид птиц из семейства Phasianidae.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Общая характеристика",
                        body =
                            "Длина тела до 85 см, масса до 1,7—2,0 кг. Самцы крупнее самок. " +
                                "На голове обыкновенного фазана, в отличие от остальных родов фазанов, остаётся неоперённым лишь кольцо вокруг глаз. " +
                                "Самцы окрашены ярко, окраска довольно изменчива. У северных форм голова и шея самца золотисто-зелёного цвета " +
                                "с чёрно-фиолетовым отливом внизу. Голое кольцо вокруг глаз красное. Самка — тускло-коричневая, серо-песочная, " +
                                "с чёрно-бурыми пятнами и чёрточками.",
                    ),
                ),
            sourceTitle = "Обыкновенный фазан",
            sourceUrl = "https://ru.wikipedia.org/wiki/Обыкновенный_фазан",
            language = "ru",
        )
}
