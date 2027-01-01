package com.wingmark.app.ui.identify.sound
import com.wingmark.app.ui.theme.WingmarkTheme

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.ui.components.WingmarkDialog
import com.wingmark.app.ui.components.WingmarkLoadingBlock
import com.wingmark.app.ui.components.WingmarkRecordButton
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkTonalButton
import com.wingmark.app.ui.theme.WingmarkDimens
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
    var confirmLeave by remember { mutableStateOf(false) }
    val networkOnline = com.wingmark.app.network.rememberNetworkOnline()
    LaunchedEffect(networkOnline) {
        if (!networkOnline) {
            viewModel.markOfflineIfIdle()
        }
    }

    BackHandler(enabled = uiState.phase == SoundRecordPhase.Recording) {
        confirmLeave = true
    }

    if (confirmLeave) {
        WingmarkDialog(
            onDismissRequest = { confirmLeave = false },
            title = "Остановить запись и выйти?",
            text = "Если выйти сейчас, эта запись не сохранится.",
            confirmLabel = "Выйти",
            onConfirm = {
                confirmLeave = false
                onNavigateBack()
            },
            onDismiss = { confirmLeave = false },
        )
    }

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
        title = "Определить по пению",
        onNavigateBack = {
            if (uiState.phase == SoundRecordPhase.Recording) {
                confirmLeave = true
            } else {
                onNavigateBack()
            }
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = WingmarkTheme.screenHorizontal)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WingmarkText(
                text = "Запишите пение или позывку: от 3 секунд, лучше 5–15. Направьте микрофон к птице.",
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            WingmarkText(
                text = "При сети запись уходит на сервер WildEcho только чтобы подсказать вид.",
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )

            WingmarkSurface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                shape = WingmarkTheme.shapes.extraLarge,
                color = WingmarkTheme.colors.surface,
            ) {
                SoundWaveformStrip(
                    samples = uiState.waveformSamples,
                    isActive = uiState.phase == SoundRecordPhase.Recording,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(WingmarkTheme.shapes.extraLarge),
                )
            }

            WingmarkText(
                text = formatRecordingTimer(uiState.durationMs),
                style =
                    WingmarkTheme.typography.displaySmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            SoundLevelMeter(
                level = uiState.currentLevel,
                active = uiState.phase == SoundRecordPhase.Recording,
            )

            SoundRecordHint(
                text =
                    when (uiState.phase) {
                        SoundRecordPhase.Recording ->
                            if (uiState.durationMs < 3_000L) {
                                val left = ((3_000L - uiState.durationMs) / 1000L).coerceAtLeast(1L)
                                "Подождите ещё $left ${secondsWord(left)}"
                            } else {
                                SOUND_RECORD_HINT_CAN_STOP
                            }
                        SoundRecordPhase.Processing -> "Распознаём запись…"
                        else -> SOUND_RECORD_HINT_IDLE
                    },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Spacer(modifier = Modifier.height(24.dp))

            when (uiState.phase) {
                SoundRecordPhase.OfflineUnavailable -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = WingmarkDimens.interactionBottom),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WingmarkText(
                            text = "Без сети определить птицу по пению нельзя. Можно открыть справочник или повторить запись позже.",
                            style = WingmarkTheme.typography.bodyLarge,
                        )
                        WingmarkTonalButton(
                            text = "Открыть справочник",
                            onClick = onNavigateToManualSearch,
                        )
                        WingmarkTonalButton(
                            text = "Записать ещё раз",
                            onClick = { viewModel.dismissOfflineState() },
                        )
                    }
                }
                SoundRecordPhase.Idle, SoundRecordPhase.Recording -> {
                    val recording = uiState.phase == SoundRecordPhase.Recording
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = WingmarkDimens.interactionBottom),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!recording && !hasRecordPermission) {
                            WingmarkTonalButton(
                                text = "Разрешить микрофон",
                                onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            )
                        } else {
                            WingmarkRecordButton(
                                recording = recording,
                                onClick = {
                                    if (recording) {
                                        viewModel.stopRecording()
                                    } else {
                                        viewModel.startRecording()
                                    }
                                },
                                contentDescription =
                                    if (recording) {
                                        "Остановить запись"
                                    } else {
                                        "Начать запись"
                                    },
                            )
                        }
                        if (!recording) {
                            uiState.errorMessage?.let { message ->
                                WingmarkText(
                                    text = message,
                                    color = WingmarkTheme.colors.error,
                                    style = WingmarkTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
                SoundRecordPhase.Processing -> {
                    WingmarkLoadingBlock(
                        message = "Отправляем запись на распознавание…",
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = WingmarkDimens.interactionBottom),
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundRecordHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    val style = WingmarkTheme.typography.bodyMedium
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val slotHeightPx =
            remember(maxWidthPx, style, density.fontScale, density.density, measurer) {
                SOUND_RECORD_HINT_SLOT_TEXTS.maxOf { hint ->
                    measurer
                        .measure(
                            text = hint,
                            style = style,
                            constraints =
                                if (maxWidthPx == Constraints.Infinity) {
                                    Constraints()
                                } else {
                                    Constraints(maxWidth = maxWidthPx)
                                },
                        ).size
                        .height
                }
            }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { slotHeightPx.toDp() }),
            contentAlignment = Alignment.Center,
        ) {
            WingmarkText(
                text = text,
                style = style,
                color = WingmarkTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SoundLevelLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    val style = WingmarkTheme.typography.labelLarge
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val slotHeightPx =
            remember(maxWidthPx, style, density.fontScale, density.density, measurer) {
                SOUND_LEVEL_LABEL_SLOT_TEXTS.maxOf { label ->
                    measurer
                        .measure(
                            text = label,
                            style = style,
                            constraints =
                                if (maxWidthPx == Constraints.Infinity) {
                                    Constraints()
                                } else {
                                    Constraints(maxWidth = maxWidthPx)
                                },
                        ).size
                        .height
                }
            }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { slotHeightPx.toDp() }),
            contentAlignment = Alignment.CenterStart,
        ) {
            WingmarkText(
                text = text,
                style = style,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SoundLevelMeter(
    level: Float,
    active: Boolean,
) {
    val animated by animateFloatAsState(
        targetValue = if (active) level.coerceIn(0.04f, 1f) else 0.04f,
        label = "soundLevel",
    )
    val track = WingmarkTheme.colors.surfaceContainerHighest
    val fill = WingmarkTheme.colors.primary
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SoundLevelLabel(
            text = if (active) SOUND_LEVEL_LABEL_ACTIVE else SOUND_LEVEL_LABEL_IDLE,
        )
        Canvas(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(10.dp),
        ) {
            drawRoundRect(
                color = track,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
            )
            drawRoundRect(
                color = fill,
                size = Size(size.width * animated, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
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

private const val SOUND_RECORD_HINT_IDLE = "Нажмите на микрофон, чтобы начать запись."
private const val SOUND_RECORD_HINT_CAN_STOP =
    "Можно остановить. Через 15 секунд запись закончится сама."

private val SOUND_RECORD_HINT_SLOT_TEXTS =
    listOf(
        SOUND_RECORD_HINT_IDLE,
        "Подождите ещё 1 секунду",
        "Подождите ещё 2 секунды",
        "Подождите ещё 3 секунды",
        SOUND_RECORD_HINT_CAN_STOP,
        "Распознаём запись…",
    )

private const val SOUND_LEVEL_LABEL_IDLE = "Уровень звука появится во время записи"
private const val SOUND_LEVEL_LABEL_ACTIVE = "Уровень звука"

private val SOUND_LEVEL_LABEL_SLOT_TEXTS =
    listOf(
        SOUND_LEVEL_LABEL_IDLE,
        SOUND_LEVEL_LABEL_ACTIVE,
    )

private fun formatRecordingTimer(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

private fun secondsWord(count: Long): String {
    val mod100 = (count % 100).toInt()
    val mod10 = (count % 10).toInt()
    return when {
        mod100 in 11..14 -> "секунд"
        mod10 == 1 -> "секунду"
        mod10 in 2..4 -> "секунды"
        else -> "секунд"
    }
}
