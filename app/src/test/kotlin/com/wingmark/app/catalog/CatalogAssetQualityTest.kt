package com.wingmark.app.catalog

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogAssetQualityTest {
    @Test
    fun bundledCatalog_hasFixedFamiliesAndRealDescriptions() {
        val file = File("src/main/assets/catalog/species_ru_v1.json")
        assertTrue("catalog asset missing: ${file.absolutePath}", file.isFile)
        val root = JSONObject(file.readText())
        assertEquals("ru_v1.1", root.getString("catalog_version"))
        val species = root.getJSONArray("species")
        assertEquals(807, species.length())

        var burhinusFamily: String? = null
        var laniusFamily: String? = null
        for (index in 0 until species.length()) {
            val item = species.getJSONObject(index)
            val description = item.getString("description_short")
            assertFalse(description.contains("checklist"))
            assertTrue(description.contains(item.getString("common_name_ru")))
            val scientific = item.getString("scientific_name")
            if (scientific.startsWith("Burhinus ")) burhinusFamily = item.getString("family_ru")
            if (scientific.startsWith("Lanius ") && laniusFamily == null) {
                laniusFamily = item.getString("family_ru")
            }
            assertFalse(item.getString("family_ru") == "Сверушиные")
            assertFalse(item.getString("family_ru") == "Сороки")
        }
        assertEquals("Авдотковые", burhinusFamily)
        assertEquals("Сорокопутовые", laniusFamily)
    }
}
