package com.wingmark.app.ui.identify.manual
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkRadioRow
import com.wingmark.app.ui.components.WingmarkLinearProgress
import com.wingmark.app.ui.components.WingmarkListCard
import com.wingmark.app.ui.components.WingmarkLoadingBlock
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkTextButton
import com.wingmark.app.ui.theme.WingmarkDimens
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow
import com.wingmark.core.database.entity.SpeciesEntity

@Composable
fun ManualWizardScreen(
    onNavigateBack: () -> Unit,
    onNavigateToNameSearch: () -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ManualWizardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title =
            if (uiState.showResults) {
                "Подходящие виды"
            } else {
                "Подбор по признакам"
            },
        onNavigateBack = {
            if (viewModel.canGoBack()) {
                viewModel.onPreviousStep()
            } else {
                onNavigateBack()
            }
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                WingmarkLoadingBlock(
                    message = "Готовим подбор…",
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                )
            }
            uiState.loadError != null -> {
                EmptyState(
                    title = "Справочник недоступен",
                    message = uiState.loadError ?: "Не удалось открыть справочник для подбора.",
                    icon = WingmarkIcons.Search,
                    primaryActionLabel = "Закрыть",
                    onPrimaryAction = onNavigateBack,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                )
            }
            uiState.showResults -> {
                ManualResultsContent(
                    species = uiState.resultSpecies,
                    isLoading = uiState.isLoadingResults,
                    modifier = Modifier.padding(innerPadding),
                    onSpeciesClick = { onSpeciesClick(it.id) },
                    onNameSearch = onNavigateToNameSearch,
                )
            }
            else -> {
                val step = uiState.steps[uiState.currentStepIndex]
                ManualWizardStepContent(
                    stepIndex = uiState.currentStepIndex,
                    stepCount = uiState.steps.size,
                    step = step,
                    remainingCount = uiState.remainingCount,
                    selectedValues = uiState.filterState.selections[step.traitKey].orEmpty(),
                    showDisclaimer = step.traitKey == com.wingmark.app.domain.manual.SpeciesTraitKeys.PRIMARY_COLOR,
                    traitStepCount = uiState.steps.count { it.kind == ManualWizardStepKind.TRAIT },
                    filterState = uiState.filterState,
                    steps = uiState.steps,
                    returnToReview = uiState.returnToReview,
                    modifier = Modifier.padding(innerPadding),
                    onToggleOption = { value ->
                        viewModel.onToggleOption(step.traitKey, value, step.multiSelect)
                    },
                    onSkip = viewModel::onSkipStep,
                    onNext = viewModel::onNextStep,
                    onEditTrait = viewModel::onEditTrait,
                    onNameSearch = onNavigateToNameSearch,
                )
            }
        }
    }
}

@Composable
private fun ManualWizardStepContent(
    stepIndex: Int,
    stepCount: Int,
    step: ManualWizardStepDef,
    remainingCount: Int,
    selectedValues: Set<String>,
    showDisclaimer: Boolean,
    traitStepCount: Int,
    filterState: com.wingmark.app.domain.manual.FilterState,
    steps: List<ManualWizardStepDef>,
    returnToReview: Boolean,
    onToggleOption: (String) -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onEditTrait: (String) -> Unit,
    onNameSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = WingmarkTheme.screenHorizontal),
    ) {
        WingmarkText(
            text = "Шаг ${stepIndex + 1} из $stepCount",
            style = WingmarkTheme.typography.labelLarge,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        WingmarkLinearProgress(
            progress = { (stepIndex + 1).toFloat() / stepCount.toFloat() },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        WingmarkText(
            text = formatRemainingCount(remainingCount),
            style = WingmarkTheme.typography.titleMedium,
            color = WingmarkTheme.colors.primary,
        )
        Spacer(modifier = Modifier.height(16.dp))
        WingmarkText(
            text = step.title,
            style = WingmarkTheme.typography.headlineSmall,
        )
        step.hint?.let { hint ->
            Spacer(modifier = Modifier.height(4.dp))
            WingmarkText(
                text = hint,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
        if (showDisclaimer) {
            Spacer(modifier = Modifier.height(12.dp))
            WingmarkText(
                text =
                    "У молодых и у самок окраска часто другая. Если не уверены — пропустите шаг.",
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (step.kind) {
                ManualWizardStepKind.INTRO -> {
                    WingmarkText(
                        text = "${traitStepCount} ${questionWord(traitStepCount)}: размер, место, цвет, клюв и ноги. Подбор работает без сети.",
                        style = WingmarkTheme.typography.bodyLarge,
                    )
                }
                ManualWizardStepKind.REVIEW -> {
                    steps.filter { it.kind == ManualWizardStepKind.TRAIT }.forEach { traitStep ->
                        val labels =
                            traitStep.options
                                .filter { it.value in filterState.selections[traitStep.traitKey].orEmpty() }
                                .joinToString(", ") { it.labelRu }
                                .ifBlank { "Признак не выбран" }
                        ManualReviewAnswerRow(
                            title = traitStep.title,
                            labels = labels,
                            onClick = { onEditTrait(traitStep.traitKey) },
                        )
                    }
                }
                ManualWizardStepKind.TRAIT -> {
                    step.options.forEach { option ->
                        WingmarkRadioRow(
                            label = option.labelRu,
                            selected = option.value in selectedValues,
                            multiSelect = step.multiSelect,
                            leading =
                                if (traitShowsLeading(step.traitKey)) {
                                    {
                                        TraitOptionLeading(
                                            traitKey = step.traitKey,
                                            value = option.value,
                                        )
                                    }
                                } else {
                                    null
                                },
                            onClick = { onToggleOption(option.value) },
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        WingmarkTextButton(
            text = "Искать по названию",
            onClick = onNameSearch,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (WingmarkTheme.compactWidth || WingmarkTheme.coverWidth) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WingmarkPrimaryButton(
                    text =
                        when {
                            step.kind == ManualWizardStepKind.INTRO -> "Начать"
                            stepIndex == stepCount - 1 -> "К результатам"
                            returnToReview -> "К проверке"
                            else -> "Далее"
                        },
                    onClick = onNext,
                )
                if (step.kind == ManualWizardStepKind.TRAIT) {
                    WingmarkSecondaryButton(
                        text = "Пропустить",
                        onClick = onSkip,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (step.kind == ManualWizardStepKind.TRAIT) {
                    WingmarkSecondaryButton(
                        text = "Пропустить",
                        onClick = onSkip,
                        modifier = Modifier.weight(1f),
                        fillMaxWidth = false,
                    )
                }
                WingmarkPrimaryButton(
                    text =
                        when {
                            step.kind == ManualWizardStepKind.INTRO -> "Начать"
                            stepIndex == stepCount - 1 -> "К результатам"
                            returnToReview -> "К проверке"
                            else -> "Далее"
                        },
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = false,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ManualReviewAnswerRow(
    title: String,
    labels: String,
    onClick: () -> Unit,
) {
    WingmarkSurface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    role = Role.Button
                    contentDescription = "$title. $labels"
                },
        onClick = onClick,
        shape = WingmarkTheme.shapes.large,
        color = WingmarkTheme.colors.surface,
        borderColor = WingmarkTheme.colors.outlineVariant,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                WingmarkText(
                    text = title,
                    style = WingmarkTheme.typography.labelLarge,
                    color = WingmarkTheme.colors.primary,
                )
                WingmarkText(
                    text = labels,
                    style = WingmarkTheme.typography.bodyLarge,
                )
            }
            WingmarkIcon(
                imageVector = WingmarkIcons.Chevron,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ManualResultsContent(
    species: List<SpeciesEntity>,
    isLoading: Boolean,
    onSpeciesClick: (SpeciesEntity) -> Unit,
    onNameSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (isLoading) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WingmarkLoadingIndicator()
            }
        }
        when {
            !isLoading && species.isEmpty() -> {
                EmptyState(
                    title = "Ни одного вида не осталось",
                    message = "Вернитесь к шагам и снимите слишком строгий признак.",
                    icon = WingmarkIcons.Search,
                    primaryActionLabel = "Искать по названию",
                    onPrimaryAction = onNameSearch,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            species.isNotEmpty() -> {
                WingmarkText(
                    text = "Найдено ${species.size} ${formatSpeciesCountLabel(species.size)}",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier =
                        Modifier.padding(
                            horizontal = WingmarkTheme.screenHorizontal,
                            vertical = 8.dp,
                        ),
                )
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(species, key = { it.id }) { item ->
                        WingmarkListCard(onClick = { onSpeciesClick(item) }) {
                            SpeciesRow(
                                speciesId = item.id,
                                thumbnailAsset = item.thumbnailAsset,
                                commonNameRu = item.commonNameRu,
                                scientificName = item.scientificName,
                                onClick = null,
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun formatRemainingCount(count: Int): String = "Осталось $count ${formatSpeciesCountLabel(count)}"

internal fun formatSpeciesCountLabel(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        mod100 in 11..14 -> "видов"
        mod10 == 1 -> "вид"
        mod10 in 2..4 -> "вида"
        else -> "видов"
    }
}

internal fun questionWord(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        mod100 in 11..14 -> "вопросов"
        mod10 == 1 -> "вопрос"
        mod10 in 2..4 -> "вопроса"
        else -> "вопросов"
    }
}
