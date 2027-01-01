package com.wingmark.app.ui.identify.manual

import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.app.testing.MainDispatcherRule
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesScientificIndexRow
import com.wingmark.core.database.dao.SpeciesTraitDao
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.database.entity.SpeciesTraitEntity
import com.wingmark.core.model.BreedingStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ManualWizardViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun editTraitFromReviewOpensThatStepAndReturnsAfterNext() =
        runTest {
            val viewModel = createLoadedViewModel()
            goToReview(viewModel)

            viewModel.onEditTrait(SpeciesTraitKeys.SIZE)

            val editing = viewModel.uiState.value
            assertEquals(SpeciesTraitKeys.SIZE, editing.steps[editing.currentStepIndex].traitKey)
            assertTrue(editing.returnToReview)

            viewModel.onToggleOption(SpeciesTraitKeys.SIZE, "sparrow", multiSelect = false)
            viewModel.onNextStep()

            val review = viewModel.uiState.value
            assertEquals(ManualWizardStepKind.REVIEW, review.steps[review.currentStepIndex].kind)
            assertFalse(review.returnToReview)
            assertEquals(setOf("sparrow"), review.filterState.selections[SpeciesTraitKeys.SIZE])
        }

    @Test
    fun skipAndBackFromEditedTraitReturnToReview() =
        runTest {
            val viewModel = createLoadedViewModel()
            goToReview(viewModel)

            viewModel.onEditTrait(SpeciesTraitKeys.HABITAT)
            viewModel.onSkipStep()
            assertEquals(
                ManualWizardStepKind.REVIEW,
                viewModel.uiState.value.steps[viewModel.uiState.value.currentStepIndex].kind,
            )

            viewModel.onEditTrait(SpeciesTraitKeys.BEAK_SHAPE)
            viewModel.onPreviousStep()
            val afterBack = viewModel.uiState.value
            assertEquals(ManualWizardStepKind.REVIEW, afterBack.steps[afterBack.currentStepIndex].kind)
            assertFalse(afterBack.returnToReview)
        }

    @Test
    fun editTraitIgnoredOutsideReview() =
        runTest {
            val viewModel = createLoadedViewModel()
            viewModel.onNextStep()
            val sizeIndex = viewModel.uiState.value.currentStepIndex

            viewModel.onEditTrait(SpeciesTraitKeys.BEAK_SHAPE)

            assertEquals(sizeIndex, viewModel.uiState.value.currentStepIndex)
            assertFalse(viewModel.uiState.value.returnToReview)
        }

    private suspend fun TestScope.createLoadedViewModel(): ManualWizardViewModel {
        val viewModel =
            ManualWizardViewModel(
                speciesDao = FakeSpeciesDao(),
                speciesTraitDao = FakeSpeciesTraitDao(),
                manualWizardSession = ManualWizardSession(),
            )
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        return viewModel
    }

    private fun goToReview(viewModel: ManualWizardViewModel) {
        while (viewModel.uiState.value.steps[viewModel.uiState.value.currentStepIndex].kind !=
            ManualWizardStepKind.REVIEW
        ) {
            viewModel.onNextStep()
        }
    }
}

private class FakeSpeciesDao : SpeciesDao {
    private val species =
        listOf(
            SpeciesEntity(
                id = "sp1",
                scientificName = "Parus major",
                commonNameRu = "Большая синица",
                ebirdCode = "gretit",
                familyRu = "Синицы",
                orderName = "Passeriformes",
                breedingStatus = BreedingStatus.NESTING,
                descriptionShort = "Описание",
            ),
        )

    override suspend fun insertAll(species: List<SpeciesEntity>) = unused()

    override suspend fun insert(species: SpeciesEntity) = unused()

    override suspend fun getById(id: String): SpeciesEntity? = species.find { it.id == id }

    override fun observeAllOrdered(): Flow<List<SpeciesEntity>> = emptyFlow()

    override fun searchFts(matchQuery: String): Flow<List<SpeciesEntity>> = emptyFlow()

    override fun searchFamily(prefix: String): Flow<List<SpeciesEntity>> = emptyFlow()

    override suspend fun count(): Int = species.size

    override suspend fun getScientificIndexRows(): List<SpeciesScientificIndexRow> = emptyList()

    override suspend fun getAllIds(): List<String> = species.map { it.id }

    override suspend fun getAllOrdered(): List<SpeciesEntity> = species

    override suspend fun updateThumbnailAsset(
        id: String,
        thumbnailAsset: String,
    ) = unused()

    override suspend fun getByIds(ids: List<String>): List<SpeciesEntity> =
        species.filter { it.id in ids }
}

private class FakeSpeciesTraitDao : SpeciesTraitDao {
    private val traits =
        listOf(
            SpeciesTraitEntity("sp1", SpeciesTraitKeys.SIZE, "sparrow"),
            SpeciesTraitEntity("sp1", SpeciesTraitKeys.HABITAT, "forest"),
            SpeciesTraitEntity("sp1", SpeciesTraitKeys.PRIMARY_COLOR, "black"),
            SpeciesTraitEntity("sp1", SpeciesTraitKeys.BEAK_SHAPE, "thin"),
        )

    override suspend fun insertAll(traits: List<SpeciesTraitEntity>) = unused()

    override suspend fun getBySpeciesId(speciesId: String): List<SpeciesTraitEntity> =
        traits.filter { it.speciesId == speciesId }

    override suspend fun getAll(): List<SpeciesTraitEntity> = traits

    override fun observeAll(): Flow<List<SpeciesTraitEntity>> = flowOf(traits)

    override suspend fun count(): Int = traits.size

    override suspend fun deleteAll() = unused()
}

private fun unused(): Nothing = error("unused")
