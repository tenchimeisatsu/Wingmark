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
            "Широкой чёрной полосой от груди до гузки",
            content.fieldMarks[1].detail,
        )
        assertEquals("Лес и опушка, город и парк", content.fieldMarks[2].title)
        assertTrue(content.fieldMarks[2].detail.orEmpty().startsWith("открытых участках"))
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

        assertEquals(listOf("Размер", "Статус"), content.facts.map { it.label })
        assertEquals("Мельче воробья", content.facts.first { it.label == "Размер" }.value)
        assertTrue(content.fieldMarks.any { it.title.contains("Зелёный") })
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
        assertTrue(fromTraits.fieldMarks.any { it.title.contains("Зелёный") || it.title.contains("Жёлтый") })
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
                                "На затылке желтовато-белое пятно.",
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
}
