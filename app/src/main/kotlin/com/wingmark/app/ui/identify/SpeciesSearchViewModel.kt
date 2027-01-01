package com.wingmark.app.ui.identify

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.catalog.CatalogImportProgress
import com.wingmark.app.catalog.CatalogImportSnapshot
import com.wingmark.app.domain.catalog.CatalogBrowseFilter
import com.wingmark.app.domain.catalog.CatalogBrowseFilterEngine
import com.wingmark.app.domain.catalog.CatalogBrowseFilterOptions
import com.wingmark.app.domain.manual.SpeciesTraitsIndex
import com.wingmark.core.database.SpeciesFtsQuery
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesTraitDao
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.model.BreedingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class SpeciesSearchUiState(
    val query: String = "",
    val species: List<SpeciesEntity> = emptyList(),
    val catalogImport: CatalogImportSnapshot = CatalogImportSnapshot(),
    val filter: CatalogBrowseFilter = CatalogBrowseFilter(),
    val filterOptions: CatalogBrowseFilterOptions = CatalogBrowseFilterOptions(),
    val catalogCount: Int = 0,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SpeciesSearchViewModel
    @Inject
    constructor(
        private val speciesDao: SpeciesDao,
        private val speciesTraitDao: SpeciesTraitDao,
        catalogImportProgress: CatalogImportProgress,
    ) : ViewModel() {
        private val filterEngine = CatalogBrowseFilterEngine()
        private val _query = MutableStateFlow("")
        private val _filter = MutableStateFlow(CatalogBrowseFilter())

        private val catalogImport: StateFlow<CatalogImportSnapshot> =
            catalogImportProgress.snapshot.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CatalogImportSnapshot(),
            )

        private val catalogSnapshot =
            combine(
                speciesDao.observeAllOrdered(),
                speciesTraitDao.observeAll(),
            ) { species, traitRows ->
                val traitsIndex =
                    SpeciesTraitsIndex.fromRows(
                        traitRows.map { entity ->
                            SpeciesTraitsIndex.TraitRow(
                                speciesId = entity.speciesId,
                                traitKey = entity.traitKey,
                                traitValue = entity.traitValue,
                            )
                        },
                    )
                CatalogSnapshot(
                    species = species,
                    traitsIndex = traitsIndex,
                    filterOptions = CatalogBrowseFilterOptions.fromCatalog(species, traitsIndex),
                )
            }

        private val searchHits =
            _query
                .debounce(200)
                .flatMapLatest { q ->
                    when (val fts = SpeciesFtsQuery.fromUserInput(q)) {
                        SpeciesFtsQuery.Result.BrowseAll -> speciesDao.observeAllOrdered()
                        SpeciesFtsQuery.Result.NoResults -> flowOf(emptyList())
                        is SpeciesFtsQuery.Result.Search -> {
                            val familyPrefix = SpeciesFtsQuery.familyPrefix(q)
                            if (familyPrefix == null) {
                                speciesDao.searchFts(fts.matchQuery)
                            } else {
                                combine(
                                    speciesDao.searchFts(fts.matchQuery),
                                    speciesDao.searchFamily(familyPrefix),
                                ) { byName, byFamily ->
                                    (byName + byFamily)
                                        .distinctBy { it.id }
                                        .sortedBy { it.commonNameRu }
                                }
                            }
                        }
                    }
                }

        val uiState: StateFlow<SpeciesSearchUiState> =
            combine(
                _query,
                _filter,
                searchHits,
                catalogSnapshot,
                catalogImport,
            ) { query, filter, hits, snapshot, importSnapshot ->
                SpeciesSearchUiState(
                    query = query,
                    species = filterEngine.filter(hits, filter, snapshot.traitsIndex),
                    catalogImport = importSnapshot,
                    filter = filter,
                    filterOptions = snapshot.filterOptions,
                    catalogCount = snapshot.species.size,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = SpeciesSearchUiState(),
            )

        fun onQueryChange(text: String) {
            _query.value = text
        }

        fun onToggleSize(value: String) {
            _filter.update { it.toggleSize(value) }
        }

        fun onToggleHabitat(value: String) {
            _filter.update { it.toggleHabitat(value) }
        }

        fun onToggleColor(value: String) {
            _filter.update { it.toggleColor(value) }
        }

        fun onToggleBeak(value: String) {
            _filter.update { it.toggleBeak(value) }
        }

        fun onToggleBreedingStatus(value: BreedingStatus) {
            _filter.update { it.toggleBreedingStatus(value) }
        }

        fun onToggleFamily(value: String) {
            _filter.update { it.toggleFamily(value) }
        }

        fun onClearFilters() {
            _filter.value = CatalogBrowseFilter()
        }

        private data class CatalogSnapshot(
            val species: List<SpeciesEntity>,
            val traitsIndex: SpeciesTraitsIndex,
            val filterOptions: CatalogBrowseFilterOptions,
        )
    }
