package com.wingmark.app.ui.identify.sound
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkListCard
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.theme.WingmarkDimens
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.ConfidenceChip
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow

@Composable
fun SoundResultsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSpeciesDetail: (speciesId: String) -> Unit,
    onNavigateToManualWizard: () -> Unit,
    onNavigateToManualSearch: () -> Unit,
    onLogSighting: (speciesId: String, audioFilePath: String, confidence: Float) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SoundResultsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Кто на записи?",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        when {
            uiState.isEmpty -> {
                EmptyState(
                    title = "Вид не определился",
                    message =
                        "В списке птиц России совпадений нет. " +
                            "Запишите ещё раз или подберите вид по признакам.",
                    icon = WingmarkIcons.Mic,
                    primaryActionLabel = "Подбор по признакам",
                    onPrimaryAction = {
                        viewModel.prepareManualWizardFullCatalog()
                        onNavigateToManualWizard()
                    },
                    secondaryActionLabel = "Искать по названию",
                    onSecondaryAction = onNavigateToManualSearch,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                )
            }
            else -> {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                ) {
                    item {
                        WingmarkText(
                            text = "До пяти вариантов. Откройте вид и сверьте его по фотографиям.",
                            style = WingmarkTheme.typography.bodyMedium,
                            color = WingmarkTheme.colors.onSurfaceVariant,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = WingmarkTheme.screenHorizontal,
                                        vertical = 12.dp,
                                    ),
                        )
                    }
                    items(uiState.rows, key = { it.speciesId }) { row ->
                        WingmarkListCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                SpeciesRow(
                                    speciesId = row.speciesId,
                                    thumbnailAsset = row.thumbnailAsset,
                                    commonNameRu = row.commonNameRu,
                                    scientificName = row.scientificName,
                                    showChevron = true,
                                    onClick = { onNavigateToSpeciesDetail(row.speciesId) },
                                )
                                row.descriptionShort?.let { text ->
                                    WingmarkText(
                                        text = text,
                                        style = WingmarkTheme.typography.bodySmall,
                                        color = WingmarkTheme.colors.onSurfaceVariant,
                                        modifier =
                                            Modifier.padding(
                                                start = WingmarkDimens.listRowDividerIndent,
                                                end = WingmarkTheme.screenHorizontal,
                                            ),
                                    )
                                }
                                ConfidenceChip(
                                    percent = row.confidencePercent,
                                    modifier =
                                        Modifier.padding(
                                            start = WingmarkDimens.listRowDividerIndent,
                                            end = WingmarkTheme.screenHorizontal,
                                            top = 8.dp,
                                            bottom = 10.dp,
                                        ),
                                )
                                val audioPath = viewModel.recordedAudioFilePath()
                                WingmarkPrimaryButton(
                                    text = "Записать встречу",
                                    onClick = {
                                        if (audioPath != null) {
                                            onLogSighting(row.speciesId, audioPath, row.confidence)
                                        }
                                    },
                                    enabled = audioPath != null,
                                    modifier =
                                        Modifier.padding(
                                            horizontal = WingmarkTheme.screenHorizontal,
                                            vertical = 8.dp,
                                        ),
                                )
                            }
                        }
                    }
                    item {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(WingmarkTheme.screenHorizontal),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            WingmarkSecondaryButton(
                                text = "Подбор по признакам",
                                onClick = {
                                    viewModel.prepareManualWizardFromSoundResults()
                                    onNavigateToManualWizard()
                                },
                            )
                            WingmarkSecondaryButton(
                                text = "Искать по названию",
                                onClick = onNavigateToManualSearch,
                            )
                        }
                    }
                }
            }
        }
    }
}
