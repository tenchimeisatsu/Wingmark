package com.wingmark.app.ui.library
import com.wingmark.app.ui.theme.WingmarkTheme

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.PaddingValues
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkInfoDialog
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkIconButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.components.OfflineBanner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.core.map.OpenStreetMapLinks
import com.wingmark.core.model.IdSource
import java.io.File
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SightingPhoto
import com.wingmark.core.model.WeatherSnapshot
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SightingDetailScreen(
    onNavigateBack: () -> Unit,
    onOpenSpecies: (speciesId: String) -> Unit = {},
    onEditSighting: (sightingId: String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SightingDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddPhotosSheet by remember { mutableStateOf(false) }
    var fullscreenPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var photoIdPendingDelete by remember { mutableStateOf<String?>(null) }

    val galleryLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                viewModel.addGalleryPhotos(uris)
            }
        }
    val cameraLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.TakePicture(),
        ) { success ->
            viewModel.onCameraCaptureResult(success)
        }
    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            if (granted) {
                val file = viewModel.createCameraCaptureFile()
                val uri =
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                cameraLauncher.launch(uri)
            } else {
                viewModel.onCameraPermissionDenied()
            }
        }

    fun launchCamera() {
        val granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) {
            val file = viewModel.createCameraCaptureFile()
            val uri =
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (showAddPhotosSheet) {
        SightingAddPhotosSheet(
            onDismiss = { showAddPhotosSheet = false },
            onTakePhoto = {
                showAddPhotosSheet = false
                launchCamera()
            },
            onPickGallery = {
                showAddPhotosSheet = false
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
        )
    }

    val openPhotoIndex = fullscreenPhotoIndex
    if (openPhotoIndex != null && uiState.ownPhotos.isNotEmpty()) {
        val sighting = uiState.sighting
        val speciesName = uiState.species?.commonNameRu ?: "Встреча"
        val observedAtLabel =
            sighting?.let { item ->
                DateTimeFormatter
                    .ofPattern("d MMM yyyy, HH:mm", Locale("ru"))
                    .withZone(ZoneId.systemDefault())
                    .format(Instant.ofEpochMilli(item.observedAtEpoch))
            }.orEmpty()
        SightingOwnPhotoFullscreen(
            photos = uiState.ownPhotos,
            initialPage = openPhotoIndex.coerceIn(0, uiState.ownPhotos.lastIndex),
            speciesName = speciesName,
            observedAtLabel = observedAtLabel,
            deleting = uiState.isDeletingPhoto,
            onDelete = { photoId -> photoIdPendingDelete = photoId },
            onDismiss = { fullscreenPhotoIndex = null },
        )
    }

    photoIdPendingDelete?.let { photoId ->
        WingmarkDialog(
            onDismissRequest = {
                if (!uiState.isDeletingPhoto) {
                    photoIdPendingDelete = null
                }
            },
            title = "Удалить фото?",
            text = "Сжатая копия исчезнет с этого телефона. Исходник в галерее останется.",
            confirmLabel = if (uiState.isDeletingPhoto) "Удаляем…" else "Удалить",
            onConfirm = {
                viewModel.deletePhoto(photoId) {
                    photoIdPendingDelete = null
                    val remaining = uiState.ownPhotos.filter { it.id != photoId }
                    fullscreenPhotoIndex =
                        if (remaining.isEmpty()) {
                            null
                        } else {
                            fullscreenPhotoIndex?.coerceAtMost(remaining.lastIndex)
                        }
                }
            },
            confirmEnabled = !uiState.isDeletingPhoto,
            confirmDestructive = true,
            stackedActions = true,
            onDismiss = { photoIdPendingDelete = null },
        )
    }

    uiState.photoError?.let { message ->
        WingmarkInfoDialog(
            onDismissRequest = { viewModel.clearPhotoError() },
            title = "Фото",
            text = message,
        )
    }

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
            stackedActions = true,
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

    val showHero = !uiState.isLoading && uiState.sighting != null && uiState.species != null
    if (showHero) {
        SightingDetailHeroScaffold(
            modifier = modifier,
            uiState = uiState,
            onNavigateBack = onNavigateBack,
            onEdit = { uiState.sighting?.id?.let(onEditSighting) },
            onDelete = { showDeleteDialog = true },
            onOpenSpecies = onOpenSpecies,
            onAddPhotos = { showAddPhotosSheet = true },
            onOpenOwnPhoto = { index -> fullscreenPhotoIndex = index },
        )
    } else {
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
                onAddPhotos = { showAddPhotosSheet = true },
                onOpenOwnPhoto = { index -> fullscreenPhotoIndex = index },
            )
        }
    }
}

@Composable
private fun SightingDetailHeroScaffold(
    uiState: SightingDetailUiState,
    onNavigateBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenSpecies: (speciesId: String) -> Unit,
    onAddPhotos: () -> Unit,
    onOpenOwnPhoto: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val networkOnline = rememberNetworkOnline()
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(WingmarkTheme.colors.surfaceContainerLow),
    ) {
        SightingDetailContent(
            sighting = uiState.sighting!!,
            species = uiState.species,
            weather = uiState.weather,
            photos = uiState.photos,
            photosLoading = uiState.photosLoading,
            ownPhotos = uiState.ownPhotos,
            addingPhotos = uiState.isAddingPhotos,
            modifier =
                Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            onEdit = onEdit,
            onDelete = onDelete,
            onOpenSpecies = onOpenSpecies,
            onAddPhotos = onAddPhotos,
            onOpenOwnPhoto = onOpenOwnPhoto,
            heroPhoto = true,
        )
        WingmarkIconButton(
            onClick = onNavigateBack,
            icon = WingmarkIcons.Back,
            contentDescription = "Назад",
            modifier =
                Modifier
                    .statusBarsPadding()
                    .padding(start = 8.dp, top = 8.dp),
        )
        if (!networkOnline) {
            OfflineBanner(
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(
                            start = 60.dp,
                            end = WingmarkTheme.screenHorizontal,
                            top = 8.dp,
                        ),
            )
        }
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
    onAddPhotos: () -> Unit = {},
    onOpenOwnPhoto: (index: Int) -> Unit = {},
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
                ownPhotos = uiState.ownPhotos,
                addingPhotos = uiState.isAddingPhotos,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                onEdit = onEdit,
                onDelete = onDelete,
                onOpenSpecies = onOpenSpecies,
                onAddPhotos = onAddPhotos,
                onOpenOwnPhoto = onOpenOwnPhoto,
                heroPhoto = false,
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
    ownPhotos: List<SightingPhoto>,
    addingPhotos: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenSpecies: (speciesId: String) -> Unit,
    onAddPhotos: () -> Unit,
    onOpenOwnPhoto: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    heroPhoto: Boolean = false,
) {
    val dateLine =
        DateTimeFormatter
            .ofPattern("d MMM yyyy", Locale("ru"))
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(sighting.observedAtEpoch))
    val timeLine =
        DateTimeFormatter
            .ofPattern("HH:mm", Locale("ru"))
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(sighting.observedAtEpoch))
    val placeLine =
        sighting.placeLabel.takeIf { it.isNotBlank() }
            ?: if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                formatCoordinates(sighting.latitude, sighting.longitude)
            } else {
                "Место не указано"
            }
    val howLine =
        buildString {
            append(idSourceLabel(sighting.idSource))
            sighting.idConfidence?.let { confidence ->
                append(" ${(confidence * 100).toInt()}%")
            }
        }
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        species?.let { item ->
            com.wingmark.app.ui.components.SpeciesPhotoGallery(
                species = item,
                photos = photos,
                loading = photosLoading,
                heroOverlay = heroPhoto,
                modifier =
                    Modifier
                        .then(
                            if (heroPhoto) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier.widthIn(max = WingmarkDimens.contentMaxWidth)
                            },
                        )
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
            )
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SightingFactCard(label = "Когда", value = "$dateLine\n$timeLine", modifier = Modifier.weight(1f))
            SightingFactCard(label = "Где", value = placeLine, modifier = Modifier.weight(1f))
            SightingFactCard(label = "Как", value = howLine, modifier = Modifier.weight(1f))
        }
        SightingInfoCard(title = "Место") {
            WingmarkText(
                text = placeLine,
                style = WingmarkTheme.typography.bodyLarge,
            )
            if (sighting.latitude != 0.0 || sighting.longitude != 0.0) {
                val context = LocalContext.current
                WingmarkText(
                    text = "Открыть точку на карте",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.primary,
                    modifier =
                        Modifier
                            .padding(top = 8.dp)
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
                )
            }
        }
        SightingInfoCard(title = "Погода") {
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
            SightingInfoCard(title = "Заметка") {
                WingmarkText(
                    text = sighting.note,
                    style = WingmarkTheme.typography.bodyLarge,
                )
            }
        }
        SightingOwnPhotosCard(
            photos = ownPhotos,
            adding = addingPhotos,
            onAdd = onAddPhotos,
            onOpenPhoto = onOpenOwnPhoto,
        )
        if (!sighting.audioFilePath.isNullOrBlank()) {
            SightingInfoCard(title = "Запись") {
                SightingAudioPlayer(path = sighting.audioFilePath!!)
            }
        }
        species?.let { item ->
            WingmarkText(
                text = "Открыть вид",
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.primary,
                modifier =
                    Modifier
                        .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 8.dp)
                        .clickable { onOpenSpecies(item.id) },
            )
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 12.dp),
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
private fun SightingFactCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier = modifier,
        shape = WingmarkTheme.shapes.large,
        color = WingmarkTheme.colors.surface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            WingmarkText(
                text = label.uppercase(Locale("ru")),
                style = WingmarkTheme.typography.labelSmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
            WingmarkText(
                text = value,
                style = WingmarkTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun SightingInfoCard(
    title: String,
    content: @Composable () -> Unit,
) {
    WingmarkListGroup(modifier = Modifier.padding(bottom = 10.dp)) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            WingmarkText(
                text = title,
                style = WingmarkTheme.typography.labelLarge,
                color = WingmarkTheme.colors.primary,
            )
            Column(modifier = Modifier.padding(top = 6.dp), content = { content() })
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

private fun idSourceLabel(source: IdSource): String =
    when (source) {
        IdSource.MANUAL -> "Вручную"
        IdSource.BIRDNET -> "По пению"
    }

private fun formatCoordinates(
    latitude: Double,
    longitude: Double,
): String = "%.5f, %.5f".format(Locale.US, latitude, longitude)
