package com.wingmark.app.catalog

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EggPhotoHintTest {
    @Test
    fun matchesEggWordsInTitleAndUrl() {
        assertTrue(EggPhotoHint.matches("Parus major eggs.jpg"))
        assertTrue(EggPhotoHint.matches("https://example.com/wiki/File:Яйцо_синицы.jpg"))
        assertTrue(EggPhotoHint.matches("кладка яиц"))
        assertFalse(EggPhotoHint.matches("Parus major male.jpg"))
        assertFalse(EggPhotoHint.matches("eggplant bird.jpg"))
    }

    @Test
    fun galleryPutsBirdFirstAndHidesEggOnlyCover() {
        val egg = photo("https://example.com/egg.jpg", "Great tit eggs")
        val bird = photo("https://example.com/bird.jpg", "Great tit male")
        assertEquals(listOf(bird, egg), listOf(egg, bird).withBirdPhotosFirst())
        assertEquals(bird, listOf(egg, bird).coverPhoto())
        assertEquals(listOf(bird, egg), listOf(egg, bird).galleryForDisplay())
        assertTrue(listOf(egg).galleryForDisplay().isEmpty())
        assertNull(listOf(egg).coverPhoto())
        val distant = photo("https://example.com/far.jpg", "Great tit distant")
        val close = photo("https://example.com/close.jpg", "Great tit adult male")
        assertEquals(close, listOf(distant, close).coverPhoto())
        assertNull(listOf(distant).coverPhoto())
        val painting = photo("https://example.com/art.jpg", "Swinhoe rail Keulemans illustration")
        assertNull(listOf(painting).coverPhoto())
        assertEquals(listOf(painting), listOf(painting).galleryForDisplay())
        assertEquals(bird, listOf(painting, bird).coverPhoto())
        val liveInat =
            photo(
                "https://inaturalist-open-data.s3.amazonaws.com/photos/159787473/original.jpg",
                "Falcipennis falcipennis https://inaturalist-open-data.s3.amazonaws.com/photos/159787473/original.jpg",
            )
        assertTrue(liveInat.isCoverPhoto())
        assertEquals(liveInat, listOf(painting, liveInat).coverPhoto())
        val unverified =
            photo(
                "https://inaturalist-open-data.s3.amazonaws.com/photos/602117219/original.jpg",
                "Numenius borealis taxon-photo http://commons.wikimedia.org/wiki/File:Eskimo_Curlew_Philadelphia.jpg commons-unverified",
            )
        assertFalse(unverified.isCoverPhoto())
        assertNull(listOf(unverified).coverPhoto())
        val smaller =
            photo("https://example.com/small.jpg", "Helopsaltes fasciolatus").copy(width = 1606, height = 1632)
        val larger =
            photo("https://example.com/large.jpg", "Helopsaltes fasciolatus").copy(width = 1902, height = 1814)
        assertEquals(larger, listOf(smaller, larger).coverPhoto())
    }

    @Test
    fun observationEggAnnotationMarksPhoto() {
        val observation =
            JSONObject(
                """
                {"annotations":[{"controlled_attribute_id":1,"controlled_value_id":7}]}
                """.trimIndent(),
            )
        assertTrue(EggPhotoHint.observationLooksLikeEgg(observation))
        val nest =
            JSONObject(
                """
                {"annotations":[{"controlled_value_id":35},{"controlled_value_id":2}]}
                """.trimIndent(),
            )
        assertTrue(EggPhotoHint.observationCoverHints(nest).contains("nest"))
        assertTrue(EggPhotoHint.observationCoverHints(nest).contains("adult"))
        val described =
            JSONObject(
                """
                {"description":"distant flock over the bay"}
                """.trimIndent(),
            )
        assertTrue(EggPhotoHint.observationCoverHints(described).any { it.contains("distant") })
    }

    private fun photo(
        url: String,
        label: String,
    ): SpeciesPhoto =
        SpeciesPhoto(
            url = url,
            author = "Автор",
            license = "CC BY 4.0",
            sourceName = "Wikimedia Commons",
            label = label,
        )
}
