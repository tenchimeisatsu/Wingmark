package com.wingmark.app.ui.library
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkListRow
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkTabBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesThumbnail
import com.wingmark.app.ui.components.SpeciesThumbnailShape
import com.wingmark.app.ui.components.WingmarkListCard
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.ContentScale
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.core.map.MapPin
import com.wingmark.core.map.MapProvider
import com.wingmark.core.map.MapViewState
import com.wingmark.core.map.NoOpMapProvider
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.Species
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class SpeciesDetailTab(val title: String) {
    Sightings("Встречи"),
    Map("Карта"),
    About("О виде"),
}

private val sightingDateTimeFormatter =
    DateTimeFormatter
        .ofPattern("d MMM yyyy, HH:mm", Locale("ru"))
        .withZone(ZoneId.systemDefault())

@Composable
fun SpeciesDetailScreen(
    onNavigateBack: () -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpeciesDetailViewModel = hiltViewModel(),
) {
    val species by viewModel.species.collectAsStateWithLifecycle()
    val sightings by viewModel.sightings.collectAsStateWithLifecycle()
    val mapViewState by viewModel.mapViewState.collectAsStateWithLifecycle()
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    SpeciesDetailContent(
        species = species,
        sightings = sightings,
        mapProvider = viewModel.mapProvider,
        mapViewState = mapViewState,
        selectedTabIndex = selectedTabIndex,
        onTabSelected = { selectedTabIndex = it },
        onNavigateBack = onNavigateBack,
        onSightingClick = onSightingClick,
        modifier = modifier,
    )
}

@Composable
fun SpeciesDetailContent(
    species: Species?,
    sightings: List<Sighting>,
    mapProvider: MapProvider,
    mapViewState: MapViewState,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = SpeciesDetailTab.entries
    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = species?.commonNameRu ?: "Вид",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            species?.let { speciesHeader(it) }
            WingmarkTabBar(
                labels = tabs.map { it.title },
                selectedIndex = selectedTabIndex,
                onTabSelected = onTabSelected,
            )
            when (tabs[selectedTabIndex.coerceIn(0, tabs.lastIndex)]) {
                SpeciesDetailTab.Sightings ->
                    SightingsTimeline(
                        sightings = sightings,
                        onSightingClick = onSightingClick,
                    )
                SpeciesDetailTab.Map ->
                    SpeciesMapTab(
                        mapProvider = mapProvider,
                        mapViewState = mapViewState,
                        onPinClick = { pin -> onSightingClick(pin.id) },
                    )
                SpeciesDetailTab.About ->
                    AboutSpecies(
                        species = species,
                    )
            }
        }
    }
}

@Composable
private fun speciesHeader(species: Species) {
    SpeciesThumbnail(
        species = species,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 8.dp)
                .height(280.dp),
        shape = SpeciesThumbnailShape.RoundedRect,
        contentScale = ContentScale.Crop,
    )
    WingmarkListCard {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            WingmarkText(
                text = species.commonNameRu,
                style = WingmarkTheme.typography.headlineMedium,
                color = WingmarkTheme.colors.onSurface,
            )
            WingmarkText(
                text = species.scientificName,
                style =
                    WingmarkTheme.typography.titleMedium.copy(
                        fontStyle = FontStyle.Italic,
                    ),
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
            WingmarkText(
                text = species.familyRu,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun SightingsTimeline(
    sightings: List<Sighting>,
    onSightingClick: (sightingId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sightings.isEmpty()) {
        EmptyState(
            title = "Нет встреч",
            message = "Сохраните встречу с этим видом через поиск или запись пения.",
            icon = WingmarkIcons.Bird,
            modifier = modifier.fillMaxSize(),
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
    ) {
        items(sightings, key = { it.id }) { sighting ->
            WingmarkListCard(onClick = { onSightingClick(sighting.id) }) {
                SightingTimelineRow(
                    sighting = sighting,
                    onClick = null,
                )
            }
        }
    }
}

@Composable
private fun SightingTimelineRow(
    sighting: Sighting,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val placeLine =
        sighting.placeLabel.takeIf { it.isNotBlank() }
            ?: if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                formatCoordinates(sighting.latitude, sighting.longitude)
            } else {
                null
            }

    WingmarkListRow(
        modifier = modifier,
        headline = sightingDateTimeFormatter.format(Instant.ofEpochMilli(sighting.observedAtEpoch)),
        onClick = onClick,
        supportingContent = {
            Column {
                if (placeLine != null) {
                    WingmarkText(
                        text = placeLine,
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                }
                if (sighting.note.isNotBlank()) {
                    WingmarkText(
                        text = sighting.note,
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = if (placeLine != null) 4.dp else 0.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun SpeciesMapTab(
    mapProvider: MapProvider,
    mapViewState: MapViewState,
    onPinClick: (MapPin) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isNetworkAvailable = rememberNetworkOnline()
    if (mapViewState.pins.isEmpty()) {
        EmptyState(
            title = "Нет точек на карте",
            message = "При сохранении встречи разрешите доступ к местоположению.",
            icon = WingmarkIcons.Map,
            modifier = modifier.fillMaxSize(),
        )
        return
    }

    val fallback = remember { NoOpMapProvider() }
    val showInteractiveMap = mapProvider.canShowInteractiveMap(isNetworkAvailable)
    Column(modifier = modifier.fillMaxSize()) {
        if (showInteractiveMap) {
            mapProvider.MapView(
                state = mapViewState,
                modifier = Modifier.fillMaxSize(),
                onPinClick = onPinClick,
            )
        } else {
            fallback.MapView(
                state = mapViewState,
                modifier = Modifier.fillMaxSize(),
                onPinClick = onPinClick,
            )
        }
    }
}

@Composable
private fun AboutSpecies(
    species: Species?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(WingmarkTheme.screenHorizontal),
    ) {
        WingmarkText(
            text = "О виде",
            style = WingmarkTheme.typography.titleMedium,
            color = WingmarkTheme.colors.onSurface,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (species == null) {
            EmptyState(
                title = "Описание недоступно",
                message = "Вид не найден в локальном справочнике.",
                icon = WingmarkIcons.Bird,
            )
        } else {
            WingmarkText(
                text = species.familyRu,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.primary,
            )
            WingmarkText(
                text = breedingStatusLabel(species),
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            WingmarkText(
                text = species.descriptionShort.ifBlank { "Краткое описание пока не заполнено." },
                style = WingmarkTheme.typography.bodyLarge,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
    }
}

private fun breedingStatusLabel(species: Species): String =
    when (species.breedingStatus) {
        com.wingmark.core.model.BreedingStatus.NESTING -> "Гнездится в России"
        com.wingmark.core.model.BreedingStatus.MIGRANT -> "Пролётный вид"
        com.wingmark.core.model.BreedingStatus.VAGRANT -> "Залётный вид"
        com.wingmark.core.model.BreedingStatus.EXTINCT_LOCAL -> "Локально исчезнувший"
    }

private fun formatCoordinates(
    latitude: Double,
    longitude: Double,
): String = "%.5f, %.5f".format(Locale.US, latitude, longitude)
