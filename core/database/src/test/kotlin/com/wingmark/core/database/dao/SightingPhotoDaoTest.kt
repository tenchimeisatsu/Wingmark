package com.wingmark.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wingmark.core.database.WingmarkDatabase
import com.wingmark.core.database.entity.SightingEntity
import com.wingmark.core.database.entity.SightingPhotoEntity
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.SyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class SightingPhotoDaoTest {
    private lateinit var database: WingmarkDatabase
    private lateinit var sightingDao: SightingDao
    private lateinit var photoDao: SightingPhotoDao
    private lateinit var speciesDao: SpeciesDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room.inMemoryDatabaseBuilder(context, WingmarkDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        sightingDao = database.sightingDao()
        photoDao = database.sightingPhotoDao()
        speciesDao = database.speciesDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndListBySightingKeepsOldSightingsWithoutPhotos() =
        runTest {
            speciesDao.insert(testSpecies())
            sightingDao.insert(testSighting(id = "old"))
            sightingDao.insert(testSighting(id = "with-photos"))
            photoDao.insert(testPhoto(id = "p2", sightingId = "with-photos", sortOrder = 1))
            photoDao.insert(testPhoto(id = "p1", sightingId = "with-photos", sortOrder = 0))

            assertTrue(photoDao.getBySightingId("old").isEmpty())
            assertEquals(listOf("p1", "p2"), photoDao.getBySightingId("with-photos").map { it.id })
        }

    @Test
    fun upsertSightingKeepsPhotosAndFiles() =
        runTest {
            speciesDao.insert(testSpecies())
            sightingDao.insert(testSighting(id = "sg1"))
            val photoFile = File.createTempFile("sighting-photo", ".jpg")
            photoFile.deleteOnExit()
            photoFile.writeBytes(byteArrayOf(1, 2, 3, 4))
            photoDao.insert(
                testPhoto(id = "p1", sightingId = "sg1", sortOrder = 0)
                    .copy(filePath = photoFile.absolutePath),
            )

            sightingDao.upsert(testSighting(id = "sg1").copy(note = "после правки"))

            assertEquals("после правки", sightingDao.getById("sg1")?.note)
            assertEquals(listOf("p1"), photoDao.getBySightingId("sg1").map { it.id })
            assertEquals(photoFile.absolutePath, photoDao.getBySightingId("sg1").single().filePath)
            assertTrue(photoFile.isFile)
            assertEquals(4, photoFile.length())
        }

    @Test
    fun deleteSightingCascadesPhotos() =
        runTest {
            speciesDao.insert(testSpecies())
            val sighting = testSighting(id = "sg1")
            sightingDao.insert(sighting)
            photoDao.insert(testPhoto(id = "p1", sightingId = "sg1", sortOrder = 0))

            sightingDao.delete(sighting)

            assertTrue(photoDao.getBySightingId("sg1").isEmpty())
        }

    @Test
    fun deletePhotoKeepsSighting() =
        runTest {
            speciesDao.insert(testSpecies())
            sightingDao.insert(testSighting(id = "sg1"))
            photoDao.insert(testPhoto(id = "p1", sightingId = "sg1", sortOrder = 0))
            photoDao.insert(testPhoto(id = "p2", sightingId = "sg1", sortOrder = 1))

            photoDao.deleteById("p1")

            assertEquals(listOf("p2"), photoDao.getBySightingId("sg1").map { it.id })
            assertEquals("sg1", sightingDao.getById("sg1")?.id)
        }

    @Test
    fun observeSightingIdsWithPhotosReturnsOnlySightingsThatHavePhotos() =
        runTest {
            speciesDao.insert(testSpecies())
            sightingDao.insert(testSighting(id = "plain"))
            sightingDao.insert(testSighting(id = "with-photos"))
            photoDao.insert(testPhoto(id = "p1", sightingId = "with-photos", sortOrder = 0))

            assertEquals(listOf("with-photos"), photoDao.observeSightingIdsWithPhotos().first())
        }

    private fun testSpecies(): SpeciesEntity =
        SpeciesEntity(
            id = "sp1",
            scientificName = "Parus major",
            commonNameRu = "Большая синица",
            ebirdCode = "gretit",
            familyRu = "Синицы",
            orderName = "Passeriformes",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort = "",
        )

    private fun testSighting(id: String): SightingEntity =
        SightingEntity(
            id = id,
            speciesId = "sp1",
            observedAtEpoch = 1_000L,
            latitude = 55.75,
            longitude = 37.62,
            placeLabel = "",
            note = "",
            idSource = IdSource.MANUAL,
            syncStatus = SyncStatus.LOCAL,
        )

    private fun testPhoto(
        id: String,
        sightingId: String,
        sortOrder: Int,
    ): SightingPhotoEntity =
        SightingPhotoEntity(
            id = id,
            sightingId = sightingId,
            filePath = "/tmp/$id.jpg",
            createdAtEpoch = 2_000L,
            sortOrder = sortOrder,
        )
}
