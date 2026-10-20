package com.wingmark.app.ui.library

import app.cash.turbine.test
import com.wingmark.app.domain.usecase.GetLifeListUseCase
import com.wingmark.app.testing.MainDispatcherRule
import com.wingmark.app.testing.FakeSightingRepository
import com.wingmark.app.testing.sampleSpecies
import com.wingmark.core.model.LifeListEntry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LifeListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun entriesEmitLifeListFromRepository() =
        runTest {
            val repository = FakeSightingRepository()
            val species = sampleSpecies()
            repository.setLifeList(
                listOf(
                    LifeListEntry(
                        species = species,
                        sightingCount = 3,
                        lastSeen = 42L,
                    ),
                ),
            )
            val viewModel = LifeListViewModel(GetLifeListUseCase(repository))

            viewModel.entries.test {
                assertEquals(emptyList<LifeListEntry>(), awaitItem())
                val list = awaitItem()
                assertEquals(1, list.size)
                assertEquals(3, list[0].sightingCount)
                assertEquals("Большая синица", list[0].species.commonNameRu)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
