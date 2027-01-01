package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeciesPhotoUrlsTest {
    @Test
    fun previewUrl_usesINaturalistMedium() {
        assertEquals(
            "https://inaturalist-open-data.s3.amazonaws.com/photos/1/medium.jpeg",
            SpeciesPhotoUrls.previewUrl(
                "https://inaturalist-open-data.s3.amazonaws.com/photos/1/original.jpeg",
            ),
        )
        assertEquals(
            "https://inaturalist-open-data.s3.amazonaws.com/photos/1/medium.jpg",
            SpeciesPhotoUrls.previewUrl(
                "https://inaturalist-open-data.s3.amazonaws.com/photos/1/large.jpg",
            ),
        )
    }

    @Test
    fun previewUrl_shrinksCommonsThumb() {
        assertEquals(
            "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ab/Parus.jpg/500px-Parus.jpg",
            SpeciesPhotoUrls.previewUrl(
                "https://upload.wikimedia.org/wikipedia/commons/thumb/a/ab/Parus.jpg/1600px-Parus.jpg",
            ),
        )
        assertEquals(
            "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ab/Parus.jpg/500px-Parus.jpg",
            SpeciesPhotoUrls.previewUrl(
                "https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ab/Parus.jpg/1920px-Parus.jpg",
            ),
        )
    }

    @Test
    fun galleryUrl_keepsLargeFrame() {
        val photo =
            SpeciesPhoto(
                url = "https://inaturalist-open-data.s3.amazonaws.com/photos/1/original.jpeg",
                author = "Иван",
                license = "CC BY 4.0",
                sourceName = "iNaturalist",
            )
        assertEquals(photo.url, photo.galleryUrl())
        assertEquals(
            "https://inaturalist-open-data.s3.amazonaws.com/photos/1/medium.jpeg",
            photo.previewUrl(),
        )
    }
}
