package com.wingmark.app.catalog

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BirdPhotoSubjectTest {
    @Test
    fun depictsSpecies_acceptsScientificAndRussianNames() {
        assertTrue(BirdPhotoSubject.depictsSpecies("Parus major male.jpg", "Parus major", "Большая синица"))
        assertTrue(BirdPhotoSubject.depictsSpecies("3833. Большая синица.jpg", "Parus major", "Большая синица"))
        assertTrue(BirdPhotoSubject.depictsSpecies("Grus leucogeranus.jpg", "Leucogeranus leucogeranus"))
        assertTrue(
            BirdPhotoSubject.depictsSpecies(
                "Aleutian Tern.jpg",
                "Onychoprion aleutica",
                "Алеутская крачка",
                "Onychoprion aleuticus",
                "Aleutian Tern",
            ),
        )
    }

    @Test
    fun nonLiveDepiction_marksIllustrationAndSpecimen() {
        assertTrue(BirdPhotoSubject.isNonLiveDepiction("Coturnicops exquisitus Keulemans.jpg"))
        assertTrue(BirdPhotoSubject.isNonLiveDepiction("Category:Numenius borealis (museum specimens)"))
        assertTrue(BirdPhotoSubject.isNonLiveDepiction("bird skin specimen Naturalis"))
        assertTrue(
            BirdPhotoSubject.isNonLiveDepiction(
                "Naturalis Biodiversity Center - RMNH.AVES.107865 - Phalacrocorax perspicillatus",
            ),
        )
        assertFalse(
            BirdPhotoSubject.isNonLiveDepiction(
                "Falcipennis falcipennis https://inaturalist-open-data.s3.amazonaws.com/photos/159787473/original.jpg",
            ),
        )
        assertTrue(BirdPhotoSubject.isNonLiveDepiction("Pinguinus impennis du musée de nantes.jpg"))
        assertTrue(BirdPhotoSubject.isNonLiveDepiction("Category:Pinguinus impennis (illustrations)"))
        assertTrue(BirdPhotoSubject.isNonLiveDepiction("Category:PD-Japan-oldphoto Kuroda 1917"))
        assertTrue(
            BirdPhotoSubject.mentionsOtherSpecies(
                "Stavenn Coturnicops noveboracensis 00.jpg",
                "Coturnicops exquisitus",
            ),
        )
        assertTrue(BirdPhotoSubject.isNonLiveDepiction("Great Auk", "John Gerrard Keulemans"))
        assertTrue(BirdPhotoSubject.isNonLiveDepiction("Eskimo Curlew Philadelphia.jpg commons-unverified"))
        assertFalse(BirdPhotoSubject.isNonLiveDepiction("Parus major adult male"))
        assertFalse(BirdPhotoSubject.isUnsuitable("Coturnicops exquisitus Keulemans illustration"))
    }

    @Test
    fun weakCover_rejectsDistantNestAndKeepsCloseBird() {
        assertTrue(BirdPhotoSubject.isWeakCover("Aleutian Tern distant flock"))
        assertTrue(BirdPhotoSubject.isWeakCover("Parus major nest"))
        assertTrue(BirdPhotoSubject.isWeakCover("juvenile chick"))
        assertFalse(BirdPhotoSubject.isWeakCover("Parus major adult male"))
        assertFalse(BirdPhotoSubject.isWeakCover("honest portrait of a tit"))
    }

    @Test
    fun depictsSpecies_rejectsPlantsInsectsAndOtherBirds() {
        assertFalse(BirdPhotoSubject.depictsSpecies("2022-11-30 Meisenbirne.jpg", "Parus major", "Большая синица"))
        assertFalse(BirdPhotoSubject.depictsSpecies("Kessel Pimpelmees.jpg", "Parus major", "Большая синица"))
        assertFalse(BirdPhotoSubject.depictsSpecies("Cyanistes caeruleus on feeder.jpg", "Parus major"))
        assertFalse(BirdPhotoSubject.depictsSpecies("Bombus terrestris.jpg", "Parus major"))
        assertTrue(BirdPhotoSubject.isUnsuitable("Category:Pears fallen fruit"))
        assertTrue(BirdPhotoSubject.isUnsuitable("Bombus terrestris Insecta"))
    }

    @Test
    fun matchesINaturalistTaxon_keepsSameBirdOnly() {
        assertTrue(
            BirdPhotoSubject.matchesINaturalistTaxon(
                taxonName = "Parus major",
                taxonRank = "species",
                iconicTaxonName = "Aves",
                taxonId = 203153,
                ancestorIds = listOf(1, 203153),
                expectedTaxonId = 203153,
                scientificName = "Parus major",
                acceptedName = "Parus major",
            ),
        )
        assertTrue(
            BirdPhotoSubject.matchesINaturalistTaxon(
                taxonName = "Parus major newtoni",
                taxonRank = "subspecies",
                iconicTaxonName = "Aves",
                taxonId = 1,
                ancestorIds = listOf(203153, 1),
                expectedTaxonId = 203153,
                scientificName = "Parus major",
                acceptedName = "Parus major",
            ),
        )
        assertFalse(
            BirdPhotoSubject.matchesINaturalistTaxon(
                taxonName = "Ketupa doerriesi",
                taxonRank = "species",
                iconicTaxonName = "Aves",
                taxonId = 1720893,
                ancestorIds = listOf(1, 1720893),
                expectedTaxonId = 72965,
                scientificName = "Ketupa blakistoni",
                acceptedName = "Ketupa blakistoni",
            ),
        )
        assertFalse(
            BirdPhotoSubject.matchesINaturalistTaxon(
                taxonName = "Bombus terrestris",
                taxonRank = "species",
                iconicTaxonName = "Insecta",
                taxonId = 777,
                ancestorIds = listOf(777),
                expectedTaxonId = 203153,
                scientificName = "Parus major",
                acceptedName = "Parus major",
            ),
        )
    }

    @Test
    fun hasUsableFrame_rejectsSmallAndCroppedStrips() {
        assertTrue(BirdPhotoSubject.hasUsableFrame(2048, 1536, 1280))
        assertFalse(BirdPhotoSubject.hasUsableFrame(750, 426, 1280))
        assertFalse(BirdPhotoSubject.hasUsableFrame(1600, 400, 1280))
        assertFalse(BirdPhotoSubject.isStillPhotoMime("application/ogg"))
        assertTrue(BirdPhotoSubject.isStillPhotoMime("image/jpeg"))
    }
}
