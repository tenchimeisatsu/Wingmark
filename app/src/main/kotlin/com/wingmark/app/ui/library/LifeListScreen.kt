package com.wingmark.app.ui.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow
import com.wingmark.app.ui.components.WingmarkInsetDivider
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.core.model.LifeListEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val lifeListDateFormatter =
    DateTimeFormatter
        .ofPattern("d MMM yyyy", Locale("ru"))
        .withZone(ZoneId.systemDefault())

@Composable
fun LifeListScreen(
    onNavigateToIdentify: () -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LifeListViewModel = hiltViewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    LifeListContent(
        entries = entries,
        onNavigateToIdentify = onNavigateToIdentify,
        onSpeciesClick = onSpeciesClick,
        modifier = modifier,
    )
}

@Composable
fun LifeListContent(
    entries: List<LifeListEntry>,
    onNavigateToIdentify: () -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkTabScreen(modifier = modifier) {
        if (entries.isEmpty()) {
            WingmarkScreenHeader(
                title = "Журнал",
                subtitle = "Личный список встреченных видов",
            )
            EmptyState(
                title = "Пока пусто",
                message = "Найдите вид в справочнике или запишите пение — и сохраните первую встречу.",
                useBrandMark = true,
                primaryActionLabel = "Найти вид",
                onPrimaryAction = onNavigateToIdentify,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )
        } else {
            WingmarkScreenHeader(
                title = "Журнал",
                subtitle = journalSubtitle(entries),
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = WingmarkDimens.listGroupBottom),
            ) {
                item {
                    WingmarkListGroup(modifier = Modifier.padding(top = 4.dp)) {
                        entries.forEachIndexed { index, entry ->
                            if (index > 0) {
                                WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                            }
                            SpeciesRow(
                                species = entry.species,
                                metaLine = formatLifeListMeta(entry),
                                showChevron = true,
                                onClick = { onSpeciesClick(entry.species.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun journalSubtitle(entries: List<LifeListEntry>): String {
    val speciesCount = entries.size
    val sightings = entries.sumOf { it.sightingCount }
    return "$speciesCount ${speciesWord(speciesCount)} · $sightings ${sightingWord(sightings)}"
}

private fun speciesWord(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "видов"
        mod10 == 1 -> "вид"
        mod10 in 2..4 -> "вида"
        else -> "видов"
    }
}

private fun sightingWord(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "встреч"
        mod10 == 1 -> "встреча"
        mod10 in 2..4 -> "встречи"
        else -> "встреч"
    }
}

private fun formatLifeListMeta(entry: LifeListEntry): String {
    val countLabel = sightingCountLabel(entry.sightingCount)
    val dateLabel = lifeListDateFormatter.format(Instant.ofEpochMilli(entry.lastSeen))
    return "$countLabel · $dateLabel"
}

private fun sightingCountLabel(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val word =
        when {
            mod100 in 11..14 -> "встреч"
            mod10 == 1 -> "встреча"
            mod10 in 2..4 -> "встречи"
            else -> "встреч"
        }
    return "$count $word"
}
