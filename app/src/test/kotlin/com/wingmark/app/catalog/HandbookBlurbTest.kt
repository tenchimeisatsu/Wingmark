package com.wingmark.app.catalog

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HandbookBlurbTest {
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
