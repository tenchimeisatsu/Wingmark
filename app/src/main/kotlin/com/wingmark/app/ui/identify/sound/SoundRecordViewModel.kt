package com.wingmark.app.ui.identify.sound

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.usecase.IdentifyBySoundUseCase
import com.wingmark.core.audio.AudioRecorder
import com.wingmark.core.audio.AudioRecorderStartResult
import com.wingmark.core.audio.AudioRecordingResult
import com.wingmark.core.audio.BirdAudioConfig
import com.wingmark.core.birdnet.BirdIdResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

enum class SoundRecordPhase {
    Idle,
    Recording,
    Processing,
    OfflineUnavailable,
}

enum class SoundRecordNavTarget {
    Results,
}

data class SoundRecordUiState(
    val phase: SoundRecordPhase = SoundRecordPhase.Idle,
    val durationMs: Long = 0L,
    val currentLevel: Float = 0f,
    val waveformSamples: List<Float> = emptyList(),
    val errorMessage: String? = null,
    val navigation: SoundRecordNavTarget? = null,
)

@HiltViewModel
class SoundRecordViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val audioRecorder: AudioRecorder,
        private val identifyBySound: IdentifyBySoundUseCase,
        private val soundIdentifySession: SoundIdentifySession,
    ) : ViewModel() {
        private val config = BirdAudioConfig.Default
        private val recordingsDir: File
            get() = File(context.filesDir, "recordings")

        private val _uiState = MutableStateFlow(SoundRecordUiState())
        val uiState: StateFlow<SoundRecordUiState> = _uiState.asStateFlow()

        private var levelCollectJob: Job? = null
        private var durationCollectJob: Job? = null

        fun markOfflineIfIdle() {
            if (_uiState.value.phase == SoundRecordPhase.Idle) {
                _uiState.update { it.copy(phase = SoundRecordPhase.OfflineUnavailable) }
            }
        }

        fun startRecording() {
            if (_uiState.value.phase == SoundRecordPhase.Recording) return
            levelCollectJob?.cancel()
            durationCollectJob?.cancel()
            _uiState.update {
                it.copy(
                    phase = SoundRecordPhase.Recording,
                    durationMs = 0L,
                    currentLevel = 0f,
                    waveformSamples = emptyList(),
                    errorMessage = null,
                    navigation = null,
                )
            }
            when (val result = audioRecorder.start(recordingsDir)) {
                is AudioRecorderStartResult.Started -> {
                    observeLevels()
                    observeDuration()
                }
                is AudioRecorderStartResult.Failed -> {
                    _uiState.update {
                        it.copy(
                            phase = SoundRecordPhase.Idle,
                            errorMessage = failureMessage(result.reason),
                        )
                    }
                }
            }
        }

        fun stopRecording() {
            if (_uiState.value.phase != SoundRecordPhase.Recording) return
            levelCollectJob?.cancel()
            durationCollectJob?.cancel()
            _uiState.update { it.copy(phase = SoundRecordPhase.Processing, errorMessage = null) }
            viewModelScope.launch {
                val result =
                    withContext(Dispatchers.IO) {
                        audioRecorder.stop(recordingsDir)
                    }
                when (result) {
                    is AudioRecordingResult.Success -> {
                        val identifyResult =
                            identifyBySound(result.clip.file)
                        when (identifyResult) {
                            is BirdIdResult.Success -> {
                                soundIdentifySession.setSuccess(
                                    clip = result.clip,
                                    predictions = identifyResult.predictions,
                                )
                                _uiState.update {
                                    it.copy(
                                        phase = SoundRecordPhase.Idle,
                                        durationMs = 0L,
                                        currentLevel = 0f,
                                        waveformSamples = emptyList(),
                                        navigation = SoundRecordNavTarget.Results,
                                    )
                                }
                            }
                            BirdIdResult.UnavailableOffline -> {
                                _uiState.update {
                                    it.copy(
                                        phase = SoundRecordPhase.OfflineUnavailable,
                                        durationMs = 0L,
                                        currentLevel = 0f,
                                        waveformSamples = emptyList(),
                                    )
                                }
                            }
                            is BirdIdResult.Error -> {
                                _uiState.update {
                                    it.copy(
                                        phase = SoundRecordPhase.Idle,
                                        durationMs = 0L,
                                        currentLevel = 0f,
                                        waveformSamples = emptyList(),
                                        errorMessage = identifyResult.message,
                                    )
                                }
                            }
                        }
                    }
                    is AudioRecordingResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                phase = SoundRecordPhase.Idle,
                                durationMs = 0L,
                                currentLevel = 0f,
                                waveformSamples = emptyList(),
                                errorMessage = failureMessage(result),
                            )
                        }
                    }
                }
            }
        }

        fun dismissError() {
            _uiState.update { it.copy(errorMessage = null) }
        }

        fun dismissOfflineState() {
            _uiState.update {
                it.copy(phase = SoundRecordPhase.Idle, errorMessage = null)
            }
        }

        fun onNavigationHandled() {
            _uiState.update { it.copy(navigation = null) }
        }

        override fun onCleared() {
            levelCollectJob?.cancel()
            durationCollectJob?.cancel()
            audioRecorder.cancel()
            super.onCleared()
        }

        private fun observeLevels() {
            levelCollectJob =
                viewModelScope.launch {
                    audioRecorder.level.collect { level ->
                        _uiState.update { state ->
                            val next =
                                (state.waveformSamples + level).let { samples ->
                                    if (samples.size > MAX_WAVEFORM_SAMPLES) {
                                        samples.takeLast(MAX_WAVEFORM_SAMPLES)
                                    } else {
                                        samples
                                    }
                                }
                            state.copy(
                                waveformSamples = next,
                                currentLevel = level,
                            )
                        }
                    }
                }
        }

        private fun observeDuration() {
            durationCollectJob =
                viewModelScope.launch {
                    audioRecorder.durationMs.collect { ms ->
                        _uiState.update { it.copy(durationMs = ms) }
                        if (ms >= config.maxDurationMs && _uiState.value.phase == SoundRecordPhase.Recording) {
                            stopRecording()
                        }
                    }
                }
        }

        private fun failureMessage(failure: AudioRecordingResult.Failure): String =
            when (failure) {
                is AudioRecordingResult.Failure.TooShort ->
                    "Слишком коротко. Запишите хотя бы 3 секунды."
                AudioRecordingResult.Failure.NotRecording ->
                    "Запись не была начата."
                AudioRecordingResult.Failure.AlreadyRecording ->
                    "Запись уже идёт."
                is AudioRecordingResult.Failure.Error ->
                    failure.message.ifBlank { "Не удалось записать звук." }
            }

        companion object {
            private const val MAX_WAVEFORM_SAMPLES = 72
        }
    }
