package com.wingmark.app.ui.sighting

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.SpeciesThumbnail
import com.wingmark.app.ui.components.WingmarkDatePickerDialog
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkInfoDialog
import com.wingmark.app.ui.components.WingmarkPrimaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkTextField
import com.wingmark.app.ui.components.WingmarkTimePickerDialog
import com.wingmark.app.ui.components.WingmarkTonalButton
import com.wingmark.app.ui.library.SightingAddPhotosSheet
import com.wingmark.app.ui.library.SightingOwnPhotoFullscreen
import com.wingmark.app.ui.library.SightingOwnPhotosCard
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter =
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ru")).withZone(ZoneId.systemDefault())
private val timeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", Locale("ru")).withZone(ZoneId.systemDefault())

@Composable
fun LogSightingScreen(
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit,
    onOpenJournal: () -> Unit = onSaved,
    onOpenMapPicker: () -> Unit,
    modifier: Modifier = Modifier,
    logViewModel: LogSightingViewModel = hiltViewModel(),
    saveViewModel: SaveSightingViewModel = hiltViewModel(),
) {
    val species by logViewModel.species.collectAsStateWithLifecycle()
    val uiState by saveViewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showAddPhotosSheet by remember { mutableStateOf(false) }
    var fullscreenPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var photoIdPendingDelete by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val galleryLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(),
        ) { uris ->
            if (uris.isNotEmpty()) {
                saveViewModel.addGalleryPhotos(uris)
            }
        }
    val cameraLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.TakePicture(),
        ) { success ->
            saveViewModel.onCameraCaptureResult(success)
        }
    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            if (granted) {
                val file = saveViewModel.createCameraCaptureFile()
                val uri =
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                cameraLauncher.launch(uri)
            } else {
                saveViewModel.onCameraPermissionDenied()
            }
        }

    fun launchCamera() {
        val granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) {
            val file = saveViewModel.createCameraCaptureFile()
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

    fun leaveScreen() {
        if (uiState.savedConfirmation || uiState.isEditing) {
            onNavigateBack()
        } else {
            saveViewModel.discardUnsavedDraft(onNavigateBack)
        }
    }

    BackHandler(onBack = ::leaveScreen)
    val fineLocationPermission = Manifest.permission.ACCESS_FINE_LOCATION
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, fineLocationPermission) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            hasLocationPermission = granted
            if (granted) {
                saveViewModel.fetchLocation()
            } else {
                saveViewModel.onLocationPermissionDenied()
            }
        }

    LaunchedEffect(logViewModel.editSightingId, species?.id) {
        if (uiState.savedConfirmation || uiState.speciesId.isNotBlank()) return@LaunchedEffect
        val editId = logViewModel.editSightingId
        if (!editId.isNullOrBlank()) {
            saveViewModel.loadForEdit(editId)
            return@LaunchedEffect
        }
        val item = species ?: return@LaunchedEffect
        val source =
            if (logViewModel.idSource == "birdnet") {
                com.wingmark.core.model.IdSource.BIRDNET
            } else {
                com.wingmark.core.model.IdSource.MANUAL
            }
        saveViewModel.prepare(
            speciesId = item.id,
            commonNameRu = item.commonNameRu,
            scientificName = item.scientificName,
            audioFilePath = logViewModel.audioFilePath,
            idConfidence = logViewModel.idConfidence,
            idSource = source,
        )
    }

    LaunchedEffect(species?.id, logViewModel.editSightingId, hasLocationPermission) {
        if (species == null && logViewModel.editSightingId.isNullOrBlank()) return@LaunchedEffect
        if (logViewModel.editSightingId != null) return@LaunchedEffect
        if (hasLocationPermission) {
            saveViewModel.fetchLocation()
        } else {
            saveViewModel.onLocationPermissionDenied()
        }
    }

    if (uiState.savedConfirmation) {
        SightingSavedConfirmation(
            speciesName = species?.commonNameRu ?: uiState.commonNameRu,
            observedAtEpochMillis = uiState.observedAtEpochMillis,
            placeLabel = uiState.placeLabel,
            onOpenSpecies = onSaved,
            onOpenJournal = onOpenJournal,
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
    WingmarkSecondaryScaffold(
        modifier = Modifier.fillMaxSize(),
        title =
            when {
                uiState.isEditing -> "Изменить встречу"
                else -> species?.commonNameRu ?: "Новая встреча"
            },
        onNavigateBack = ::leaveScreen,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .widthIn(max = WingmarkDimens.contentMaxWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                species?.let { item ->
                    WingmarkSurface(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(onClick = ::leaveScreen),
                        shape = WingmarkTheme.shapes.large,
                        color = WingmarkTheme.colors.surface,
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SpeciesThumbnail(
                                species = item,
                                modifier = Modifier.size(64.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                WingmarkText(
                                    text = item.commonNameRu,
                                    style = WingmarkTheme.typography.titleMedium,
                                )
                                WingmarkText(
                                    text = item.scientificName,
                                    style =
                                        WingmarkTheme.typography.bodyMedium.copy(
                                            fontStyle = FontStyle.Italic,
                                        ),
                                    color = WingmarkTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                FieldLabel("Когда")
                WingmarkTextField(
                    value =
                        "${dateFormatter.format(Instant.ofEpochMilli(uiState.observedAtEpochMillis))}, " +
                            timeFormatter.format(Instant.ofEpochMilli(uiState.observedAtEpochMillis)),
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DateTimeChoiceButton(
                        text = "Дата",
                        icon = com.wingmark.app.ui.components.WingmarkIcons.Calendar,
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f),
                    )
                    DateTimeChoiceButton(
                        text = "Время",
                        icon = com.wingmark.app.ui.components.WingmarkIcons.Clock,
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f),
                    )
                }

                FieldLabel("Где")
                val locationHint =
                    when (uiState.location) {
                        SightingLocationUi.Loading -> "Определяем место…"
                        SightingLocationUi.PermissionDenied -> "Нет доступа к геолокации"
                        SightingLocationUi.Unavailable -> "Место не определилось. Можно вписать название."
                        is SightingLocationUi.Coordinates ->
                            uiState.placeLabel.ifBlank { "Место без названия" }
                    }
                WingmarkTextField(
                    value = uiState.placeLabel,
                    onValueChange = saveViewModel::onPlaceLabelChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = locationHint,
                )
                WingmarkText(
                    text =
                        when (uiState.location) {
                            SightingLocationUi.Loading -> "Определяем место…"
                            SightingLocationUi.PermissionDenied ->
                                "Нет доступа к геолокации. Можно вписать название места или выбрать точку на карте."
                            SightingLocationUi.Unavailable ->
                                "Место не определилось. Можно вписать название или выбрать точку на карте."
                            is SightingLocationUi.Coordinates ->
                                if (uiState.placeLabel.isNotBlank()) {
                                    "Место определилось: ${uiState.placeLabel}"
                                } else {
                                    "Точка на карте есть, названия нет. Можно вписать место вручную."
                                }
                        },
                    style = WingmarkTheme.typography.bodySmall,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                )
                WingmarkText(
                    text = "При сети точка может уйти в поиск названия места и в прогноз погоды.",
                    style = WingmarkTheme.typography.bodySmall,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                )
                FieldLabel("Поиск места")
                WingmarkTextField(
                    value = uiState.placeQuery,
                    onValueChange = saveViewModel::onPlaceQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Найти адрес или место",
                )
                WingmarkTonalButton(
                    text = "Найти по названию",
                    onClick = saveViewModel::searchPlace,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (uiState.isSearchingPlace) {
                    WingmarkText(
                        text = "Ищем место…",
                        style = WingmarkTheme.typography.bodySmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                } else if (uiState.placeSearchAttempted && uiState.placeSuggestions.isEmpty()) {
                    WingmarkText(
                        text = "Ничего не нашлось. Можно вписать место вручную.",
                        style = WingmarkTheme.typography.bodySmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                }
                uiState.placeSuggestions.forEach { hit ->
                    WingmarkSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { saveViewModel.applyPlaceHit(hit) },
                        shape = WingmarkTheme.shapes.medium,
                        color = WingmarkTheme.colors.surface,
                    ) {
                        WingmarkText(
                            text = hit.label,
                            style = WingmarkTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WingmarkTonalButton(
                        text =
                            if (uiState.location is SightingLocationUi.Loading) {
                                "Определяем…"
                            } else {
                                "Определить место"
                            },
                        onClick = {
                            if (hasLocationPermission) {
                                saveViewModel.fetchLocation()
                            } else {
                                locationPermissionLauncher.launch(fineLocationPermission)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    WingmarkTonalButton(
                        text = "Точка на карте",
                        onClick = onOpenMapPicker,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (uiState.location is SightingLocationUi.PermissionDenied) {
                    WingmarkTonalButton(
                        text = "Разрешить геолокацию",
                        onClick = { locationPermissionLauncher.launch(fineLocationPermission) },
                    )
                }

                FieldLabel("Заметка")
                WingmarkTextField(
                    value = uiState.note,
                    onValueChange = saveViewModel::onNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Сколько птиц, самец или самка, что делали",
                    singleLine = false,
                    minLines = 3,
                )
                if (!uiState.isEditing) {
                    SightingOwnPhotosCard(
                        photos = uiState.ownPhotos,
                        adding = uiState.isAddingPhotos,
                        onAdd = { showAddPhotosSheet = true },
                        onOpenPhoto = { index -> fullscreenPhotoIndex = index },
                        onDeletePhoto = { photoId -> photoIdPendingDelete = photoId },
                        framed = false,
                    )
                }
                uiState.errorMessage?.let { message ->
                    WingmarkText(
                        text = message,
                        color = WingmarkTheme.colors.error,
                        style = WingmarkTheme.typography.bodySmall,
                    )
                }
            }
            Row(
                modifier =
                    Modifier
                        .widthIn(max = WingmarkDimens.contentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 12.dp),
            ) {
                WingmarkPrimaryButton(
                    text = if (uiState.isSaving) "Сохраняем…" else "Сохранить",
                    onClick = { saveViewModel.save {} },
                    enabled = uiState.canSave && !uiState.isSaving,
                    loading = uiState.isSaving,
                )
            }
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
        SightingOwnPhotoFullscreen(
            photos = uiState.ownPhotos,
            initialPage = openPhotoIndex.coerceIn(0, uiState.ownPhotos.lastIndex),
            speciesName = species?.commonNameRu ?: uiState.commonNameRu.ifBlank { "Встреча" },
            observedAtLabel =
                dateFormatter.format(Instant.ofEpochMilli(uiState.observedAtEpochMillis)) +
                    ", " + timeFormatter.format(Instant.ofEpochMilli(uiState.observedAtEpochMillis)),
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
                saveViewModel.deletePhoto(photoId) {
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
            onDismissRequest = { saveViewModel.clearPhotoError() },
            title = "Фото",
            text = message,
        )
    }

    if (showDatePicker) {
        WingmarkDatePickerDialog(
            initialEpochMillis = uiState.observedAtEpochMillis,
            onDismissRequest = { showDatePicker = false },
            onConfirm = { millis ->
                saveViewModel.applyDate(millis)
                showDatePicker = false
            },
        )
    }

    if (showTimePicker) {
        WingmarkTimePickerDialog(
            initialEpochMillis = uiState.observedAtEpochMillis,
            onDismissRequest = { showTimePicker = false },
            onConfirm = { hour, minute ->
                saveViewModel.applyTime(hour, minute)
                showTimePicker = false
            },
        )
    }

    }
}

@Composable
private fun DateTimeChoiceButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier = modifier,
        onClick = onClick,
        shape = WingmarkTheme.shapes.extraLarge,
        color = WingmarkTheme.colors.surface,
        borderColor = WingmarkTheme.colors.outlineVariant,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            com.wingmark.app.ui.components.WingmarkIcon(
                imageVector = icon,
                contentDescription = null,
                tint = WingmarkTheme.colors.accent,
                modifier = Modifier.size(20.dp),
            )
            WingmarkText(
                text = text,
                style = WingmarkTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SightingSavedConfirmation(
    speciesName: String,
    observedAtEpochMillis: Long,
    placeLabel: String,
    onOpenSpecies: () -> Unit,
    onOpenJournal: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(WingmarkTheme.colors.surfaceContainerLow)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WingmarkSurface(
            modifier = Modifier.size(72.dp),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = WingmarkTheme.colors.primaryContainer,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                com.wingmark.app.ui.components.WingmarkIcon(
                    imageVector = com.wingmark.app.ui.components.WingmarkIcons.Check,
                    contentDescription = null,
                    tint = WingmarkTheme.colors.onPrimaryContainer,
                    modifier = Modifier.size(36.dp),
                )
            }
        }
        WingmarkText(
            text = "Встреча записана",
            style = WingmarkTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 20.dp),
        )
        WingmarkText(
            text = speciesName.ifBlank { "Встреча сохранена в журнале." },
            style = WingmarkTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 10.dp),
        )
        WingmarkText(
            text =
                listOfNotNull(
                    dateFormatter.format(Instant.ofEpochMilli(observedAtEpochMillis)) +
                        ", " + timeFormatter.format(Instant.ofEpochMilli(observedAtEpochMillis)),
                    placeLabel.takeIf { it.isNotBlank() } ?: "Место не указано",
                ).joinToString(" · "),
            style = WingmarkTheme.typography.bodyMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 28.dp),
        )
        WingmarkPrimaryButton(
            text = "Открыть вид",
            onClick = onOpenSpecies,
            modifier = Modifier.fillMaxWidth().widthIn(max = WingmarkDimens.contentMaxWidth),
        )
        WingmarkSecondaryButton(
            text = "Открыть журнал",
            onClick = onOpenJournal,
            modifier =
                Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .widthIn(max = WingmarkDimens.contentMaxWidth),
        )
    }
}

@Composable
fun PlaceMapPickerScreen(
    mapProvider: com.wingmark.core.map.MapProvider,
    latitude: Double,
    longitude: Double,
    onDismiss: () -> Unit,
    onReadMyLocation: (
        onLocated: (latitude: Double, longitude: Double) -> Unit,
        onUnavailable: () -> Unit,
    ) -> Unit,
    onPick: (Double, Double) -> Unit,
) {
    val startLat = latitude.takeIf { it != 0.0 } ?: 55.7558
    val startLon = longitude.takeIf { it != 0.0 } ?: 37.6173
    var centerLat by remember { mutableStateOf(startLat) }
    var centerLon by remember { mutableStateOf(startLon) }
    var cameraLat by remember { mutableStateOf(startLat) }
    var cameraLon by remember { mutableStateOf(startLon) }
    var cameraEpoch by remember { mutableStateOf(0) }
    var locating by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }
    var permissionDenied by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val fineLocationPermission = Manifest.permission.ACCESS_FINE_LOCATION
    val coarseLocationPermission = Manifest.permission.ACCESS_COARSE_LOCATION

    fun hasLocationPermission(): Boolean {
        val fine =
            ContextCompat.checkSelfPermission(context, fineLocationPermission) ==
                PackageManager.PERMISSION_GRANTED
        val coarse =
            ContextCompat.checkSelfPermission(context, coarseLocationPermission) ==
                PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun moveMapTo(
        lat: Double,
        lon: Double,
    ) {
        cameraLat = lat
        cameraLon = lon
        centerLat = lat
        centerLon = lon
        cameraEpoch += 1
        locationMessage = null
        permissionDenied = false
    }

    fun readMyLocation() {
        locating = true
        locationMessage = null
        onReadMyLocation(
            { lat, lon ->
                locating = false
                moveMapTo(lat, lon)
            },
            {
                locating = false
                locationMessage =
                    "Не удалось определить местоположение. Проверьте, что геолокация включена."
            },
        )
    }

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            if (granted || hasLocationPermission()) {
                permissionDenied = false
                readMyLocation()
            } else {
                permissionDenied = true
                locationMessage =
                    "Чтобы карта перешла к вашему месту, разрешите геолокацию."
            }
        }

    fun requestMyLocation() {
        if (hasLocationPermission()) {
            permissionDenied = false
            readMyLocation()
        } else {
            locationMessage = "Чтобы карта перешла к вашему месту, разрешите геолокацию."
            locationPermissionLauncher.launch(fineLocationPermission)
        }
    }

    BackHandler(onBack = onDismiss)
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(WingmarkTheme.colors.surfaceContainerLow)
                .safeDrawingPadding()
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 20.dp),
    ) {
        WingmarkText(
            text = "Сдвиньте карту, чтобы метка была на месте встречи",
            style = WingmarkTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds(),
        ) {
            mapProvider.MapView(
                state =
                    com.wingmark.core.map.MapViewState(
                        camera =
                            com.wingmark.core.map.MapCamera(
                                latitude = cameraLat,
                                longitude = cameraLon,
                                zoom = 15f,
                            ),
                        cameraEpoch = cameraEpoch,
                    ),
                modifier = Modifier.fillMaxSize(),
                showExternalMapsLink = false,
                onCameraIdle = { lat, lon ->
                    centerLat = lat
                    centerLon = lon
                },
            )
            Box(
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .offset(y = (-18).dp)
                        .size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Place,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp),
                )
                Icon(
                    imageVector = Icons.Filled.Place,
                    contentDescription = "Место встречи",
                    tint = Color(0xFF1B4332),
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        WingmarkTonalButton(
            text = if (locating) "Определяем…" else "Моё местоположение",
            onClick = { if (!locating) requestMyLocation() },
            modifier = Modifier.padding(top = 8.dp),
        )
        WingmarkText(
            text = com.wingmark.core.map.MapCoordinateFormat.format(centerLat, centerLon),
            style = WingmarkTheme.typography.bodySmall,
            color = WingmarkTheme.colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        locationMessage?.let { message ->
            WingmarkText(
                text = message,
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.error,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (permissionDenied) {
            WingmarkTonalButton(
                text = "Разрешить геолокацию",
                onClick = { locationPermissionLauncher.launch(fineLocationPermission) },
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WingmarkSecondaryButton(
                text = "Закрыть",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false,
            )
            WingmarkPrimaryButton(
                text = "Выбрать",
                onClick = { onPick(centerLat, centerLon) },
                modifier = Modifier.weight(1f),
                fillMaxWidth = false,
            )
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    WingmarkText(
        text = text,
        style = WingmarkTheme.typography.labelLarge,
        color = WingmarkTheme.colors.accent,
    )
}
