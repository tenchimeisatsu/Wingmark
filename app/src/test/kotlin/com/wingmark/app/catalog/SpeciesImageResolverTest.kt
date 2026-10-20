package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeciesImageResolverTest {
    @Test
    fun deriveImagesBaseFromPackUrl_siblingImagesFolder() {
        val base =
            SpeciesImageResolver.deriveImagesBaseFromPackUrl(
                "https://cdn.example.com/packs/wingmark-catalog-ru_v1.zip",
            )
        assertEquals("https://cdn.example.com/packs/images", base)
    }

    @Test
    fun deriveImagesBaseFromPackUrl_blank() {
        assertNull(SpeciesImageResolver.deriveImagesBaseFromPackUrl(""))
        assertNull(SpeciesImageResolver.deriveImagesBaseFromPackUrl("not-a-url"))
    }

    @Test
    fun wikimediaFallbackUrlForSpecies_encodesScientificName() {
        val url =
            SpeciesImageResolver.wikimediaFallbackUrlForSpecies("Parus major")
        assertEquals(
            "https://commons.wikimedia.org/wiki/Special:FilePath/Parus_major.jpg",
            url,
        )
    }

    @Test
    fun wikimediaFallbackUrlForSpecies_blank() {
        assertNull(SpeciesImageResolver.wikimediaFallbackUrlForSpecies(null))
        assertNull(SpeciesImageResolver.wikimediaFallbackUrlForSpecies("  "))
    }
}
