package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeciesPhotoSidecarTest {
    @Test
    fun roundTrip_keepsAuthorAndLicense() {
        val photo =
            SpeciesPhoto(
                url = "https://example.com/bird.jpg",
                author = "Иван",
                license = "CC BY 4.0",
                sourceName = "Wikimedia Commons",
                sourceUrl = "https://commons.wikimedia.org/wiki/File:Bird.jpg",
            )
        val restored = SpeciesPhotoSidecar.fromJson(SpeciesPhotoSidecar.toJson(photo))
        assertEquals(photo.author, restored?.author)
        assertEquals(photo.license, restored?.license)
        assertEquals(photo.creditLine, restored?.creditLine)
        assertTrue(SpeciesPhotoSidecar.isCurrentSelection(SpeciesPhotoSidecar.toJson(photo)))
        assertFalse(SpeciesPhotoSidecar.isCurrentSelection("""{"url":"https://example.com/bird.jpg","author":"Иван","license":"CC BY 4.0"}"""))
    }

    @Test
    fun fromJson_rejectsMissingAuthor() {
        val json =
            """
            {"url":"https://example.com/bird.jpg","author":"","license":"CC BY 4.0","sourceName":"iNaturalist"}
            """.trimIndent()
        assertNull(SpeciesPhotoSidecar.fromJson(json))
    }
}
