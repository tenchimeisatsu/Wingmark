package com.wingmark.core.database.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wingmark.core.database.SpeciesFtsQuery
import com.wingmark.core.database.WingmarkDatabase
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.model.BreedingStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class SpeciesDaoFtsTest {
    private lateinit var database: WingmarkDatabase
    private lateinit var speciesDao: SpeciesDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database =
            Room.inMemoryDatabaseBuilder(context, WingmarkDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        speciesDao = database.speciesDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun searchFts_findsRussianPrefix() =
        runTest {
            speciesDao.insertAll(
                listOf(
                    testSpecies(id = "1", commonNameRu = "Большая синица", scientificName = "Parus major"),
                    testSpecies(id = "2", commonNameRu = "Сорока", scientificName = "Pica pica"),
                ),
            )

            val match = (SpeciesFtsQuery.fromUserInput("больш") as SpeciesFtsQuery.Result.Search).matchQuery
            val results = speciesDao.searchFts(match).first()

            assertEquals(listOf("1"), results.map { it.id })
        }

    @Test
    fun searchFts_findsLatinPrefix() =
        runTest {
            speciesDao.insertAll(
                listOf(
                    testSpecies(id = "1", commonNameRu = "Синица", scientificName = "Parus major"),
                    testSpecies(id = "2", commonNameRu = "Ворон", scientificName = "Corvus corone"),
                ),
            )

            val match = (SpeciesFtsQuery.fromUserInput("parus") as SpeciesFtsQuery.Result.Search).matchQuery
            val results = speciesDao.searchFts(match).first()

            assertEquals(listOf("1"), results.map { it.id })
        }

    @Test
    fun observeAllOrdered_returnsFullCatalog() =
        runTest {
            speciesDao.insertAll(
                listOf(
                    testSpecies(id = "b", commonNameRu = "Б"),
                    testSpecies(id = "a", commonNameRu = "А"),
                ),
            )

            val results = speciesDao.observeAllOrdered().first()
            assertEquals(listOf("a", "b"), results.map { it.id })
        }

    @Test
    fun searchFamily_findsFamilyPrefix() =
        runTest {
            speciesDao.insertAll(
                listOf(
                    testSpecies(
                        id = "1",
                        commonNameRu = "Большая синица",
                        scientificName = "Parus major",
                        familyRu = "Синицевые",
                    ),
                    testSpecies(
                        id = "2",
                        commonNameRu = "Сорока",
                        scientificName = "Pica pica",
                        familyRu = "Врановые",
                    ),
                ),
            )

            val prefix = SpeciesFtsQuery.familyPrefix("синицевые")
            val results = speciesDao.searchFamily(prefix!!).first()

            assertEquals(listOf("1"), results.map { it.id })
        }

    @Test
    fun searchFts_multiWordNarrowsResults() =
        runTest {
            speciesDao.insertAll(
                listOf(
                    testSpecies(id = "1", commonNameRu = "Большая синица", scientificName = "Parus major"),
                    testSpecies(id = "2", commonNameRu = "Большой дятел", scientificName = "Dendrocopos major"),
                ),
            )

            val match =
                (SpeciesFtsQuery.fromUserInput("большая синица") as SpeciesFtsQuery.Result.Search).matchQuery
            val results = speciesDao.searchFts(match).first()

            assertEquals(listOf("1"), results.map { it.id })
            assertTrue(results.first().commonNameRu.contains("синица", ignoreCase = true))
        }

    private fun testSpecies(
        id: String,
        commonNameRu: String = "Вид",
        scientificName: String = "Species test",
        familyRu: String = "Семейство",
    ): SpeciesEntity =
        SpeciesEntity(
            id = id,
            scientificName = scientificName,
            commonNameRu = commonNameRu,
            ebirdCode = id,
            familyRu = familyRu,
            orderName = "Order",
            breedingStatus = BreedingStatus.NESTING,
            descriptionShort = "",
            thumbnailAsset = null,
        )
}
