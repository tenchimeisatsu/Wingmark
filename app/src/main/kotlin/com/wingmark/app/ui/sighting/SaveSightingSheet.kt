package com.wingmark.app.ui.sighting

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.wingmark.app.ui.components.WingmarkModalSheet
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.WingmarkDatePickerDialog
import com.wingmark.app.ui.components.WingmarkTimePickerDialog
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.model.IdSource

@Composable
fun SaveSightingSheet(
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    species: SpeciesEntity? = null,
    fromSoundId: SoundSightingContext? = null,
    editSightingId: String? = null,
    viewModel: SaveSightingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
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
                viewModel.fetchLocation()
            } else {
                viewModel.onLocationPermissionDenied()
            }
        }

    LaunchedEffect(species?.id) {
        species?.let {
            viewModel.prepare(
                speciesId = it.id,
                commonNameRu = it.commonNameRu,
                scientificName = it.scientificName,
            )
        }
    }

    LaunchedEffect(fromSoundId?.speciesId, fromSoundId?.audioFilePath) {
        fromSoundId?.let { sound ->
            viewModel.prepare(
                speciesId = sound.speciesId,
                commonNameRu = sound.commonNameRu,
                scientificName = sound.scientificName,
                audioFilePath = sound.audioFilePath,
                idConfidence = sound.confidence.coerceIn(0f, 1f),
                idSource = IdSource.BIRDNET,
            )
        }
    }

    LaunchedEffect(editSightingId) {
        editSightingId?.let { viewModel.loadForEdit(it) }
    }

    LaunchedEffect(species?.id, fromSoundId?.speciesId, hasLocationPermission) {
        if (species == null && fromSoundId == null) return@LaunchedEffect
        if (hasLocationPermission) {
            viewModel.fetchLocation()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    WingmarkModalSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = WingmarkTheme.screenHorizontal)
                    .padding(bottom = 32.dp),
        ) {
            SaveSightingForm(
                uiState = uiState,
                onNoteChange = viewModel::onNoteChange,
                onPlaceLabelChange = viewModel::onPlaceLabelChange,
                onPickDate = { showDatePicker = true },
                onPickTime = { showTimePicker = true },
                onRequestLocationPermission = {
                    locationPermissionLauncher.launch(fineLocationPermission)
                },
                onRetryLocation = viewModel::fetchLocation,
                onCancel = onDismiss,
                onSave = { viewModel.save(onSaved) },
                showSpeciesSummary = true,
                hasLocationPermission = hasLocationPermission,
            )
        }
    }

    if (showDatePicker) {
        WingmarkDatePickerDialog(
            initialEpochMillis = uiState.observedAtEpochMillis,
            onDismissRequest = { showDatePicker = false },
            onConfirm = { millis ->
                viewModel.applyDate(millis)
                showDatePicker = false
            },
        )
    }

    if (showTimePicker) {
        WingmarkTimePickerDialog(
            initialEpochMillis = uiState.observedAtEpochMillis,
            onDismissRequest = { showTimePicker = false },
            onConfirm = { hour, minute ->
                viewModel.applyTime(hour, minute)
                showTimePicker = false
            },
        )
    }
}
