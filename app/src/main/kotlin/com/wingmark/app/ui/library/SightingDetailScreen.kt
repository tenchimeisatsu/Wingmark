package com.wingmark.app.ui.library
import com.wingmark.app.ui.theme.WingmarkTheme

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.PaddingValues
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.SpeciesThumbnail
import com.wingmark.app.ui.components.SpeciesThumbnailShape
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.ContentScale
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkDivider
import com.wingmark.app.ui.components.WingmarkInfoDialog
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.theme.WingmarkDimens
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.core.map.OpenStreetMapLinks
import com.wingmark.core.model.IdSource
import java.io.File
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.WeatherSnapshot
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val detailDateTimeFormatter =
    DateTimeFormatter
        .ofPattern("d MMMM yyyy, HH:mm", Locale("ru"))
        .withZone(ZoneId.systemDefault())

@Composable
fun SightingDetailScreen(
    onNavigateBack: () -> Unit,
    onOpenSpecies: (speciesId: String) -> Unit = {},
    onEditSighting: (sightingId: String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SightingDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) {
        WingmarkDialog(
            onDismissRequest = {
                if (!uiState.isDeleting) {
                    showDeleteDialog = false
                    viewModel.clearDeleteError()
                }
            },
            title = "Удалить встречу?",
            text = "Встреча исчезнет из журнала. Вернуть её потом не получится.",
            confirmLabel = if (uiState.isDeleting) "Удаляем…" else "Удалить",
            onConfirm = {
                viewModel.delete {
                    showDeleteDialog = false
                    onNavigateBack()
                }
            },
            confirmEnabled = !uiState.isDeleting,
            confirmDestructive = true,
            onDismiss = {
                showDeleteDialog = false
                viewModel.clearDeleteError()
            },
        )
    }

    uiState.deleteError?.let { message ->
        WingmarkInfoDialog(
            onDismissRequest = { viewModel.clearDeleteError() },
            title = "Не удалось удалить встречу",
            text = message,
        )
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = uiState.species?.commonNameRu ?: "Встреча",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        SightingDetailBody(
            innerPadding = innerPadding,
            uiState = uiState,
            onEdit = { uiState.sighting?.id?.let(onEditSighting) },
            onDelete = { showDeleteDialog = true },
            onNavigateBack = onNavigateBack,
            onOpenSpecies = onOpenSpecies,
        )
    }
}

@Composable
private fun SightingDetailBody(
    innerPadding: PaddingValues,
    uiState: SightingDetailUiState,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onNavigateBack: () -> Unit = {},
    onOpenSpecies: (speciesId: String) -> Unit = {},
) {
    when {
        uiState.isLoading -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WingmarkLoadingIndicator()
            }
        }
        uiState.sighting == null -> {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WingmarkText(
                    text = "Встреча не найдена",
                    style = WingmarkTheme.typography.titleMedium,
                )
                WingmarkSecondaryButton(
                    text = "Назад",
                    onClick = onNavigateBack,
                    modifier = Modifier.padding(top = 16.dp),
                    fillMaxWidth = false,
                )
            }
        }
        else -> {
            SightingDetailContent(
                sighting = uiState.sighting,
                species = uiState.species,
                weather = uiState.weather,
                photos = uiState.photos,
                photosLoading = uiState.photosLoading,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                onEdit = onEdit,
                onDelete = onDelete,
                onOpenSpecies = onOpenSpecies,
            )
        }
    }
}

@Composable
private fun SightingDetailContent(
    sighting: Sighting,
    species: com.wingmark.core.model.Species?,
    weather: WeatherSnapshot?,
    photos: List<com.wingmark.app.catalog.SpeciesPhoto>,
    photosLoading: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenSpecies: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(WingmarkTheme.screenHorizontal),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        species?.let { item ->
            com.wingmark.app.ui.components.SpeciesPhotoGallery(
                species = item,
                photos = photos,
                loading = photosLoading,
                modifier =
                    Modifier
                        .widthIn(max = WingmarkDimens.contentMaxWidth)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
            )
            WingmarkText(
                text = "Открыть вид",
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.primary,
                modifier =
                    Modifier
                        .padding(bottom = 12.dp)
                        .clickable { onOpenSpecies(item.id) },
            )
        }
        WingmarkListGroup {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        DetailSection(title = "Дата и время") {
            WingmarkText(
                text = detailDateTimeFormatter.format(Instant.ofEpochMilli(sighting.observedAtEpoch)),
                style = WingmarkTheme.typography.bodyLarge,
            )
        }
        DetailSection(title = "Место") {
            val placeLine =
                sighting.placeLabel.takeIf { it.isNotBlank() }
                    ?: if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                        formatCoordinates(sighting.latitude, sighting.longitude)
                    } else {
                        "Место не указано"
                    }
            WingmarkText(
                text = placeLine,
                style = WingmarkTheme.typography.bodyLarge,
            )
            if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                val context = LocalContext.current
                Row(
                    modifier =
                        Modifier
                            .padding(top = 12.dp)
                            .clickable {
                                val uri =
                                    Uri.parse(
                                        OpenStreetMapLinks.uri(
                                            latitude = sighting.latitude,
                                            longitude = sighting.longitude,
                                        ),
                                    )
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WingmarkIcon(
                        imageVector = WingmarkIcons.Map,
                        contentDescription = null,
                        tint = WingmarkTheme.colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    WingmarkText(
                        text = "Открыть точку на карте",
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.primary,
                    )
                }
            }
        }
        DetailSection(title = "Погода") {
            val weatherLine =
                weather?.let { snapshot ->
                    "%.0f °C, ветер %.0f м/с".format(
                        Locale.US,
                        snapshot.tempC,
                        snapshot.windMs,
                    )
                }
                    ?: if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                        "Погода появится, когда будет сеть."
                    } else {
                        "Чтобы узнать погоду, нужно место встречи."
                    }
            WingmarkText(
                text = weatherLine,
                style = WingmarkTheme.typography.bodyLarge,
                color =
                    if (weather == null) {
                        WingmarkTheme.colors.onSurfaceVariant
                    } else {
                        WingmarkTheme.colors.onSurface
                    },
            )
        }
        if (sighting.note.isNotBlank()) {
            DetailSection(title = "Заметка") {
                WingmarkText(
                    text = sighting.note,
                    style = WingmarkTheme.typography.bodyLarge,
                )
            }
        }
        DetailSection(title = "Как определили") {
            WingmarkText(
                text = idSourceLabel(sighting.idSource),
                style = WingmarkTheme.typography.bodyLarge,
            )
            sighting.idConfidence?.let { confidence ->
                WingmarkText(
                    text = "Совпадение по пению: ${(confidence * 100).toInt()}%",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        if (!sighting.audioFilePath.isNullOrBlank()) {
            DetailSection(title = "Запись") {
                SightingAudioPlayer(path = sighting.audioFilePath!!)
            }
        }
            }
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WingmarkSecondaryButton(
                text = "Удалить",
                onClick = onDelete,
                modifier = Modifier.weight(1f),
            )
            WingmarkPrimaryButton(
                text = "Изменить",
                onClick = onEdit,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SightingAudioPlayer(path: String) {
    val fileExists = remember(path) { File(path).isFile }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(path) {
        onDispose {
            runCatching { player?.release() }
            player = null
        }
    }

    if (!fileExists) {
        WingmarkText(
            text = "Записи на телефоне нет.",
            style = WingmarkTheme.typography.bodyMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        return
    }

    Row(
        modifier =
            Modifier.clickable {
                val current = player
                if (playing && current != null) {
                    runCatching {
                        current.stop()
                        current.release()
                    }
                    player = null
                    playing = false
                } else {
                    runCatching {
                        MediaPlayer().apply {
                            setOnCompletionListener {
                                playing = false
                                release()
                                player = null
                            }
                            setOnPreparedListener { ready ->
                                ready.start()
                            }
                            setOnErrorListener { failed, _, _ ->
                                playing = false
                                runCatching { failed.release() }
                                player = null
                                true
                            }
                            setDataSource(path)
                            prepareAsync()
                        }
                    }.onSuccess { next ->
                        player = next
                        playing = true
                    }.onFailure {
                        playing = false
                        player = null
                    }
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WingmarkIcon(
            imageVector = if (playing) WingmarkIcons.Stop else WingmarkIcons.Play,
            contentDescription = if (playing) "Остановить" else "Слушать запись",
            tint = WingmarkTheme.colors.primary,
            modifier = Modifier.size(22.dp),
        )
        WingmarkText(
            text = if (playing) "Остановить" else "Слушать запись",
            style = WingmarkTheme.typography.bodyLarge,
            color = WingmarkTheme.colors.primary,
        )
    }
}

@Composable
private fun DetailSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.padding(bottom = 20.dp)) {
        WingmarkText(
            text = title,
            style = WingmarkTheme.typography.titleSmall,
            color = WingmarkTheme.colors.primary,
        )
        WingmarkDivider(modifier = Modifier.padding(vertical = 8.dp))
        content()
    }
}

private fun idSourceLabel(source: IdSource): String =
    when (source) {
        IdSource.MANUAL -> "Вручную"
        IdSource.BIRDNET -> "По пению"
    }

private fun formatCoordinates(
    latitude: Double,
    longitude: Double,
): String = "%.5f, %.5f".format(Locale.US, latitude, longitude)
