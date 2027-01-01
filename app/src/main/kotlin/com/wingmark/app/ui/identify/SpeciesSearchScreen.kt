package com.wingmark.app.ui.identify

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.CatalogLoadStatus
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow
import com.wingmark.app.ui.components.WingmarkGroupedListItem
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.components.WingmarkTextField
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.database.entity.SpeciesEntity

@Composable
fun SpeciesSearchScreen(
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpeciesSearchViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val species by viewModel.species.collectAsStateWithLifecycle()
    val catalogImport by viewModel.catalogImport.collectAsStateWithLifecycle()
    SpeciesSearchContent(
        query = query,
        species = species,
        catalogImportInProgress = catalogImport.inProgress,
        catalogImportStage = catalogImport.stage,
        catalogImportDetail = catalogImport.detail,
        catalogImportProgress = catalogImport.progress,
        onQueryChange = viewModel::onQueryChange,
        onSpeciesClick = onSpeciesClick,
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
) {
    WingmarkTabScreen(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(bottom = WingmarkDimens.listGroupBottom),
        ) {
            item {
                WingmarkScreenHeader(
                    title = "Справочник",
                    subtitle = "Найдите птицу по названию, научному названию или семейству",
                )
            }
            item {
                WingmarkTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = WingmarkTheme.screenHorizontal),
                    placeholder = "Найдите птицу по названию, научному названию или семейству",
                    leadingIcon = {
                        WingmarkIcon(
                            imageVector = WingmarkIcons.Search,
                            contentDescription = "Поиск",
                            tint = WingmarkTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                )
            }
            when {
                species.isEmpty() && query.isNotBlank() -> {
                    item {
                        EmptyState(
                            title = "Ничего не найдено",
                            message = "Проверьте написание или подберите вид на вкладке «Определить».",
                            icon = WingmarkIcons.Search,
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
}
