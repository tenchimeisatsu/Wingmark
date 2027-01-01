package com.wingmark.app.ui.identify

import app.cash.turbine.test
import com.wingmark.app.catalog.CatalogImportProgress
import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.app.testing.MainDispatcherRule
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesScientificIndexRow
import com.wingmark.core.database.dao.SpeciesTraitDao
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.database.entity.SpeciesTraitEntity
import com.wingmark.core.model.BreedingStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SpeciesSearchViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun sizeFilterKeepsMatchingSpecies() =
        runTest {
            val viewModel = createViewModel()
            advanceTimeBy(200)
            advanceUntilIdle()
            viewModel.uiState.test {
                val loaded = awaitLoaded()
                assertEquals(3, loaded.species.size)
                assertTrue(loaded.filterOptions.sizes.contains("sparrow"))

                viewModel.onToggleSize("sparrow")
                val filtered = awaitItem()
                assertEquals(listOf("Большая синица"), filtered.species.map { it.commonNameRu })
                assertEquals(setOf("sparrow"), filtered.filter.sizes)

                viewModel.onClearFilters()
                val cleared = awaitItem()
                assertEquals(3, cleared.species.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun searchAndFamilyFilterCombine() =
        runTest {
            val viewModel = createViewModel()
            advanceTimeBy(200)
            advanceUntilIdle()
            viewModel.uiState.test {
                awaitLoaded()

                viewModel.onQueryChange("синица")
                this@runTest.advanceTimeBy(200)
                this@runTest.advanceUntilIdle()
                var searched = awaitItem()
                while (searched.species.map { it.commonNameRu } != listOf("Большая синица")) {
                    searched = awaitItem()
                }
                assertEquals(listOf("Большая синица"), searched.species.map { it.commonNameRu })

                viewModel.onToggleFamily("Утиные")
                val empty = awaitItem()
                assertTrue(empty.species.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun traitFilterOptionsAppearAfterTraitsAreWritten() =
        runTest {
            val traitDao = FakeSpeciesTraitDao(initialTraits = emptyList())
            val viewModel = createViewModel(traitDao = traitDao)
            advanceTimeBy(200)
            advanceUntilIdle()
            viewModel.uiState.test {
                val loaded = awaitLoaded()
                assertEquals(3, loaded.species.size)
                assertTrue(loaded.filterOptions.sizes.isEmpty())
                assertTrue(loaded.filterOptions.habitats.isEmpty())
                assertTrue(loaded.filterOptions.colors.isEmpty())
                assertTrue(loaded.filterOptions.beaks.isEmpty())

                traitDao.replaceTraits(sampleTraits())
                var updated = awaitItem()
                while (updated.filterOptions.sizes.isEmpty()) {
                    updated = awaitItem()
                }
                assertTrue(updated.filterOptions.sizes.contains("sparrow"))
                assertTrue(updated.filterOptions.habitats.contains("forest"))
                assertTrue(updated.filterOptions.colors.contains("yellow"))
                assertTrue(updated.filterOptions.beaks.contains("thin"))
                assertEquals(3, updated.species.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun createViewModel(
        traitDao: FakeSpeciesTraitDao = FakeSpeciesTraitDao(),
    ): SpeciesSearchViewModel =
        SpeciesSearchViewModel(
            speciesDao = FakeSpeciesDao(),
            speciesTraitDao = traitDao,
            catalogImportProgress = CatalogImportProgress(),
        )

    private suspend fun app.cash.turbine.ReceiveTurbine<SpeciesSearchUiState>.awaitLoaded(): SpeciesSearchUiState {
        var item = awaitItem()
        while (item.catalogCount == 0) {
            item = awaitItem()
        }
        return item
    }
}

private class FakeSpeciesDao : SpeciesDao {
    private val species =
        MutableStateFlow(
            listOf(
                entity("gretit1", "Большая синица", "Синицевые", BreedingStatus.NESTING),
                entity("mallar3", "Кряква", "Утиные", BreedingStatus.NESTING),
                entity("whisto1", "Белый аист", "Аистовые", BreedingStatus.NESTING),
            ),
        )

    override suspend fun insertAll(species: List<SpeciesEntity>) = unused()

    override suspend fun insert(species: SpeciesEntity) = unused()

    override suspend fun getById(id: String): SpeciesEntity? = species.value.find { it.id == id }

    override fun observeAllOrdered(): Flow<List<SpeciesEntity>> = species

    override fun searchFts(matchQuery: String): Flow<List<SpeciesEntity>> =
        species.map { list ->
            val token = matchQuery.removeSuffix("*").lowercase()
            list.filter { item ->
                item.commonNameRu.lowercase().contains(token) ||
                    item.scientificName.lowercase().contains(token)
            }
        }

    override fun searchFamily(prefix: String): Flow<List<SpeciesEntity>> =
        species.map { list -> list.filter { it.familyRu.startsWith(prefix) } }

    override suspend fun count(): Int = species.value.size

    override suspend fun getScientificIndexRows(): List<SpeciesScientificIndexRow> = emptyList()

    override suspend fun getAllIds(): List<String> = species.value.map { it.id }

    override suspend fun getAllOrdered(): List<SpeciesEntity> = species.value

    override suspend fun updateThumbnailAsset(
        id: String,
        thumbnailAsset: String,
    ) = unused()

    override suspend fun getByIds(ids: List<String>): List<SpeciesEntity> =
        species.value.filter { it.id in ids }
}

private class FakeSpeciesTraitDao(
    initialTraits: List<SpeciesTraitEntity> = sampleTraits(),
) : SpeciesTraitDao {
    private val traits = MutableStateFlow(initialTraits)

    fun replaceTraits(next: List<SpeciesTraitEntity>) {
        traits.value = next
    }

    override suspend fun insertAll(traits: List<SpeciesTraitEntity>) = unused()

    override suspend fun getBySpeciesId(speciesId: String): List<SpeciesTraitEntity> =
        traits.value.filter { it.speciesId == speciesId }

    override suspend fun getAll(): List<SpeciesTraitEntity> = traits.value

    override fun observeAll(): Flow<List<SpeciesTraitEntity>> = traits

    override suspend fun count(): Int = traits.value.size

    override suspend fun deleteAll() = unused()
}

private fun sampleTraits(): List<SpeciesTraitEntity> =
    listOf(
        SpeciesTraitEntity("gretit1", SpeciesTraitKeys.SIZE, "sparrow"),
        SpeciesTraitEntity("gretit1", SpeciesTraitKeys.HABITAT, "forest"),
        SpeciesTraitEntity("gretit1", SpeciesTraitKeys.PRIMARY_COLOR, "yellow"),
        SpeciesTraitEntity("gretit1", SpeciesTraitKeys.BEAK_SHAPE, "thin"),
        SpeciesTraitEntity("mallar3", SpeciesTraitKeys.SIZE, "goose"),
        SpeciesTraitEntity("mallar3", SpeciesTraitKeys.HABITAT, "water"),
        SpeciesTraitEntity("mallar3", SpeciesTraitKeys.PRIMARY_COLOR, "brown"),
        SpeciesTraitEntity("mallar3", SpeciesTraitKeys.BEAK_SHAPE, "flat"),
        SpeciesTraitEntity("whisto1", SpeciesTraitKeys.SIZE, "goose"),
        SpeciesTraitEntity("whisto1", SpeciesTraitKeys.HABITAT, "wetland"),
        SpeciesTraitEntity("whisto1", SpeciesTraitKeys.PRIMARY_COLOR, "white"),
        SpeciesTraitEntity("whisto1", SpeciesTraitKeys.BEAK_SHAPE, "flat"),
    )

private fun entity(
    id: String,
    name: String,
    family: String,
    status: BreedingStatus,
) = SpeciesEntity(
    id = id,
    scientificName = id,
    commonNameRu = name,
    ebirdCode = id,
    familyRu = family,
    orderName = "Passeriformes",
    breedingStatus = status,
    descriptionShort = name,
)

private fun unused(): Nothing = error("unused")
