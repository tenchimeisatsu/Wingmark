package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
        assertEquals(
            "Текст сокращён · русская Wikipedia, статья «Большая синица» · CC BY-SA 4.0",
            SpeciesFieldGuide.sourceLine(short),
        )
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
        assertEquals(
            "Текст сокращён · русская Wikipedia, статья «Great tit» · CC BY-SA 4.0",
            SpeciesFieldGuide.sourceLine(article),
        )
        assertNull(SpeciesFieldGuide.reading(article))
    }

    @Test
    fun reading_greatTit_usesLeadAndLifeChapters() {
        val reading = SpeciesFieldGuide.reading(greatTitArticle())
        assertNotNull(reading)
        val content = reading!!

        assertTrue(content.lead.contains("Обитает на всей территории Европы"))
        assertTrue(content.lead.contains("неперелётные") || content.lead.contains("неперелетные"))
        assertFalse(content.lead.contains("лат."))
        assertFalse(content.lead.contains("чёрной головой") || content.lead.contains("черной головой"))

        assertEquals(
            listOf("Где живёт", "Чем кормится", "Гнездо и птенцы", "Рядом с человеком"),
            content.chapters.map { it.title },
        )
        val habitat = content.chapters.first { it.title == "Где живёт" }.body
        assertTrue(habitat.contains("лиственные и смешанные"))
        assertFalse(habitat.contains("ци-ци-ци"))

        val diet = content.chapters.first { it.title == "Чем кормится" }.body
        assertTrue(diet.contains("беспозвоночн") || diet.contains("гусениц"))
        assertTrue(diet.contains("семен") || diet.contains("кормуш") || diet.contains("Осенью"))

        val nest = content.chapters.first { it.title == "Гнездо и птенцы" }.body
        assertTrue(nest.contains("дупл") || nest.contains("гнезд"))
        assertTrue(nest.contains("яиц") || nest.contains("птенц") || nest.contains("кладк"))

        val human = content.chapters.first { it.title == "Рядом с человеком" }.body
        assertTrue(human.contains("садах") || human.contains("парк") || human.contains("подкорм"))

        content.chapters.forEach { chapter ->
            assertFalse(chapter.title == "Как выглядит")
            assertFalse(chapter.title == "Пение")
            assertFalse(chapter.body.contains("Птица размером"))
            assertTrue(chapter.body.length <= 520)
        }
        assertEquals("Большая синица", content.sourceTitle)
    }

    @Test
    fun reading_auklet_usesRangeWhenHabitatMissing() {
        val reading = SpeciesFieldGuide.reading(aukletArticle())
        assertNotNull(reading)
        val content = reading!!

        assertTrue(content.lead.contains("небольшая морская птица"))
        assertTrue(content.lead.contains("Единственный представитель рода"))
        assertEquals(
            listOf("Где встречается", "Чем кормится", "Гнездо и птенцы", "Повадки"),
            content.chapters.map { it.title },
        )
        assertTrue(content.chapters[0].body.contains("Камчатк") || content.chapters[0].body.contains("Алеут"))
        assertTrue(content.chapters[1].body.contains("зоопланктон"))
        assertTrue(content.chapters[3].body.contains("в море") || content.chapters[3].body.contains("закат"))
        assertFalse(content.chapters.any { it.body.contains("Клюв короткий") })
    }

    @Test
    fun splitSentences_keepsGeographicAbbreviations() {
        val sentences =
            SpeciesFieldGuide.splitSentences(
                "Гнездится от Аляски до 27° с. ш., полуострова Калифорния. " +
                    "Колонии расположены южнее 57° с. ш. " +
                    "Отмечена до 68° с. ш. и 40° в. д., южнее 12° ю. ш.",
            )
        assertEquals(3, sentences.size)
        assertTrue(sentences[0].contains("27° с. ш."))
        assertTrue(sentences[1].contains("57° с. ш."))
        assertTrue(sentences[2].contains("68° с. ш."))
        assertTrue(sentences[2].contains("40° в. д."))
        assertTrue(sentences[2].contains("12° ю. ш."))
        assertFalse(sentences.any { it.endsWith("с.") || it == "ш." })
    }

    @Test
    fun reading_liveGreatTit_keepsNestAndHumanMeaning() {
        val reading = SpeciesFieldGuide.reading(liveGreatTitArticle())
        assertNotNull(reading)
        val content = reading!!

        val nest = content.chapters.first { it.title == "Гнездо и птенцы" }.body
        assertTrue(nest.contains("дупл"))
        assertTrue(nest.contains("1,5") || nest.contains("высоте"))
        assertTrue(nest.contains("5—12") || nest.contains("полная кладка") || nest.contains("яиц"))
        assertTrue(nest.contains("птенц") || nest.contains("потомств"))
        assertFalse(nest.contains("сезон размножения"))
        assertFalse(nest.contains("коррелирует"))
        assertFalse(nest.contains("Израиле"))

        val human = content.chapters.first { it.title == "Рядом с человеком" }.body
        assertTrue(human.contains("город") || human.contains("садах") || human.contains("парк"))
        assertTrue(human.contains("садах") || human.contains("парк") || human.contains("пригород"))
        assertFalse(human.contains("антропогенного происхождения"))
        assertFalse(human.startsWith("Как и все синицы, гнездится в дуплах"))
    }

    @Test
    fun reading_liveAuklet_keepsLatitudeAndVagrancy() {
        val reading = SpeciesFieldGuide.reading(liveAukletArticle())
        assertNotNull(reading)
        val content = reading!!
        val range = content.chapters.first { it.title == "Где встречается" }.body

        assertTrue(range.contains("27° с. ш."))
        assertTrue(range.contains("57° с. ш."))
        assertFalse(range.contains("57° с.") && !range.contains("57° с. ш."))
        assertFalse(range.trimEnd().endsWith("57° с."))
        assertTrue(range.contains("Камчатк"))
        assertTrue(range.contains("Курил"))
    }

    @Test
    fun reading_skipsMissingArticleAndCatalogTemplate() {
        assertNull(SpeciesFieldGuide.reading(null))
        val emptyRussian =
            SpeciesReferenceArticle(
                lead = "",
                sections = emptyList(),
                sourceTitle = "Пеночки",
                sourceUrl = "https://ru.wikipedia.org/wiki/Пеночки",
                language = "ru",
            )
        assertNull(SpeciesFieldGuide.reading(emptyRussian))
        assertNull(
            handbookBlurb(
                "Пеночки (Phylloscopus examinandus) — Пеночковые. Гнездится в России. " +
                    "Птица размером с воробья. Держится: лес. Основная окраска зелёная. Клюв: тонкий.",
            ),
        )
    }

    private fun greatTitArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead =
                "Больша́я сини́ца, или больша́к (лат. Parus major), — широко распространённая птица из семейства синицевых, " +
                    "отряда воробьинообразных. Обитает на всей территории Европы, Ближнего Востока, Центральной и Северной Азии, " +
                    "в некоторых районах Северной Африки. В дикой природе встречается в разнообразных лесах, обычно на открытых участках, " +
                    "опушках, по берегам водоёмов. Это, как правило, неперелётные птицы, и большинство больших синиц не мигрирует, " +
                    "кроме очень суровых зим. Обычно в этот вид включается множество подвидов. Большая синица остаётся самым крупным " +
                    "и наиболее многочисленным из всех встречающихся видов рода синицы, в частности в России. " +
                    "Синица выделяется чёрной головой и шеей, бросающимися в глаза белыми щеками, оливковым верхом и жёлтым низом.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Внешний вид",
                        body = "Верх головы, или шапочка, чёрный с синим металлическим блеском. Щёки белые.",
                    ),
                    SpeciesWikiSection(
                        title = "Пение",
                        body = "Песня — громкий перезвон «ци-ци-ци-пи». Весной однообразная песня «зин-зи-вер».",
                    ),
                    SpeciesWikiSection(
                        title = "Места обитания",
                        body =
                            "В гнездовой период населяет леса самых разных типов, чаще всего лиственные и смешанные, " +
                                "где встречается на открытых участках, опушках, вдоль речных долин и по берегам озёр. " +
                                "В Европе наибольшей численности достигает в зрелых дубовых лесах, где имеется изобилие пустот в деревьях. " +
                                "В Сибири гнездится по окраинам тайги, как правило не далее 10—15 км от жилья человека. " +
                                "Образование городов и хозяйственная деятельность человека благоприятно сказалась на распространении этой птицы — " +
                                "вырубка лесов способствовала увеличению подходящих мест для гнездовий, а зимняя подкормка помогает перенести неурожайные годы. " +
                                "Синица охотно селится в садах, парках (в том числе и городских), садоводствах, по окраинам полей.",
                    ),
                    SpeciesWikiSection(
                        title = "Размножение",
                        body =
                            "Моногамна или изредка полигамна, многие пары сохраняются несколько лет подряд. " +
                                "На большей части ареала сезон размножения продолжается с конца января по сентябрь. " +
                                "Для гнезда чаще всего выбирается дупло дерева на высоте 1,5—5 м от земли. " +
                                "В сезон обычно две кладки. Полная кладка состоит из 5—12 яиц. " +
                                "Потомство вскармливают оба родителя.",
                    ),
                    SpeciesWikiSection(
                        title = "Питание",
                        body =
                            "В период размножения питается мелкими беспозвоночными и их личинками, уничтожая большое количество лесных вредителей. " +
                                "Его основу в этот период составляют гусеницы бабочек, пауки, долгоносики и другие жуки. " +
                                "Осенью и зимой возрастает роль разнообразных растительных кормов, в том числе семян европейского бука и лещины. " +
                                "Часто посещает птичьи кормушки, где кормится семечками подсолнуха.",
                    ),
                ),
            sourceTitle = "Большая синица",
            sourceUrl = "https://ru.wikipedia.org/wiki/Большая_синица",
            language = "ru",
        )

    private fun aukletArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead =
                "Алеутский пыжик (лат. Ptychoramphus aleuticus) — небольшая морская птица семейства чистиковых. " +
                    "Единственный представитель рода.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Внешний вид",
                        body = "Мелкая птица, длина тела 25 см. Клюв короткий (1,8—2,1 см), заострённый, чёрный.",
                    ),
                    SpeciesWikiSection(
                        title = "Распространение",
                        body =
                            "Гнездится на островах западного побережья Северной Америки от Алеутских островов и Аляски " +
                                "до 27° с. ш., полуострова Калифорния и острова Гуадалупе. " +
                                "Все известные гнездовые колонии расположены южнее 57° с. ш. " +
                                "Известны залёты на Камчатку и Курильские острова.",
                    ),
                    SpeciesWikiSection(
                        title = "Питание",
                        body =
                            "Питается преимущественно зоопланктоном — эуфазиид, бокоплавов и веслоногих раков. " +
                                "Кормятся в нескольких километрах от суши, ныряя или склёвывая корм с поверхности.",
                    ),
                    SpeciesWikiSection(
                        title = "Активность и поведение",
                        body =
                            "Днём пыжики кормятся и отдыхают в море, а на суше появляются через полчаса после заката. " +
                                "Все социальные взаимодействия фиксировались только на суше.",
                    ),
                    SpeciesWikiSection(
                        title = "Размножение",
                        body =
                            "Половой зрелости достигают в возрасте трёх лет. Гнездится колониями на скалистых побережьях. " +
                                "Для этого пыжики чаще всего роют норы. В кладке всегда по одному яйцу.",
                    ),
                ),
            sourceTitle = "Алеутский пыжик",
            sourceUrl = "https://ru.wikipedia.org/wiki/Алеутский_пыжик",
            language = "ru",
        )

    private fun liveGreatTitArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead =
                "Больша́я сини́ца, или больша́к (лат. Parus major), — широко распространённая птица из семейства синицевых, " +
                    "отряда воробьинообразных. Обитает на всей территории Европы, Ближнего Востока, Центральной и Северной Азии, " +
                    "в некоторых районах Северной Африки. В дикой природе встречается в разнообразных лесах, обычно на открытых участках, " +
                    "опушках, по берегам водоёмов. Это, как правило, неперелётные птицы, и большинство больших синиц не мигрирует, " +
                    "кроме очень суровых зим. Обычно в этот вид включается множество подвидов. Большая синица остаётся самым крупным " +
                    "и наиболее многочисленным из всех встречающихся видов рода синицы, в частности в России. " +
                    "Синица выделяется чёрной головой и шеей, бросающимися в глаза белыми щеками, оливковым верхом и жёлтым низом, " +
                    "с некоторыми вариациями среди многочисленных подвидов. Летом питается преимущественно мелкими насекомыми и другими беспозвоночными. " +
                    "Зимой переходит на более разнообразный корм. Как и все синицы, гнездится в дуплах и пустотах деревьев, а также в разнообразных нишах " +
                    "как природного, так и антропогенного происхождения. Самка откладывает до 12 яиц и высиживает их в одиночку, хотя оба родителя кормят птенцов. " +
                    "За небольшим исключением, размножается с конца января по сентябрь, делая две кладки в год. " +
                    "Синицы хорошо приспосабливаются к человеческому вмешательству в среду, часто встречаются в крупных городах и других населённых пунктах, " +
                    "в пригородах, в садах и парках, однако неволю переносят плохо.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Внешний вид",
                        body = "Верх головы, или шапочка, чёрный с синим металлическим блеском. Щёки белые.",
                    ),
                    SpeciesWikiSection(
                        title = "Ареал",
                        body =
                            "Распространена в Евразии на всём протяжении с запада на восток, а также на северо-западе Африки. " +
                                "В Скандинавии и Финляндии на север поднимается до 68° с. ш.",
                    ),
                    SpeciesWikiSection(
                        title = "Места обитания",
                        body =
                            "В гнездовой период населяет леса самых разных типов, чаще всего лиственные и смешанные, " +
                                "где встречается на открытых участках, опушках, вдоль речных долин и по берегам озёр. " +
                                "В Европе наибольшей численности достигает в зрелых дубовых лесах, где имеется изобилие пустот в деревьях. " +
                                "В Сибири гнездится по окраинам тайги, как правило не далее 10—15 км от жилья человека. " +
                                "В сплошном тёмном лесу встречается редко. Обычно в лесостепной зоне, где концентрируется в прибрежных зарослях ивняка и берёзовых рощах, " +
                                "а также на открытых пространствах с редкими деревьями. В Монголии обитает на лесистых холмах и в полупустынном ландшафте. " +
                                "В горах поднимается в швейцарских Альпах до 1950 м, в горах Атласа до 1850 м над уровнем моря. " +
                                "Образование городов и хозяйственная деятельность человека благоприятно сказалась на распространении этой птицы — " +
                                "вырубка лесов способствовала увеличению подходящих мест для гнездовий, а зимняя подкормка помогает перенести неурожайные годы. " +
                                "Синица охотно селится в садах, парках (в том числе и городских), садоводствах, по окраинам полей, в лесопосадках и оливковых рощах. " +
                                "Зимой сбивается в смешанные стайки с другими птицами и кочует в поисках корма.",
                    ),
                    SpeciesWikiSection(
                        title = "Размножение",
                        body =
                            "Моногамна или изредка полигамна, многие пары сохраняются несколько лет подряд. " +
                                "На большей части ареала сезон размножения продолжается с конца января по сентябрь, при этом кладка яиц часто коррелирует с доступностью корма. " +
                                "Так, британские учёные обнаружили, что в результате глобального потепления птицы в последние годы начали откладывать яйца несколько раньше, чем обычно, " +
                                "что вызвано более ранним появлением гусениц — основной пищи в сезон размножения. " +
                                "Размножение может происходить в течение всего года с пиком кладки яиц в Израиле в октябре — декабре. " +
                                "В конце января стайки синиц распадаются, и птицы занимают гнездовые территории, становясь агрессивными по отношению к пришельцам. " +
                                "Для гнезда чаще всего выбирается дупло дерева на высоте 1,5—5 м от земли, однако в случае недостатка подходящих мест может быть использовано и иное закрытое место — " +
                                "мышиная нора, пустота в наружной стене постройки, расщелина в скале либо стене, искусственная дуплянка, синичник. " +
                                "Строительством и обустройством гнезда занимается исключительно самка. " +
                                "В сезон обычно две кладки, первая из которых на большей части ареала приходится на конец апреля — начало мая, а вторая — на июнь. " +
                                "Полная кладка состоит из 5—12 яиц, при этом во второй раз птица обычно откладывает меньшее количество яиц, нежели чем в первый. " +
                                "Яйца белые, со слегка блестящей скорлупой, с многочисленными красновато-коричневыми пятнами и крапинами. " +
                                "Выведшиеся птенцы на голове и спине покрыты серым пухом, полость клюва оранжевая. " +
                                "Потомство вскармливают оба родителя, принося им в гнездо в среднем 6—7 г пищи на каждого птенца в день. " +
                                "Птенцы находятся в гнезде 16—22 дней, после чего приобретают способность к полёту.",
                    ),
                    SpeciesWikiSection(
                        title = "Питание",
                        body =
                            "В период размножения питается мелкими беспозвоночными и их личинками, уничтожая большое количество лесных вредителей. " +
                                "Его основу в этот период составляют гусеницы бабочек, пауки, долгоносики и другие жуки. " +
                                "Осенью и зимой возрастает роль разнообразных растительных кормов, в том числе семян европейского бука и лещины. " +
                                "Часто посещает птичьи кормушки, где кормится семечками подсолнуха.",
                    ),
                ),
            sourceTitle = "Большая синица",
            sourceUrl = "https://ru.wikipedia.org/wiki/Большая_синица",
            language = "ru",
        )

    private fun liveAukletArticle(): SpeciesReferenceArticle =
        SpeciesReferenceArticle(
            lead =
                "Алеутский пыжик (лат. Ptychoramphus aleuticus) — небольшая морская птица семейства чистиковых. " +
                    "Единственный представитель рода.",
            sections =
                listOf(
                    SpeciesWikiSection(
                        title = "Внешний вид",
                        body = "Мелкая птица, длина тела 25 см. Клюв короткий (1,8—2,1 см), заострённый, чёрный.",
                    ),
                    SpeciesWikiSection(
                        title = "Распространение",
                        body =
                            "Гнездится на островах западного побережья Северной Америки от Алеутских островов и Аляски " +
                                "до 27° с. ш., полуострова Калифорния и острова Гуадалупе. " +
                                "Все известные гнездовые колонии расположены южнее 57° с. ш. " +
                                "Зимует в пределах гнездового арела, где и кочует. " +
                                "Оседлая популяция известна на Фараллоновых островах. " +
                                "Известны залёты на Камчатку и Курильские острова.",
                    ),
                    SpeciesWikiSection(
                        title = "Питание",
                        body =
                            "Питается преимущественно зоопланктоном — эуфазиид, бокоплавов и веслоногих раков. " +
                                "Кормятся в нескольких километрах от суши, ныряя или склёвывая корм с поверхности.",
                    ),
                    SpeciesWikiSection(
                        title = "Активность и поведение",
                        body =
                            "Днём пыжики кормятся и отдыхают в море, а на суше появляются через полчаса после заката. " +
                                "Все социальные взаимодействия фиксировались только на суше.",
                    ),
                    SpeciesWikiSection(
                        title = "Размножение",
                        body =
                            "Половой зрелости достигают в возрасте трёх лет. Гнездится колониями на скалистых побережьях. " +
                                "Для этого пыжики чаще всего роют норы. В кладке всегда по одному яйцу. " +
                                "Родители кормят птенцов ночью.",
                    ),
                ),
            sourceTitle = "Алеутский пыжик",
            sourceUrl = "https://ru.wikipedia.org/wiki/Алеутский_пыжик",
            language = "ru",
        )
}
