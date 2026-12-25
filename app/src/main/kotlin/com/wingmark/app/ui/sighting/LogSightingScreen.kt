package com.wingmark.app.ui.sighting

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.WingmarkDatePickerDialog
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkTimePickerDialog
import com.wingmark.app.ui.theme.WingmarkTheme

@Composable
fun LogSightingScreen(
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    logViewModel: LogSightingViewModel = hiltViewModel(),
    saveViewModel: SaveSightingViewModel = hiltViewModel(),
) {
    val species by logViewModel.species.collectAsStateWithLifecycle()
    val uiState by saveViewModel.uiState.collectAsStateWithLifecycle()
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
                saveViewModel.fetchLocation()
            } else {
                saveViewModel.onLocationPermissionDenied()
            }
        }

    LaunchedEffect(species?.id) {
        val item = species ?: return@LaunchedEffect
        saveViewModel.prepare(
            speciesId = item.id,
            commonNameRu = item.commonNameRu,
            scientificName = item.scientificName,
        )
    }

    LaunchedEffect(species?.id, hasLocationPermission) {
        if (species == null) return@LaunchedEffect
        if (hasLocationPermission) {
            saveViewModel.fetchLocation()
        } else {
            saveViewModel.onLocationPermissionDenied()
        }
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Новая встреча",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            species?.let { item ->
                item {
                    WingmarkText(
                        text = item.commonNameRu,
                        style = WingmarkTheme.typography.headlineSmall,
                        modifier =
                            Modifier.padding(
                                horizontal = WingmarkTheme.screenHorizontal,
                                vertical = 8.dp,
                            ),
                    )
                    WingmarkText(
                        text = item.scientificName,
                        style =
                            WingmarkTheme.typography.titleMedium.copy(
                                fontStyle = FontStyle.Italic,
                            ),
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        modifier =
                            Modifier.padding(
                                horizontal = WingmarkTheme.screenHorizontal,
                            ),
                    )
                }
            }
            item {
                SaveSightingForm(
                    uiState = uiState,
                    onNoteChange = saveViewModel::onNoteChange,
                    onPlaceLabelChange = saveViewModel::onPlaceLabelChange,
                    onPickDate = { showDatePicker = true },
                    onPickTime = { showTimePicker = true },
                    onRequestLocationPermission = {
                        locationPermissionLauncher.launch(fineLocationPermission)
                    },
                    onRetryLocation = saveViewModel::fetchLocation,
                    onCancel = onNavigateBack,
                    onSave = { saveViewModel.save(onSaved) },
                    showSpeciesSummary = false,
                    hasLocationPermission = hasLocationPermission,
                    modifier =
                        Modifier.padding(
                            horizontal = WingmarkTheme.screenHorizontal,
                            vertical = 16.dp,
                        ),
                )
            }
        }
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
