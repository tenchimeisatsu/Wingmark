package com.wingmark.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wingmark.core.database.WingmarkDatabase
import com.wingmark.core.database.entity.SightingEntity
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.SyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class SightingDaoTest {
    private lateinit var database: WingmarkDatabase
    private lateinit var sightingDao: SightingDao
    private lateinit var speciesDao: SpeciesDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room.inMemoryDatabaseBuilder(context, WingmarkDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        sightingDao = database.sightingDao()
        speciesDao = database.speciesDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndGetById() =
        runTest {
            speciesDao.insert(testSpecies(id = "sp1"))
            val entity = testSighting(id = "sg1", speciesId = "sp1")
            sightingDao.insert(entity)

            assertEquals(entity, sightingDao.getById("sg1"))
            assertNull(sightingDao.getById("missing"))
        }

    @Test
    fun observeBySpeciesIdOrdersNewestFirst() =
        runTest {
            speciesDao.insert(testSpecies(id = "sp1"))
            sightingDao.insert(
                testSighting(id = "old", speciesId = "sp1", observedAtEpoch = 1_000L),
            )
            sightingDao.insert(
                testSighting(id = "new", speciesId = "sp1", observedAtEpoch = 9_000L),
            )

            val rows = sightingDao.observeBySpeciesId("sp1").first()
            assertEquals(listOf("new", "old"), rows.map { it.id })
        }

    @Test
    fun observeLifeListAggregatesAndSortsByLastSeen() =
        runTest {
            speciesDao.insert(testSpecies(id = "sp1", commonNameRu = "Синица"))
            speciesDao.insert(testSpecies(id = "sp2", commonNameRu = "Дятел"))
            sightingDao.insert(
                testSighting(id = "a", speciesId = "sp1", observedAtEpoch = 100L),
            )
            sightingDao.insert(
                testSighting(id = "b", speciesId = "sp1", observedAtEpoch = 200L),
            )
            sightingDao.insert(
                testSighting(id = "c", speciesId = "sp2", observedAtEpoch = 500L),
            )

            val rows = sightingDao.observeLifeList().first()
            assertEquals(2, rows.size)
            assertEquals("sp2", rows[0].species.id)
            assertEquals(1, rows[0].sightingCount)
            assertEquals(500L, rows[0].lastSeen)
            assertEquals("sp1", rows[1].species.id)
            assertEquals(2, rows[1].sightingCount)
            assertEquals(200L, rows[1].lastSeen)
        }

    @Test
    fun updateAndDelete() =
        runTest {
            speciesDao.insert(testSpecies(id = "sp1"))
            val original = testSighting(id = "sg1", speciesId = "sp1", note = "first")
            sightingDao.insert(original)
            val updated = original.copy(note = "updated")
            sightingDao.update(updated)

            assertEquals("updated", sightingDao.getById("sg1")?.note)

            sightingDao.delete(updated)
            assertNull(sightingDao.getById("sg1"))
        }

    @Test
    fun importCatalog_upsertsSpeciesReferencedBySighting() =
        runTest {
            speciesDao.insert(testSpecies(id = "sp1", commonNameRu = "Старое имя"))
            sightingDao.insert(testSighting(id = "sg1", speciesId = "sp1"))

            speciesDao.importCatalog(
                listOf(testSpecies(id = "sp1", commonNameRu = "Новое имя")),
            )

            assertEquals("Новое имя", speciesDao.getById("sp1")?.commonNameRu)
            assertEquals("sp1", sightingDao.getById("sg1")?.speciesId)
        }

    private fun testSpecies(
        id: String,
        commonNameRu: String = "Вид",
    ): SpeciesEntity =
        SpeciesEntity(
            id = id,
            scientificName = "Scientific $id",
            commonNameRu = commonNameRu,
            ebirdCode = "ebird_$id",
            familyRu = "Семейство",
            orderName = "Order",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort = "Описание",
        )

    private fun testSighting(
        id: String,
        speciesId: String,
        observedAtEpoch: Long = 1_000L,
        note: String = "",
    ): SightingEntity =
        SightingEntity(
            id = id,
            speciesId = speciesId,
            observedAtEpoch = observedAtEpoch,
            latitude = 55.75,
            longitude = 37.62,
            placeLabel = "",
            note = note,
            idSource = IdSource.MANUAL,
            syncStatus = SyncStatus.LOCAL,
        )
}
