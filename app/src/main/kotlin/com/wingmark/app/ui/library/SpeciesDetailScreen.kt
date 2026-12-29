package com.wingmark.app.ui.library

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.catalog.SpeciesFieldGuide
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.SpeciesReferenceArticle
import com.wingmark.app.catalog.familyLabelRu
import com.wingmark.app.catalog.handbookBlurb
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.components.SpeciesPhotoGallery
import com.wingmark.app.ui.components.WingmarkListRow
import com.wingmark.app.ui.components.WingmarkLoadingBlock
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkDimens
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
    val photosLoading by viewModel.photosLoading.collectAsStateWithLifecycle()
    val article by viewModel.article.collectAsStateWithLifecycle()
    val referenceLoading by viewModel.referenceLoading.collectAsStateWithLifecycle()

    SpeciesDetailContent(
        species = species,
        sightings = sightings,
        photos = photos,
        photosLoading = photosLoading,
        article = article,
        referenceLoading = referenceLoading,
        mapProvider = viewModel.mapProvider,
        mapViewState = mapViewState,
        onNavigateBack = onNavigateBack,
        onSightingClick = onSightingClick,
        onLogSighting = { species?.id?.let(onLogSighting) },
        modifier = modifier,
    )
}

@Composable
fun SpeciesDetailContent(
    species: Species?,
    sightings: List<Sighting>,
    photos: List<SpeciesPhoto>,
    photosLoading: Boolean,
    article: SpeciesReferenceArticle?,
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (species == null) {
                WingmarkLoadingBlock(
                    message = "Открываем вид…",
                    modifier =
                        Modifier
                            .weight(1f)
                            .widthIn(max = WingmarkDimens.contentMaxWidth)
                            .fillMaxWidth(),
                )
            } else {
            LazyColumn(
                modifier =
                    Modifier
                        .weight(1f)
                        .widthIn(max = WingmarkDimens.contentMaxWidth)
                        .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                    item {
                        SpeciesPhotoGallery(
                            species = species,
                            photos = photos,
                            loading = photosLoading,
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
                                text = species.scientificName,
                                style =
                                    WingmarkTheme.typography.titleMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                    ),
                                color = WingmarkTheme.colors.onSurfaceVariant,
                            )
                            WingmarkText(
                                text = "${familyLabelRu(species.familyRu)} · ${breedingStatusLabel(species)}",
                                style = WingmarkTheme.typography.bodyMedium,
                                color = WingmarkTheme.colors.primary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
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
                            val handbookText = handbookBlurb(species.descriptionShort)
                            if (handbookText != null) {
                                WingmarkText(
                                    text = "Как узнать",
                                    style = WingmarkTheme.typography.titleMedium,
                                )
                                WingmarkText(
                                    text = handbookText,
                                    style = WingmarkTheme.typography.bodyLarge,
                                    color = WingmarkTheme.colors.onSurface,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                                )
                            }
                            when {
                                article != null -> {
                                    if (article.lead.isNotBlank()) {
                                        WingmarkText(
                                            text = "О виде",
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
                                            text = section.title,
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
                                        text = SpeciesFieldGuide.sourceLine(article),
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
                                    WingmarkText(
                                        text = "Лицензия CC BY-SA 4.0",
                                        style = WingmarkTheme.typography.bodySmall,
                                        color = WingmarkTheme.colors.primary,
                                        modifier =
                                            Modifier
                                                .padding(top = 4.dp)
                                                .clickable {
                                                    context.startActivity(
                                                        Intent(
                                                            Intent.ACTION_VIEW,
                                                            Uri.parse(SpeciesFieldGuide.LICENSE_URL),
                                                        ),
                                                    )
                                                },
                                    )
                                }
                                referenceLoading -> {
                                    WingmarkLoadingBlock(
                                        message = "Загружаем справку…",
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                else -> {
                                    if (handbookText == null) {
                                        WingmarkText(
                                            text = "Краткой справки пока нет. Смотрите фотографии, семейство и статус.",
                                            style = WingmarkTheme.typography.bodyMedium,
                                            color = WingmarkTheme.colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                item {
                    Column(
                        modifier =
                            Modifier.padding(
                                horizontal = WingmarkTheme.screenHorizontal,
                                vertical = 8.dp,
                            ),
                    ) {
                        WingmarkText(
                            text =
                                if (sightings.isEmpty()) {
                                    "Встреч пока нет"
                                } else {
                                    "${sightings.size} ${sightingWord(sightings.size)} этого вида"
                                },
                            style = WingmarkTheme.typography.titleMedium,
                        )
                    }
                }
                if (sightings.isEmpty()) {
                    item {
                        WingmarkText(
                            text = "Запишите встречу — она появится здесь и в журнале.",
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
                                listOfNotNull(
                                    sighting.placeLabel.takeIf { it.isNotBlank() },
                                    sighting.note.takeIf { it.isNotBlank() },
                                ).joinToString(" · ").ifBlank { null },
                            onClick = { onSightingClick(sighting.id) },
                        )
                    }
                    if (sightings.size > 3) {
                        item {
                            WingmarkText(
                                text = "Ещё ${sightings.size - 3} ${sightingWord(sightings.size - 3)}",
                                style = WingmarkTheme.typography.bodyMedium,
                                color = WingmarkTheme.colors.onSurfaceVariant,
                                modifier =
                                    Modifier.padding(
                                        horizontal = WingmarkTheme.screenHorizontal,
                                        vertical = 4.dp,
                                    ),
                            )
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
            }
            }
            if (species != null) {
                WingmarkPrimaryButton(
                    text = "Записать встречу",
                    onClick = onLogSighting,
                    modifier =
                        Modifier
                            .widthIn(max = WingmarkDimens.contentMaxWidth)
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
            text = "На карте появятся встречи с местом.",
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
                .height(if (WingmarkTheme.wideLayout) 220.dp else 168.dp)
                .padding(horizontal = WingmarkTheme.screenHorizontal),
    ) {
        if (showInteractiveMap) {
            mapProvider.MapView(
                state = mapViewState,
                modifier = Modifier.fillMaxSize(),
                onPinClick = onPinClick,
                showExternalMapsLink = false,
            )
        } else {
            fallback.MapView(
                state = mapViewState,
                modifier = Modifier.fillMaxSize(),
                onPinClick = onPinClick,
                showExternalMapsLink = false,
            )
        }
    }
    val firstPin = mapViewState.pins.firstOrNull()
    if (firstPin != null && showInteractiveMap) {
        val context = androidx.compose.ui.platform.LocalContext.current
        com.wingmark.app.ui.components.WingmarkTextButton(
            text = "Открыть в картах",
            onClick = {
                val uri =
                    android.net.Uri.parse(
                        mapProvider.externalMapsUri(firstPin.latitude, firstPin.longitude),
                    )
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW, uri),
                )
            },
            modifier = Modifier.padding(horizontal = WingmarkTheme.screenHorizontal),
        )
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

private fun breedingStatusLabel(species: Species): String =
    when (species.breedingStatus) {
        BreedingStatus.NESTING -> "Гнездится в России"
        BreedingStatus.MIGRANT -> "Пролётный вид"
        BreedingStatus.VAGRANT -> "Залётный вид"
        BreedingStatus.EXTINCT_LOCAL -> "Локально исчезнувший"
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
