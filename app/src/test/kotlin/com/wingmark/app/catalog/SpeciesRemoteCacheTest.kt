package com.wingmark.app.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SpeciesRemoteCacheTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun galleryAndArticle_roundTripFromDisk() {
        val root = temporaryFolder.newFolder("remote")
        val cache = SpeciesRemoteCache(root)
        val photo =
            SpeciesPhoto(
                url = "https://inaturalist-open-data.s3.amazonaws.com/photos/1/original.jpg",
                author = "Иван",
                license = "CC BY 4.0",
                sourceName = "iNaturalist",
            )
        val article =
            SpeciesReferenceArticle(
                lead = "Певчая птица.",
                sections = listOf(SpeciesWikiSection("Как выглядит", "Чёрная шапочка.")),
                sourceTitle = "Большая синица",
                sourceUrl = "https://ru.wikipedia.org/wiki/Большая_синица",
                language = "ru",
            )
        cache.writeGallery("Parus major", listOf(photo))
        cache.writeArticle("Parus major", article)
        cache.writeTaxon("Parus major", INaturalistBirdTaxon(203153, "Parus major"))

        val reopened = SpeciesRemoteCache(root)
        assertEquals(photo.url, reopened.readGallery("Parus major")?.single()?.url)
        assertEquals(photo.author, reopened.readCover("Parus major")?.author)
        assertEquals("Певчая птица.", reopened.readArticle("Parus major")?.lead)
        assertEquals("Как выглядит", reopened.readArticle("Parus major")?.sections?.single()?.title)
        assertEquals(203153, reopened.readTaxon("Parus major")?.id)
    }

    @Test
    fun emptyGallery_isNotStored() {
        val cache = SpeciesRemoteCache(temporaryFolder.newFolder("empty"))
        cache.writeGallery("Parus major", emptyList())
        assertNull(cache.readGallery("Parus major"))
    }
}
