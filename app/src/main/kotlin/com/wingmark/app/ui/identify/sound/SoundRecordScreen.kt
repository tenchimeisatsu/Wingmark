package com.wingmark.app.ui.identify.sound
import com.wingmark.app.ui.theme.WingmarkTheme

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import com.wingmark.app.ui.components.WingmarkLoadingBlock
import com.wingmark.app.ui.components.WingmarkTonalButton
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkRecordButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.theme.WingmarkDimens
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.theme.SoundWaveformStripDark
import com.wingmark.app.ui.theme.SoundWaveformStripLight
import com.wingmark.core.audio.AudioPermissions
import kotlin.math.max

@Composable
fun SoundRecordScreen(
    onNavigateBack: () -> Unit,
    onNavigateToResults: () -> Unit,
    onNavigateToManualSearch: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SoundRecordViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.navigation) {
        when (uiState.navigation) {
            SoundRecordNavTarget.Results -> {
                onNavigateToResults()
                viewModel.onNavigationHandled()
            }
            null -> Unit
        }
    }
    val context = LocalContext.current
    var hasRecordPermission by remember {
        mutableStateOf(AudioPermissions.hasRecordAudio(context))
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            hasRecordPermission = granted
            if (granted) {
                viewModel.startRecording()
            }
        }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Запись пения",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = WingmarkTheme.screenHorizontal)
                    .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                WingmarkText(
                    text = "Запишите 3–10 секунд и направьте микрофон на птицу.",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                WingmarkText(
                    text =
                        "Распознавание идёт через бесплатный сервис WildEcho и требует интернет. " +
                            "Это подсказка, а не окончательное определение.",
                    style = WingmarkTheme.typography.bodySmall,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                )

                WingmarkSurface(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                    shape = WingmarkTheme.shapes.extraLarge,
                    color = WingmarkTheme.colors.surface,
                ) {
                    SoundWaveformStrip(
                        samples = uiState.waveformSamples,
                        isActive = uiState.phase == SoundRecordPhase.Recording,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(WingmarkTheme.shapes.extraLarge),
                    )
                }

                WingmarkText(
                    text = formatRecordingTimer(uiState.durationMs),
                    style =
                        WingmarkTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                    color = WingmarkTheme.colors.onSurface,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            when (uiState.phase) {
                SoundRecordPhase.OfflineUnavailable -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = WingmarkDimens.interactionBottom),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WingmarkText(
                            text = "Нет интернета — определение по голосу недоступно.",
                            style = WingmarkTheme.typography.bodyLarge,
                            color = WingmarkTheme.colors.onSurface,
                        )
                        WingmarkText(
                            text = "Найдите вид в справочнике или подключитесь к сети и запишите снова.",
                            style = WingmarkTheme.typography.bodyMedium,
                            color = WingmarkTheme.colors.onSurfaceVariant,
                        )
                        WingmarkTonalButton(
                            text = "К справочнику",
                            onClick = onNavigateToManualSearch,
                        )
                        WingmarkTonalButton(
                            text = "Записать снова",
                            onClick = { viewModel.dismissOfflineState() },
                        )
                    }
                }
                SoundRecordPhase.Idle -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = WingmarkDimens.interactionBottom),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RecordControlsIdle(
                            hasPermission = hasRecordPermission,
                            onRequestPermission = {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onStartRecording = {
                                if (hasRecordPermission) {
                                    viewModel.startRecording()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                        )
                        uiState.errorMessage?.let { message ->
                            WingmarkText(
                                text = message,
                                color = WingmarkTheme.colors.error,
                                style = WingmarkTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                SoundRecordPhase.Recording -> {
                    WingmarkRecordButton(
                        recording = true,
                        onClick = { viewModel.stopRecording() },
                        modifier =
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = WingmarkDimens.interactionBottom),
                        contentDescription = "Остановить запись",
                    )
                }
                SoundRecordPhase.Processing -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = WingmarkDimens.interactionBottom),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WingmarkLoadingBlock(message = "Отправляем запись на распознавание…")
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordControlsIdle(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onStartRecording: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!hasPermission) {
            WingmarkText(
                text = "Нужен доступ к микрофону, чтобы записать пение.",
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
            WingmarkTonalButton(
                text = "Разрешить микрофон",
                onClick = onRequestPermission,
            )
        } else {
            WingmarkRecordButton(
                recording = false,
                onClick = onStartRecording,
                contentDescription = "Начать запись",
            )
        }
    }
}

@Composable
fun SoundWaveformStrip(
    samples: List<Float>,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val stripBackground = com.wingmark.app.ui.theme.LocalWingmarkWaveform.current
    val barColor = WingmarkTheme.colors.primary
    val displaySamples =
        remember(samples, isActive) {
            if (samples.isEmpty()) {
                List(48) { 0.08f }
            } else {
                samples
            }
        }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = stripBackground, size = size)
            val barCount = max(displaySamples.size, 1)
            val gap = 3f
            val barWidth = (size.width - gap * (barCount - 1)) / barCount
            val maxBarHeight = size.height * 0.85f
            displaySamples.forEachIndexed { index, level ->
                val normalized = if (isActive) level.coerceIn(0.05f, 1f) else 0.08f
                val barHeight = maxBarHeight * normalized
                val x = index * (barWidth + gap)
                val y = (size.height - barHeight) / 2f
                drawRoundRect(
                    color = barColor.copy(alpha = if (isActive) 0.95f else 0.35f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }
    }
}

private fun formatRecordingTimer(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
