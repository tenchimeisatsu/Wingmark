package com.wingmark.app.ui.identify

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wingmark.app.catalog.SpeciesTraitLabels
import com.wingmark.app.domain.catalog.CatalogBrowseFilter
import com.wingmark.app.domain.catalog.CatalogBrowseFilterOptions
import com.wingmark.app.ui.components.WingmarkChoiceChip
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkListRow
import com.wingmark.app.ui.components.WingmarkModalSheet
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkTextButton
import com.wingmark.app.ui.components.WingmarkTextField
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.model.BreedingStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogFilterSheet(
    filter: CatalogBrowseFilter,
    options: CatalogBrowseFilterOptions,
    matchCount: Int,
    onToggleSize: (String) -> Unit,
    onToggleHabitat: (String) -> Unit,
    onToggleColor: (String) -> Unit,
    onToggleBeak: (String) -> Unit,
    onToggleBreedingStatus: (BreedingStatus) -> Unit,
    onToggleFamily: (String) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit,
) {
    var familyQuery by remember { mutableStateOf("") }
    val visibleFamilies =
        remember(options.families, familyQuery) {
            val needle = familyQuery.trim()
            options.families.filter { family ->
                needle.isEmpty() || family.contains(needle, ignoreCase = true)
            }
        }

    WingmarkModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .padding(horizontal = WingmarkTheme.screenHorizontal)
                    .padding(bottom = 16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WingmarkText(
                        text = "Фильтры",
                        style = WingmarkTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                    )
                    if (filter.isActive) {
                        WingmarkTextButton(
                            text = "Сбросить",
                            onClick = onClearFilters,
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FilterChipGroup(
                        title = "Размер",
                        values = options.sizes,
                        selected = filter.sizes,
                        label = { SpeciesTraitLabels.sizeLabel(it) ?: it },
                        onToggle = onToggleSize,
                    )
                    FilterChipGroup(
                        title = "Место",
                        values = options.habitats,
                        selected = filter.habitats,
                        label = { SpeciesTraitLabels.habitatLabel(it) ?: it },
                        onToggle = onToggleHabitat,
                    )
                    FilterChipGroup(
                        title = "Окраска",
                        values = options.colors,
                        selected = filter.colors,
                        label = { SpeciesTraitLabels.colorLabel(it) ?: it },
                        onToggle = onToggleColor,
                    )
                    FilterChipGroup(
                        title = "Клюв",
                        values = options.beaks,
                        selected = filter.beaks,
                        label = { SpeciesTraitLabels.beakLabel(it) ?: it },
                        onToggle = onToggleBeak,
                    )
                    FilterChipGroup(
                        title = "Статус в России",
                        values = options.breedingStatuses,
                        selected = filter.breedingStatuses,
                        label = SpeciesTraitLabels::breedingStatus,
                        onToggle = onToggleBreedingStatus,
                    )
                    if (options.families.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            WingmarkText(
                                text = "Семейство",
                                style = WingmarkTheme.typography.labelLarge,
                                color = WingmarkTheme.colors.primary,
                            )
                            WingmarkTextField(
                                value = familyQuery,
                                onValueChange = { familyQuery = it },
                                placeholder = "Семейство",
                                leadingIcon = {
                                    WingmarkIcon(
                                        imageVector = WingmarkIcons.Search,
                                        contentDescription = null,
                                        tint = WingmarkTheme.colors.onSurfaceVariant,
                                    )
                                },
                            )
                            visibleFamilies.forEach { family ->
                                val selected = family in filter.families
                                WingmarkListRow(
                                    headline = family,
                                    onClick = { onToggleFamily(family) },
                                    trailing =
                                        if (selected) {
                                            {
                                                WingmarkIcon(
                                                    imageVector = WingmarkIcons.Check,
                                                    contentDescription = "Выбрано",
                                                    tint = WingmarkTheme.colors.primary,
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                )
                            }
                        }
                    }
                }
            }
            WingmarkPrimaryButton(
                text = "Показать ${speciesCountLabel(matchCount)}",
                onClick = onDismiss,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> FilterChipGroup(
    title: String,
    values: List<T>,
    selected: Set<T>,
    label: (T) -> String,
    onToggle: (T) -> Unit,
) {
    if (values.isEmpty()) {
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WingmarkText(
            text = title,
            style = WingmarkTheme.typography.labelLarge,
            color = WingmarkTheme.colors.primary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            values.forEach { value ->
                WingmarkChoiceChip(
                    label = label(value),
                    selected = value in selected,
                    onClick = { onToggle(value) },
                )
            }
        }
    }
}

internal fun speciesCountLabel(count: Int): String {
    val n = count % 100
    val n1 = n % 10
    val word =
        when {
            n in 11..14 -> "видов"
            n1 == 1 -> "вид"
            n1 in 2..4 -> "вида"
            else -> "видов"
        }
    return "$count $word"
}
