package com.wingmark.app.ui.identify

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.catalog.CatalogImportProgress
import com.wingmark.app.catalog.CatalogImportSnapshot
import com.wingmark.core.database.SpeciesFtsQuery
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.entity.SpeciesEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SpeciesSearchViewModel
    @Inject
    constructor(
        private val speciesDao: SpeciesDao,
        catalogImportProgress: CatalogImportProgress,
    ) : ViewModel() {
        private val _query = MutableStateFlow("")

        val query: StateFlow<String> = _query.asStateFlow()

        val catalogImport: StateFlow<CatalogImportSnapshot> =
            catalogImportProgress.snapshot.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CatalogImportSnapshot(),
            )

        val species: StateFlow<List<SpeciesEntity>> =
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
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )

        fun onQueryChange(text: String) {
            _query.value = text
        }
    }
