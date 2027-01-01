package com.wingmark.app.ui.identify

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.catalog.SpeciesTraitLabels
import com.wingmark.app.domain.catalog.CatalogBrowseFilter
import com.wingmark.app.domain.catalog.CatalogBrowseFilterOptions
import com.wingmark.app.ui.components.CatalogLoadStatus
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow
import com.wingmark.app.ui.components.WingmarkGroupedListItem
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIconButton
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkTextButton
import com.wingmark.app.ui.components.WingmarkTextField
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.model.BreedingStatus

@Composable
fun SpeciesSearchScreen(
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpeciesSearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SpeciesSearchContent(
        query = uiState.query,
        species = uiState.species,
        catalogImportInProgress = uiState.catalogImport.inProgress,
        catalogImportStage = uiState.catalogImport.stage,
        catalogImportDetail = uiState.catalogImport.detail,
        catalogImportProgress = uiState.catalogImport.progress,
        filter = uiState.filter,
        filterOptions = uiState.filterOptions,
        catalogCount = uiState.catalogCount,
        onQueryChange = viewModel::onQueryChange,
        onSpeciesClick = onSpeciesClick,
        onToggleSize = viewModel::onToggleSize,
        onToggleHabitat = viewModel::onToggleHabitat,
        onToggleColor = viewModel::onToggleColor,
        onToggleBeak = viewModel::onToggleBeak,
        onToggleBreedingStatus = viewModel::onToggleBreedingStatus,
        onToggleFamily = viewModel::onToggleFamily,
        onClearFilters = viewModel::onClearFilters,
        modifier = modifier,
    )
}

@Composable
fun SpeciesSearchContent(
    query: String,
    species: List<SpeciesEntity>,
    onQueryChange: (String) -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    catalogImportInProgress: Boolean = false,
    catalogImportStage: String = "",
    catalogImportDetail: String = "",
    catalogImportProgress: Float? = null,
    filter: CatalogBrowseFilter = CatalogBrowseFilter(),
    filterOptions: CatalogBrowseFilterOptions = CatalogBrowseFilterOptions(),
    catalogCount: Int = 0,
    onToggleSize: (String) -> Unit = {},
    onToggleHabitat: (String) -> Unit = {},
    onToggleColor: (String) -> Unit = {},
    onToggleBeak: (String) -> Unit = {},
    onToggleBreedingStatus: (BreedingStatus) -> Unit = {},
    onToggleFamily: (String) -> Unit = {},
    onClearFilters: () -> Unit = {},
) {
    var showFilters by remember { mutableStateOf(false) }
    val subtitle =
        when {
            filter.isActive && catalogCount > 0 ->
                "Показано ${species.size} из $catalogCount"
            else -> "Найдите птицу по названию, научному названию или семейству"
        }

    WingmarkTabScreen(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(bottom = WingmarkDimens.listGroupBottom),
        ) {
            item {
                WingmarkScreenHeader(
                    title = "Справочник",
                    subtitle = subtitle,
                )
            }
            item {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = WingmarkTheme.screenHorizontal),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WingmarkTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.weight(1f),
                        placeholder = "Найти",
                        leadingIcon = {
                            WingmarkIcon(
                                imageVector = WingmarkIcons.Search,
                                contentDescription = "Поиск",
                                tint = WingmarkTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        },
                    )
                    WingmarkIconButton(
                        onClick = { showFilters = true },
                        icon = WingmarkIcons.Tune,
                        contentDescription =
                            if (filter.isActive) {
                                "Фильтры, выбрано ${filter.activeGroupCount}"
                            } else {
                                "Фильтры"
                            },
                        tint =
                            if (filter.isActive) {
                                WingmarkTheme.colors.primary
                            } else {
                                WingmarkTheme.colors.onSurface
                            },
                    )
                }
            }
            if (filter.isActive) {
                item {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = WingmarkTheme.screenHorizontal,
                                    end = WingmarkTheme.screenHorizontal,
                                    top = 4.dp,
                                ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WingmarkText(
                            text = filterSummary(filter),
                            style = WingmarkTheme.typography.bodyMedium,
                            color = WingmarkTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        WingmarkTextButton(
                            text = "Сбросить",
                            onClick = onClearFilters,
                        )
                    }
                }
            }
            when {
                species.isEmpty() && (query.isNotBlank() || filter.isActive) -> {
                    item {
                        EmptyState(
                            title = "Ничего не найдено",
                            message =
                                if (filter.isActive) {
                                    "Смягчите фильтры или сбросьте их."
                                } else {
                                    "Проверьте написание или подберите вид на вкладке «Определить»."
                                },
                            icon = WingmarkIcons.Search,
                            primaryActionLabel = if (filter.isActive) "Сбросить фильтры" else null,
                            onPrimaryAction = if (filter.isActive) onClearFilters else null,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp),
                        )
                    }
                }
                species.isEmpty() && catalogImportInProgress -> {
                    item {
                        CatalogLoadStatus(
                            stage = catalogImportStage.ifBlank { "Открываем справочник" },
                            detail =
                                catalogImportDetail.ifBlank {
                                    "Открываем список птиц"
                                },
                            progress = catalogImportProgress,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = WingmarkTheme.screenHorizontal,
                                        vertical = 24.dp,
                                    ),
                        )
                    }
                }
                species.isEmpty() -> {
                    item {
                        EmptyState(
                            title = "Список видов ещё не загрузился",
                            message = "Подождите немного. Если список так и не появится, откройте приложение снова.",
                            useBrandMark = true,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp),
                        )
                    }
                }
                else -> {
                    itemsIndexed(species, key = { _, item -> item.id }) { index, item ->
                        WingmarkGroupedListItem(
                            index = index,
                            lastIndex = species.lastIndex,
                            modifier = Modifier.padding(top = if (index == 0) 12.dp else 0.dp),
                        ) {
                            SpeciesRow(
                                speciesId = item.id,
                                thumbnailAsset = item.thumbnailAsset,
                                commonNameRu = item.commonNameRu,
                                scientificName = item.scientificName,
                                onClick = { onSpeciesClick(item.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        CatalogFilterSheet(
            filter = filter,
            options = filterOptions,
            matchCount = species.size,
            onToggleSize = onToggleSize,
            onToggleHabitat = onToggleHabitat,
            onToggleColor = onToggleColor,
            onToggleBeak = onToggleBeak,
            onToggleBreedingStatus = onToggleBreedingStatus,
            onToggleFamily = onToggleFamily,
            onClearFilters = onClearFilters,
            onDismiss = { showFilters = false },
        )
    }
}

private fun filterSummary(filter: CatalogBrowseFilter): String {
    val parts = mutableListOf<String>()
    parts += filter.sizes.mapNotNull(SpeciesTraitLabels::sizeLabel)
    parts += filter.habitats.mapNotNull(SpeciesTraitLabels::habitatLabel)
    parts += filter.colors.mapNotNull(SpeciesTraitLabels::colorLabel)
    parts += filter.beaks.mapNotNull(SpeciesTraitLabels::beakLabel)
    parts += filter.breedingStatuses.map(SpeciesTraitLabels::breedingStatus)
    parts += filter.families.sorted()
    return parts.joinToString(" · ").ifBlank {
        "Фильтры: ${filter.activeGroupCount}"
    }
}
