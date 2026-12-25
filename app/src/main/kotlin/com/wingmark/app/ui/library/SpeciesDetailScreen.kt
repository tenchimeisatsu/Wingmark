package com.wingmark.app.ui.library

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.SpeciesReferenceArticle
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.components.SpeciesPhotoGallery
import com.wingmark.app.ui.components.WingmarkChoiceChip
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkListRow
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.map.MapProvider
import com.wingmark.core.map.MapViewState
import com.wingmark.core.map.NoOpMapProvider
import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.Species
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val sightingDateTimeFormatter =
    DateTimeFormatter
        .ofPattern("d MMM yyyy, HH:mm", Locale("ru"))
        .withZone(ZoneId.systemDefault())

@Composable
fun SpeciesDetailScreen(
    onNavigateBack: () -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
    onLogSighting: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpeciesDetailViewModel = hiltViewModel(),
) {
    val species by viewModel.species.collectAsStateWithLifecycle()
    val sightings by viewModel.sightings.collectAsStateWithLifecycle()
    val mapViewState by viewModel.mapViewState.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val article by viewModel.article.collectAsStateWithLifecycle()
    val traitChips by viewModel.traitChips.collectAsStateWithLifecycle()
    val fieldNotes by viewModel.fieldNotes.collectAsStateWithLifecycle()
    val referenceLoading by viewModel.referenceLoading.collectAsStateWithLifecycle()

    SpeciesDetailContent(
        species = species,
        sightings = sightings,
        photos = photos,
        article = article,
        traitChips = traitChips,
        fieldNotes = fieldNotes,
        referenceLoading = referenceLoading,
        mapProvider = viewModel.mapProvider,
        mapViewState = mapViewState,
        onNavigateBack = onNavigateBack,
        onSightingClick = onSightingClick,
        onLogSighting = { species?.id?.let(onLogSighting) },
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeciesDetailContent(
    species: Species?,
    sightings: List<Sighting>,
    photos: List<SpeciesPhoto>,
    article: SpeciesReferenceArticle?,
    traitChips: List<String>,
    fieldNotes: List<Pair<String, String>>,
    referenceLoading: Boolean,
    mapProvider: MapProvider,
    mapViewState: MapViewState,
    onNavigateBack: () -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
    onLogSighting: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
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
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                if (species != null) {
                    item {
                        SpeciesPhotoGallery(
                            species = species,
                            photos = photos,
                            loading = referenceLoading,
                        )
                    }
                    item {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = WingmarkTheme.screenHorizontal,
                                        vertical = 8.dp,
                                    ),
                        ) {
                            WingmarkText(
                                text = species.commonNameRu,
                                style = WingmarkTheme.typography.headlineMedium,
                            )
                            WingmarkText(
                                text = species.scientificName,
                                style =
                                    WingmarkTheme.typography.titleMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                    ),
                                color = WingmarkTheme.colors.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            WingmarkText(
                                text = "${species.familyRu} · ${breedingStatusLabel(species)}",
                                style = WingmarkTheme.typography.bodyMedium,
                                color = WingmarkTheme.colors.primary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                    if (traitChips.isNotEmpty()) {
                        item {
                            FlowRow(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = WingmarkTheme.screenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                traitChips.forEach { chip ->
                                    WingmarkChoiceChip(
                                        label = chip,
                                        selected = false,
                                        onClick = {},
                                        enabled = false,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = WingmarkTheme.screenHorizontal,
                                        vertical = 16.dp,
                                    ),
                        ) {
                            if (fieldNotes.isNotEmpty()) {
                                WingmarkText(
                                    text = "Полевые признаки",
                                    style = WingmarkTheme.typography.titleMedium,
                                )
                                fieldNotes.forEach { (title, value) ->
                                    WingmarkText(
                                        text = title,
                                        style = WingmarkTheme.typography.labelLarge,
                                        color = WingmarkTheme.colors.primary,
                                        modifier = Modifier.padding(top = 10.dp),
                                    )
                                    WingmarkText(
                                        text = value,
                                        style = WingmarkTheme.typography.bodyLarge,
                                    )
                                }
                                WingmarkText(
                                    text = "Источник: полевой справочник Wingmark",
                                    style = WingmarkTheme.typography.bodySmall,
                                    color = WingmarkTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                                )
                            }
                            when {
                                article != null -> {
                                    if (article.lead.isNotBlank()) {
                                        WingmarkText(
                                            text = "Описание",
                                            style = WingmarkTheme.typography.titleMedium,
                                        )
                                        WingmarkText(
                                            text = article.lead,
                                            style = WingmarkTheme.typography.bodyLarge,
                                            color = WingmarkTheme.colors.onSurface,
                                            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                                        )
                                    }
                                    article.sections.forEach { section ->
                                        WingmarkText(
                                            text = wikiSectionTitleRu(section.title),
                                            style = WingmarkTheme.typography.titleMedium,
                                            modifier = Modifier.padding(top = 10.dp),
                                        )
                                        WingmarkText(
                                            text = section.body,
                                            style = WingmarkTheme.typography.bodyLarge,
                                            color = WingmarkTheme.colors.onSurface,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }
                                    WingmarkText(
                                        text = "Источник: ${article.sourceTitle}, ${article.sourceName}",
                                        style = WingmarkTheme.typography.bodySmall,
                                        color = WingmarkTheme.colors.primary,
                                        modifier =
                                            Modifier
                                                .padding(top = 12.dp)
                                                .clickable {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(article.sourceUrl)),
                                                    )
                                                },
                                    )
                                }
                                referenceLoading -> {
                                    WingmarkText(
                                        text = "Загружаем справку: описание, ареал, голос и поведение…",
                                        style = WingmarkTheme.typography.bodyMedium,
                                        color = WingmarkTheme.colors.onSurfaceVariant,
                                    )
                                }
                                fieldNotes.isEmpty() -> {
                                    WingmarkText(
                                        text = "Справки Wikipedia сейчас нет. Ориентируйтесь на фото.",
                                        style = WingmarkTheme.typography.bodyMedium,
                                        color = WingmarkTheme.colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    WingmarkText(
                        text = "Мои встречи",
                        style = WingmarkTheme.typography.titleMedium,
                        modifier =
                            Modifier.padding(
                                horizontal = WingmarkTheme.screenHorizontal,
                                vertical = 8.dp,
                            ),
                    )
                }
                if (sightings.isEmpty()) {
                    item {
                        WingmarkText(
                            text = "Пока нет записей об этом виде.",
                            style = WingmarkTheme.typography.bodyMedium,
                            color = WingmarkTheme.colors.onSurfaceVariant,
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 4.dp,
                                ),
                        )
                    }
                } else {
                    items(sightings.take(3), key = { it.id }) { sighting ->
                        WingmarkListRow(
                            headline = sightingDateTimeFormatter.format(Instant.ofEpochMilli(sighting.observedAtEpoch)),
                            supporting =
                                sighting.placeLabel.takeIf { it.isNotBlank() }
                                    ?: sighting.note.takeIf { it.isNotBlank() },
                            onClick = { onSightingClick(sighting.id) },
                        )
                    }
                    if (sightings.size > 3) {
                        item {
                            WingmarkText(
                                text = "Все встречи: ${sightings.size}",
                                style = WingmarkTheme.typography.bodyMedium,
                                color = WingmarkTheme.colors.primary,
                                modifier =
                                    Modifier.padding(
                                        horizontal = WingmarkTheme.screenHorizontal,
                                        vertical = 4.dp,
                                    ),
                            )
                        }
                    }
                }
                item {
                    WingmarkText(
                        text = "На карте",
                        style = WingmarkTheme.typography.titleMedium,
                        modifier =
                            Modifier.padding(
                                horizontal = WingmarkTheme.screenHorizontal,
                                vertical = 8.dp,
                            ),
                    )
                }
                item {
                    SpeciesMapStrip(
                        mapProvider = mapProvider,
                        mapViewState = mapViewState,
                        onPinClick = { pin -> onSightingClick(pin.id) },
                    )
                }
            }
            if (species != null) {
                WingmarkPrimaryButton(
                    text = "Записать встречу",
                    onClick = onLogSighting,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = WingmarkTheme.screenHorizontal,
                                vertical = 12.dp,
                            ),
                )
            }
        }
    }
}

@Composable
private fun SpeciesMapStrip(
    mapProvider: MapProvider,
    mapViewState: MapViewState,
    onPinClick: (com.wingmark.core.map.MapPin) -> Unit,
) {
    val isNetworkAvailable = rememberNetworkOnline()
    if (mapViewState.pins.isEmpty()) {
        WingmarkText(
            text = "Точек пока нет. Координаты появятся после встречи с геолокацией.",
            style = WingmarkTheme.typography.bodyMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
            modifier =
                Modifier.padding(
                    horizontal = WingmarkTheme.screenHorizontal,
                    vertical = 4.dp,
                ),
        )
        return
    }
    val fallback = remember { NoOpMapProvider() }
    val showInteractiveMap = mapProvider.canShowInteractiveMap(isNetworkAvailable)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(168.dp)
                .padding(horizontal = WingmarkTheme.screenHorizontal),
    ) {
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
    WingmarkText(
        text = "${mapViewState.pins.size} ${pointsWord(mapViewState.pins.size)}",
        style = WingmarkTheme.typography.bodySmall,
        color = WingmarkTheme.colors.onSurfaceVariant,
        modifier =
            Modifier.padding(
                horizontal = WingmarkTheme.screenHorizontal,
                vertical = 6.dp,
            ),
    )
}

private fun wikiSectionTitleRu(title: String): String {
    val key = title.lowercase()
    return when {
        key.contains("описан") || key.contains("description") || key.contains("внешн") -> "Описание"
        key.contains("ареал") || key.contains("распростран") || key.contains("distribution") || key.contains("range") -> "Ареал"
        key.contains("поведен") || key.contains("образ жизни") || key.contains("behavior") || key.contains("behaviour") -> "Поведение"
        key.contains("голос") || key.contains("пени") || key.contains("voice") || key.contains("song") || key.contains("vocal") -> "Голос"
        key.contains("местооб") || key.contains("среда") || key.contains("habitat") -> "Места"
        key.contains("сезон") || key.contains("миграц") || key.contains("размнож") || key.contains("breeding") || key.contains("nest") -> "Сезон"
        key.contains("питан") || key.contains("пища") || key.contains("diet") || key.contains("food") -> "Питание"
        else -> title
    }
}

private fun breedingStatusLabel(species: Species): String =
    when (species.breedingStatus) {
        BreedingStatus.NESTING -> "гнездится в России"
        BreedingStatus.MIGRANT -> "пролётный вид"
        BreedingStatus.VAGRANT -> "залётный вид"
        BreedingStatus.EXTINCT_LOCAL -> "локально исчезнувший"
    }

private fun pointsWord(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "точек"
        mod10 == 1 -> "точка"
        mod10 in 2..4 -> "точки"
        else -> "точек"
    }
}
