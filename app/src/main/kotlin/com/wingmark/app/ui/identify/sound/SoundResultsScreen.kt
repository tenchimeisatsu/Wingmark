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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkTextButton
import com.wingmark.app.ui.components.WingmarkListCard
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.theme.WingmarkDimens
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.ConfidenceChip
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow
import com.wingmark.app.ui.sighting.SaveSightingSheet
import com.wingmark.app.ui.sighting.SoundSightingContext

@Composable
fun SoundResultsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSpeciesDetail: (speciesId: String) -> Unit,
    onNavigateToManualWizard: () -> Unit,
    onNavigateToManualSearch: () -> Unit,
    onSavedToJournal: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SoundResultsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var soundSaveContext by remember { mutableStateOf<SoundSightingContext?>(null) }

    soundSaveContext?.let { context ->
        SaveSightingSheet(
            fromSoundId = context,
            onDismiss = { soundSaveContext = null },
            onSaved = {
                soundSaveContext = null
                viewModel.clearIdentifySession()
                onSavedToJournal()
            },
        )
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Кто поёт?",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        when {
            uiState.isEmpty -> {
                EmptyState(
                    title = "Не удалось угадать",
                    message =
                        "По этой записи нет подходящих видов из списка РФ. " +
                            "Попробуйте записать ещё раз или подберите вид по описанию.",
                    icon = Icons.Outlined.Mic,
                    primaryActionLabel = "Подбор по описанию",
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
                            text = "До пяти ближайших вариантов — только виды из списка РФ",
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
                        val expanded = uiState.expandedSpeciesId == row.speciesId
                        WingmarkListCard {
                            Column(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(),
                            ) {
                                SpeciesRow(
                                    speciesId = row.speciesId,
                                    thumbnailAsset = row.thumbnailAsset,
                                    commonNameRu = row.commonNameRu,
                                    scientificName = row.scientificName,
                                    showChevron = false,
                                    onClick = { viewModel.toggleExpanded(row.speciesId) },
                                )
                                ConfidenceChip(
                                    percent = row.confidencePercent,
                                    modifier =
                                        Modifier.padding(
                                            start = WingmarkDimens.listRowDividerIndent,
                                            end = WingmarkTheme.screenHorizontal,
                                            bottom = if (expanded) 0.dp else 12.dp,
                                        ),
                                )
                                if (expanded) {
                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = WingmarkTheme.screenHorizontal,
                                                    end = WingmarkTheme.screenHorizontal,
                                                    bottom = 16.dp,
                                                ),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        row.descriptionShort?.let { description ->
                                            WingmarkText(
                                                text = description,
                                                style = WingmarkTheme.typography.bodyMedium,
                                                color = WingmarkTheme.colors.onSurfaceVariant,
                                            )
                                        }
                                        WingmarkTextButton(
                                            text = "Подробнее о виде",
                                            onClick = { onNavigateToSpeciesDetail(row.speciesId) },
                                        )
                                        val audioPath = viewModel.recordedAudioFilePath()
                                        WingmarkPrimaryButton(
                                            text = "Верно, в журнал",
                                            onClick = {
                                                if (audioPath != null) {
                                                    soundSaveContext =
                                                        SoundSightingContext(
                                                            speciesId = row.speciesId,
                                                            commonNameRu = row.commonNameRu,
                                                            scientificName = row.scientificName,
                                                            audioFilePath = audioPath,
                                                            confidence = row.confidence,
                                                        )
                                                }
                                            },
                                            enabled = audioPath != null,
                                        )
                                    }
                                }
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
                                text = "Подбор по описанию",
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
