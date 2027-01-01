package com.wingmark.app.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow
import com.wingmark.app.ui.components.WingmarkGroupedListItem
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkSectionLabel
import com.wingmark.app.ui.components.WingmarkSegmentedControl
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.model.LifeListEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val journalDayFormatter =
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ru"))

private val journalTimeFormatter =
    DateTimeFormatter
        .ofPattern("HH:mm", Locale("ru"))
        .withZone(ZoneId.systemDefault())

private val lifeListDateFormatter =
    DateTimeFormatter
        .ofPattern("d MMM yyyy", Locale("ru"))
        .withZone(ZoneId.systemDefault())

@Composable
fun JournalScreen(
    onNavigateToCatalog: () -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
    onPhotoSightingsClick: (speciesId: String, sightingIds: List<String>) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: JournalViewModel = hiltViewModel(),
) {
    val sightings by viewModel.sightings.collectAsStateWithLifecycle()
    val lifeList by viewModel.lifeList.collectAsStateWithLifecycle()
    val photoSightingIdsBySpecies by viewModel.photoSightingIdsBySpecies.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableIntStateOf(0) }
    JournalContent(
        sightings = sightings,
        lifeList = lifeList,
        photoSightingIdsBySpecies = photoSightingIdsBySpecies,
        mode = mode,
        onModeChange = { mode = it },
        onNavigateToCatalog = onNavigateToCatalog,
        onSpeciesClick = onSpeciesClick,
        onSightingClick = onSightingClick,
        onPhotoSightingsClick = onPhotoSightingsClick,
        modifier = modifier,
    )
}

@Composable
fun JournalContent(
    sightings: List<JournalSightingItem>,
    lifeList: List<LifeListEntry>,
    photoSightingIdsBySpecies: Map<String, List<String>> = emptyMap(),
    mode: Int,
    onModeChange: (Int) -> Unit,
    onNavigateToCatalog: () -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
    onPhotoSightingsClick: (speciesId: String, sightingIds: List<String>) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    WingmarkTabScreen(modifier = modifier) {
        if (mode == 0) {
            SightingFeed(
                sightings = sightings,
                subtitle = journalFeedSubtitle(sightings.size),
                mode = mode,
                onModeChange = onModeChange,
                onNavigateToCatalog = onNavigateToCatalog,
                onSightingClick = onSightingClick,
            )
        } else {
            LifeListPane(
                entries = lifeList,
                photoSightingIdsBySpecies = photoSightingIdsBySpecies,
                subtitle = journalLifeListSubtitle(lifeList),
                mode = mode,
                onModeChange = onModeChange,
                onNavigateToCatalog = onNavigateToCatalog,
                onSpeciesClick = onSpeciesClick,
                onPhotoSightingsClick = onPhotoSightingsClick,
            )
        }
    }
}

@Composable
private fun JournalHeader(
    subtitle: String,
    mode: Int,
    onModeChange: (Int) -> Unit,
) {
    WingmarkScreenHeader(
        title = "Журнал",
        subtitle = subtitle,
    )
    WingmarkSegmentedControl(
        options = listOf(0 to "Встречи", 1 to "Встреченные виды"),
        selected = mode,
        onSelected = onModeChange,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 8.dp),
    )
}

@Composable
private fun SightingFeed(
    sightings: List<JournalSightingItem>,
    subtitle: String,
    mode: Int,
    onModeChange: (Int) -> Unit,
    onNavigateToCatalog: () -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
) {
    if (sightings.isEmpty()) {
        Column {
            JournalHeader(subtitle = subtitle, mode = mode, onModeChange = onModeChange)
            EmptyState(
                title = "Пока нет встреч",
                message = "Откройте вид в справочнике и запишите первую встречу.",
                useBrandSilhouette = true,
                primaryActionLabel = "Открыть справочник",
                onPrimaryAction = onNavigateToCatalog,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }
    val grouped =
        remember(sightings) {
            sightings.groupBy { item ->
                Instant.ofEpochMilli(item.sighting.observedAtEpoch)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
            }
        }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = WingmarkDimens.listGroupBottom),
    ) {
        item(key = "journal-header") {
            JournalHeader(subtitle = subtitle, mode = mode, onModeChange = onModeChange)
        }
        grouped.forEach { (day, rows) ->
            item(key = "day-$day") {
                WingmarkSectionLabel(
                    text = journalDayFormatter.format(day),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            itemsIndexed(rows, key = { _, item -> item.sighting.id }) { index, item ->
                val species = item.species
                val time = journalTimeFormatter.format(Instant.ofEpochMilli(item.sighting.observedAtEpoch))
                val place =
                    item.sighting.placeLabel.takeIf { it.isNotBlank() }
                val note = item.sighting.note.takeIf { it.isNotBlank() }
                val source =
                    when (item.sighting.idSource) {
                        com.wingmark.core.model.IdSource.BIRDNET -> "по пению"
                        com.wingmark.core.model.IdSource.MANUAL -> "вручную"
                    }
                WingmarkGroupedListItem(
                    index = index,
                    lastIndex = rows.lastIndex,
                ) {
                    SpeciesRow(
                        speciesId = item.sighting.speciesId,
                        thumbnailAsset = species?.thumbnailAsset,
                        commonNameRu = species?.commonNameRu ?: "Вид",
                        scientificName = species?.scientificName.orEmpty(),
                        metaLine = listOfNotNull(time, place, source, note).joinToString(" · "),
                        onClick = { onSightingClick(item.sighting.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LifeListPane(
    entries: List<LifeListEntry>,
    photoSightingIdsBySpecies: Map<String, List<String>>,
    subtitle: String,
    mode: Int,
    onModeChange: (Int) -> Unit,
    onNavigateToCatalog: () -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    onPhotoSightingsClick: (speciesId: String, sightingIds: List<String>) -> Unit,
) {
    if (entries.isEmpty()) {
        Column {
            JournalHeader(subtitle = subtitle, mode = mode, onModeChange = onModeChange)
            EmptyState(
                title = "Пока нет видов",
                message = "Здесь появятся виды из ваших встреч.",
                useBrandSilhouette = true,
                primaryActionLabel = "Открыть справочник",
                onPrimaryAction = onNavigateToCatalog,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = WingmarkDimens.listGroupBottom),
    ) {
        item(key = "journal-header") {
            JournalHeader(subtitle = subtitle, mode = mode, onModeChange = onModeChange)
        }
        itemsIndexed(entries, key = { _, entry -> entry.species.id }) { index, entry ->
            WingmarkGroupedListItem(
                index = index,
                lastIndex = entries.lastIndex,
            ) {
                Column {
                    SpeciesRow(
                        species = entry.species,
                        metaLine = formatLifeListMeta(entry),
                        onClick = { onSpeciesClick(entry.species.id) },
                    )
                    val photoSightingIds = photoSightingIdsBySpecies[entry.species.id].orEmpty()
                    if (photoSightingIds.isNotEmpty()) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .padding(start = 16.dp + WingmarkDimens.iconAvatarSize + 14.dp, end = 16.dp)
                                    .semantics { role = Role.Button }
                                    .clickable {
                                        onPhotoSightingsClick(entry.species.id, photoSightingIds)
                                    },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            WingmarkText(
                                text = "Фото встреч",
                                style = WingmarkTheme.typography.labelLarge,
                                color = WingmarkTheme.colors.accent,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun journalFeedSubtitle(count: Int): String =
    if (count == 0) {
        "Лента встреч по датам"
    } else {
        "$count ${sightingWord(count)}"
    }

private fun journalLifeListSubtitle(entries: List<LifeListEntry>): String {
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
    val countLabel = "${entry.sightingCount} ${sightingWord(entry.sightingCount)}"
    val dateLabel = lifeListDateFormatter.format(Instant.ofEpochMilli(entry.lastSeen))
    val family = entry.species.familyRu.takeIf { it.isNotBlank() }
    return listOfNotNull(countLabel, "последняя встреча $dateLabel", family).joinToString(" · ")
}
