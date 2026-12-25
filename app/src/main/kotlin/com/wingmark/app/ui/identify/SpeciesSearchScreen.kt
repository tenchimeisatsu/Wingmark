package com.wingmark.app.ui.identify

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow
import com.wingmark.app.ui.components.WingmarkIdentifyHero
import com.wingmark.app.ui.components.WingmarkInsetDivider
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkSectionLabel
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.components.WingmarkTextField
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.database.entity.SpeciesEntity

@Composable
fun SpeciesSearchScreen(
    onNavigateToSoundRecord: () -> Unit,
    onNavigateToManualWizard: () -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpeciesSearchViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val species by viewModel.species.collectAsStateWithLifecycle()
    val soundIdOnline = rememberNetworkOnline()
    SpeciesSearchContent(
        query = query,
        species = species,
        soundIdOnline = soundIdOnline,
        onQueryChange = viewModel::onQueryChange,
        onNavigateToSoundRecord = onNavigateToSoundRecord,
        onNavigateToManualWizard = onNavigateToManualWizard,
        onSpeciesClick = onSpeciesClick,
        modifier = modifier,
    )
}

@Composable
fun SpeciesSearchContent(
    query: String,
    species: List<SpeciesEntity>,
    soundIdOnline: Boolean,
    onQueryChange: (String) -> Unit,
    onNavigateToSoundRecord: () -> Unit,
    onNavigateToManualWizard: () -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkTabScreen(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = WingmarkDimens.listGroupBottom),
        ) {
            item {
                WingmarkScreenHeader(
                    title = "Найти",
                    subtitle = "Справочник птиц России: голос, имя или короткий опрос",
                )
            }
            item {
                WingmarkIdentifyHero(
                    onRecordSound = onNavigateToSoundRecord,
                    onManualWizard = onNavigateToManualWizard,
                    soundIdOnline = soundIdOnline,
                )
            }
            item {
                WingmarkSectionLabel(
                    text = "Справочник",
                    modifier = Modifier.padding(top = WingmarkDimens.sectionSpacing),
                )
                WingmarkTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = WingmarkTheme.screenHorizontal),
                    placeholder = "Название на русском или латыни",
                    leadingIcon = {
                        WingmarkIcon(
                            imageVector = WingmarkIcons.Search,
                            contentDescription = null,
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
                            message = "Проверьте написание или подберите вид по описанию.",
                            icon = WingmarkIcons.Search,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp),
                        )
                    }
                }
                species.isEmpty() -> {
                    item {
                        EmptyState(
                            title = "Справочник пока пуст",
                            message =
                                "Подождите загрузку или скачайте полный пакет в разделе Ещё → Справочник.",
                            useBrandMark = true,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp),
                        )
                    }
                }
                else -> {
                    item {
                        WingmarkListGroup(
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            species.forEachIndexed { index, item ->
                                if (index > 0) {
                                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                                }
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
}
