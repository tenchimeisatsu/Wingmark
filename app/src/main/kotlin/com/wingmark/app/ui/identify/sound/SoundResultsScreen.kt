package com.wingmark.app.ui.identify.sound
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkListCard
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.ConfidenceChip
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesThumbnail
import com.wingmark.app.ui.components.WingmarkIcon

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
                                SoundResultHeader(
                                    row = row,
                                    onClick = { onNavigateToSpeciesDetail(row.speciesId) },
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

@Composable
private fun SoundResultHeader(
    row: SoundResultRowUi,
    onClick: () -> Unit,
) {
    val accessibilityLabel =
        "${row.commonNameRu}. ${row.scientificName}. совпадение ${row.confidencePercent}%"
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    role = Role.Button
                    contentDescription = accessibilityLabel
                }
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SpeciesThumbnail(
            speciesId = row.speciesId,
            thumbnailAsset = row.thumbnailAsset,
            scientificName = row.scientificName,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            WingmarkText(
                text = row.commonNameRu,
                style = WingmarkTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            WingmarkText(
                text = row.scientificName,
                style =
                    WingmarkTheme.typography.bodyMedium.copy(
                        fontStyle = FontStyle.Italic,
                    ),
                color = WingmarkTheme.colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            ConfidenceChip(
                percent = row.confidencePercent,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        WingmarkIcon(
            imageVector = WingmarkIcons.Chevron,
            contentDescription = null,
            tint = WingmarkTheme.colors.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}
