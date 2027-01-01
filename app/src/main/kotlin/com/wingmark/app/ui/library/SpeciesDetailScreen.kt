package com.wingmark.app.ui.library

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.catalog.SpeciesFieldGuide
import com.wingmark.app.catalog.SpeciesIdentifierGuide
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.SpeciesReading
import com.wingmark.app.catalog.SpeciesReferenceArticle
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.components.OfflineBanner
import com.wingmark.app.ui.components.SpeciesIdentifierPhotos
import com.wingmark.app.ui.components.WingmarkFactCardItem
import com.wingmark.app.ui.components.WingmarkFactCardRow
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIconButton
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkLoadingBlock
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.map.MapProvider
import com.wingmark.core.map.MapViewState
import com.wingmark.core.map.NoOpMapProvider
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.Species
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val sightingDayFormatter =
    DateTimeFormatter
        .ofPattern("d", Locale("ru"))
        .withZone(ZoneId.systemDefault())

private val sightingMonthFormatter =
    DateTimeFormatter
        .ofPattern("LLL", Locale("ru"))
        .withZone(ZoneId.systemDefault())

private val sightingYearFormatter =
    DateTimeFormatter
        .ofPattern("yyyy", Locale("ru"))
        .withZone(ZoneId.systemDefault())

private val sightingTimeFormatter =
    DateTimeFormatter
        .ofPattern("HH:mm", Locale("ru"))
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
    val photosOnly = viewModel.photosOnly
    val mapViewState by viewModel.mapViewState.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val photosLoading by viewModel.photosLoading.collectAsStateWithLifecycle()
    val article by viewModel.article.collectAsStateWithLifecycle()
    val referenceLoading by viewModel.referenceLoading.collectAsStateWithLifecycle()
    val traits by viewModel.traits.collectAsStateWithLifecycle()

    SpeciesDetailContent(
        species = species,
        sightings = sightings,
        photosOnly = photosOnly,
        photos = photos,
        photosLoading = photosLoading,
        article = article,
        referenceLoading = referenceLoading,
        traits = traits,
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
    photosOnly: Boolean = false,
    photos: List<SpeciesPhoto>,
    photosLoading: Boolean,
    article: SpeciesReferenceArticle?,
    referenceLoading: Boolean,
    traits: Map<String, Set<String>>,
    mapProvider: MapProvider,
    mapViewState: MapViewState,
    onNavigateBack: () -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
    onLogSighting: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val networkOnline = rememberNetworkOnline()
    SpeciesPhotoStatusBar(lightIcons = species != null && !photosOnly)
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WingmarkTheme.colors.surfaceContainerLow)
                .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (species == null) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WingmarkIconButton(
                    onClick = onNavigateBack,
                    icon = WingmarkIcons.Back,
                    contentDescription = "Назад",
                )
            }
            WingmarkLoadingBlock(
                message = "Открываем вид…",
                modifier =
                    Modifier
                        .weight(1f)
                        .widthIn(max = WingmarkDimens.contentMaxWidth)
                        .fillMaxWidth(),
            )
        } else {
            val identifier =
                remember(species, traits, article) {
                    SpeciesIdentifierGuide.build(species, traits, article)
                }
            val reading =
                remember(article) {
                    SpeciesFieldGuide.reading(article)
                }
            LazyColumn(
                modifier =
                    Modifier
                        .weight(1f)
                        .widthIn(max = WingmarkDimens.contentMaxWidth)
                        .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                if (photosOnly) {
                    item {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WingmarkIconButton(
                                onClick = onNavigateBack,
                                icon = WingmarkIcons.Back,
                                contentDescription = "Назад",
                            )
                            WingmarkText(
                                text = species.commonNameRu,
                                style = WingmarkTheme.typography.titleMedium,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                } else {
                item {
                    SpeciesIdentifierPhotos(
                        species = species,
                        photos = photos,
                        loading = photosLoading,
                        onNavigateBack = onNavigateBack,
                    )
                }
                if (!networkOnline) {
                    item {
                        OfflineBanner(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = WingmarkTheme.screenHorizontal,
                                        end = WingmarkTheme.screenHorizontal,
                                        top = 12.dp,
                                    ),
                        )
                    }
                }
                if (identifier.facts.isNotEmpty()) {
                    item {
                        SpeciesFactRow(
                            facts = identifier.facts,
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 16.dp,
                                ),
                        )
                    }
                }
                if (identifier.fieldMarks.isNotEmpty()) {
                    item {
                        SpeciesFieldMarksBlock(
                            marks = identifier.fieldMarks,
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 4.dp,
                                ),
                        )
                    }
                } else if (referenceLoading) {
                    item {
                        WingmarkLoadingBlock(
                            message = "Загружаем справку…",
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                        )
                    }
                }
                identifier.song?.let { song ->
                    item {
                        SpeciesSongCard(
                            song = song,
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 16.dp,
                                ),
                        )
                    }
                }
                if (reading != null) {
                    item {
                        SpeciesReadingBlock(
                            reading = reading,
                            article = article,
                            onOpenArticle = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(reading.sourceUrl)),
                                )
                            },
                            onOpenLicense = {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(SpeciesFieldGuide.LICENSE_URL),
                                    ),
                                )
                            },
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 12.dp,
                                ),
                        )
                    }
                } else if (!referenceLoading) {
                    item {
                        SpeciesReadingMissing(
                            offline = !networkOnline,
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 12.dp,
                                ),
                        )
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
                                when {
                                    photosOnly && sightings.isEmpty() -> "Встреч с фото пока нет"
                                    photosOnly ->
                                        "${sightings.size} ${sightingWord(sightings.size)} с фото"
                                    sightings.isEmpty() -> "Встреч пока нет"
                                    else ->
                                        "${sightings.size} ${sightingWord(sightings.size)} этого вида"
                                },
                            style = WingmarkTheme.typography.titleMedium,
                        )
                    }
                }
                if (sightings.isEmpty()) {
                    item {
                        WingmarkText(
                            text =
                                if (photosOnly) {
                                    "У встреч этого вида пока нет своих фото."
                                } else {
                                    "Запишите встречу — она появится здесь и в журнале."
                                },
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
                    items(
                        if (photosOnly) sightings else sightings.take(3),
                        key = { it.id },
                    ) { sighting ->
                        SpeciesSightingCard(
                            sighting = sighting,
                            onClick = { onSightingClick(sighting.id) },
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 4.dp,
                                ),
                        )
                    }
                    if (!photosOnly && sightings.size > 3) {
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
            WingmarkPrimaryButton(
                text = "Записать встречу",
                onClick = onLogSighting,
                containerColor = WingmarkTheme.colors.tertiary,
                contentColor = WingmarkTheme.colors.onTertiary,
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

@Composable
private fun SpeciesPhotoStatusBar(lightIcons: Boolean) {
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
            if (lightIcons) false else !darkTheme
    }
    DisposableEffect(lightIcons, darkTheme) {
        onDispose {
            val window = (view.context as? android.app.Activity)?.window ?: return@onDispose
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
}

@Composable
private fun SpeciesFactRow(
    facts: List<com.wingmark.app.catalog.SpeciesFact>,
    modifier: Modifier = Modifier,
) {
    WingmarkFactCardRow(
        items =
            facts.map { fact ->
                WingmarkFactCardItem(
                    label = fact.label,
                    value = fact.value,
                    hint = fact.hint,
                )
            },
        modifier = modifier,
        shape = WingmarkTheme.shapes.medium,
    )
}

@Composable
private fun SpeciesFieldMarksBlock(
    marks: List<com.wingmark.app.catalog.SpeciesFieldMark>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        WingmarkText(
            text = "Как узнать в поле",
            style = WingmarkTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        marks.forEachIndexed { index, mark ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(28.dp)
                            .background(
                                color = WingmarkTheme.colors.primaryContainer,
                                shape = CircleShape,
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    WingmarkText(
                        text = "${index + 1}",
                        style = WingmarkTheme.typography.labelLarge,
                        color = WingmarkTheme.colors.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    WingmarkText(
                        text = mark.title,
                        style = WingmarkTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    mark.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                        WingmarkText(
                            text = detail,
                            style = WingmarkTheme.typography.bodyMedium,
                            color = WingmarkTheme.colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeciesSongCard(
    song: String,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier = modifier.fillMaxWidth(),
        shape = WingmarkTheme.shapes.large,
        color = WingmarkTheme.colors.primary,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            WingmarkText(
                text = "Пение",
                style = WingmarkTheme.typography.labelLarge,
                color = WingmarkTheme.colors.onPrimary.copy(alpha = 0.86f),
            )
            WingmarkText(
                text = song,
                style = WingmarkTheme.typography.bodyLarge,
                color = WingmarkTheme.colors.onPrimary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun SpeciesReadingBlock(
    reading: SpeciesReading,
    article: SpeciesReferenceArticle?,
    onOpenArticle: () -> Unit,
    onOpenLicense: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        WingmarkText(
            text = "О виде",
            style = WingmarkTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (reading.lead.isNotBlank()) {
            WingmarkSurface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                shape = WingmarkTheme.shapes.medium,
                color = WingmarkTheme.colors.surface,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    WingmarkText(
                        text = "КОРОТКО · WIKIPEDIA",
                        style = WingmarkTheme.typography.labelSmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                    WingmarkText(
                        text = reading.lead,
                        style = WingmarkTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
        reading.chapters.forEach { chapter ->
            SpeciesReadingChapterCard(
                title = chapter.title,
                body = chapter.body,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        if (article != null) {
            WingmarkText(
                text = SpeciesFieldGuide.sourceLine(article),
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WingmarkText(
                    text = "Открыть статью",
                    style = WingmarkTheme.typography.bodySmall,
                    color = WingmarkTheme.colors.primary,
                    modifier = Modifier.clickable(onClick = onOpenArticle),
                )
                WingmarkText(
                    text = "Лицензия",
                    style = WingmarkTheme.typography.bodySmall,
                    color = WingmarkTheme.colors.primary,
                    modifier = Modifier.clickable(onClick = onOpenLicense),
                )
            }
        }
    }
}

@Composable
private fun SpeciesReadingChapterCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier = modifier.fillMaxWidth(),
        shape = WingmarkTheme.shapes.medium,
        color = WingmarkTheme.colors.surface,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier =
                    Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(WingmarkTheme.colors.tertiary),
            )
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                WingmarkText(
                    text = title,
                    style = WingmarkTheme.typography.titleSmall,
                    color = WingmarkTheme.colors.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                WingmarkText(
                    text = body,
                    style = WingmarkTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SpeciesReadingMissing(
    offline: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        WingmarkText(
            text = "О виде",
            style = WingmarkTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        WingmarkText(
            text =
                if (offline) {
                    "Нет сети — рассказа о виде пока нет."
                } else {
                    "Русской статьи Wikipedia для этого вида нет."
                },
            style = WingmarkTheme.typography.bodyMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun SpeciesSightingCard(
    sighting: Sighting,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val observedAt = Instant.ofEpochMilli(sighting.observedAtEpoch)
    val supporting =
        listOfNotNull(
            sighting.placeLabel.takeIf { it.isNotBlank() },
            sighting.note.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { null }
    WingmarkSurface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        shape = WingmarkTheme.shapes.medium,
        color = WingmarkTheme.colors.surface,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .size(56.dp)
                        .background(
                            color = WingmarkTheme.colors.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                        ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                WingmarkText(
                    text = sightingDayFormatter.format(observedAt),
                    style = WingmarkTheme.typography.titleMedium,
                    color = WingmarkTheme.colors.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                WingmarkText(
                    text = sightingMonthFormatter.format(observedAt).replace(".", ""),
                    style = WingmarkTheme.typography.labelSmall,
                    color = WingmarkTheme.colors.primary,
                )
                WingmarkText(
                    text = sightingYearFormatter.format(observedAt),
                    style = WingmarkTheme.typography.labelSmall,
                    color = WingmarkTheme.colors.primary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                WingmarkText(
                    text = sightingTimeFormatter.format(observedAt),
                    style = WingmarkTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                supporting?.let { line ->
                    WingmarkText(
                        text = line,
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            WingmarkIcon(
                imageVector = WingmarkIcons.Chevron,
                contentDescription = null,
                tint = WingmarkTheme.colors.onSurfaceVariant,
            )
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
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(if (WingmarkTheme.wideLayout) 220.dp else 168.dp)
                    .padding(horizontal = WingmarkTheme.screenHorizontal)
                    .clipToBounds(),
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
