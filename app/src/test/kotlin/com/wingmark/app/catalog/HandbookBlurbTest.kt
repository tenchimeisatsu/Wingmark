package com.wingmark.app.catalog

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HandbookBlurbTest {
    @Test
    fun catalogTemplates_areHiddenForEverySizeWording() {
        assertNull(
            handbookBlurb(
                "Авдотка (Burhinus oedicnemus) — Авдотковые. Гнездится в России. " +
                    "Птица размером с ворону. Держится: болота, водоёмы и поля. " +
                    "Основная окраска серая. Клюв: средний.",
            ),
        )
        assertNull(
            handbookBlurb(
                "Большая синица (Parus major) — Синицевые. Гнездится в России. " +
                    "Птица очень мелкая. Держится: лес и города и посёлки. " +
                    "Основная окраска зелёная и жёлтая. Клюв: тонкий.",
            ),
        )
        assertNull(
            handbookBlurb(
                "Беркут (Aquila chrysaetos) — Ястребиные. Гнездится в России. " +
                    "Птица крупная, с орла. Держится: лес и поля. " +
                    "Основная окраска бурая. Клюв: крючковатый.",
            ),
        )
        assertNull(
            handbookBlurb(
                "Рыжая овсянка (Emberiza rutila) — Овсянковые. Гнездится в России. " +
                    "Птица размером с воробья. Держится: поля и лес. Клюв: тонкий.",
            ),
        )
    }

    @Test
    fun usefulShortText_isKept() {
        val text = "Мелкая синица с чёрной шапочкой и жёлтым брюшком."
        assertEquals(text, handbookBlurb(text))
    }

    @Test
    fun blankText_isHidden() {
        assertNull(handbookBlurb("   "))
    }

    @Test
    fun bundledCatalog_allShortDescriptionsAreTemplates() {
        val file = File("src/main/assets/catalog/species_ru_v1.json")
        assertTrue(file.isFile)
        val species = JSONObject(file.readText()).getJSONArray("species")
        assertEquals(820, species.length())
        for (index in 0 until species.length()) {
            val description = species.getJSONObject(index).getString("description_short")
            assertTrue(description, isCatalogTemplateDescription(description))
            assertNull(handbookBlurb(description))
        }
    }

    @Test
    fun realHandbookText_isKept() {
        val text = "Чёрная шапочка, белые щёки и жёлтая грудь с тёмным галстуком."
        assertEquals(text, handbookBlurb(text))
    }
}
