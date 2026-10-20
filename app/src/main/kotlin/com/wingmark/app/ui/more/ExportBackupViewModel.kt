package com.wingmark.app.ui.more

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.BuildConfig
import com.wingmark.app.backup.BackupSnapshotFactory
import com.wingmark.app.domain.usecase.ExportBackupUseCase
import com.wingmark.core.backup.BackupExportOptions
import com.wingmark.core.backup.WingmarkBackupArtifacts
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ExportBackupViewModel
    @Inject
    constructor(
        private val exportBackupUseCase: ExportBackupUseCase,
        private val snapshotFactory: BackupSnapshotFactory,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ExportBackupUiState())
        val uiState: StateFlow<ExportBackupUiState> = _uiState.asStateFlow()

        init {
            refreshPreview()
        }

        fun setIncludeAudio(includeAudio: Boolean) {
            _uiState.update { it.copy(includeAudio = includeAudio) }
            refreshPreview()
        }

        fun refreshPreview() {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingPreview = true, errorMessage = null) }
                runCatching {
                    val payload =
                        snapshotFactory.build(
                            appVersion = BuildConfig.VERSION_NAME,
                            options = BackupExportOptions(includeAudio = _uiState.value.includeAudio),
                        )
                    val audioBytes =
                        if (_uiState.value.includeAudio) {
                            payload.sightings.sumOf { row ->
                                val path = row.sighting.audioFilePath ?: return@sumOf 0L
                                File(path).takeIf { file -> file.isFile }?.length() ?: 0L
                            }
                        } else {
                            0L
                        }
                    val estimatedBytes = audioBytes + payload.sightings.size * 512L + 4_096L
                    ExportBackupPreview(
                        sightingCount = payload.sightings.size,
                        audioFileCount =
                            payload.sightings.count { row ->
                                val path = row.sighting.audioFilePath
                                path != null && File(path).isFile
                            },
                        estimatedBytes = estimatedBytes,
                    )
                }.onSuccess { preview ->
                    _uiState.update {
                        it.copy(
                            isLoadingPreview = false,
                            preview = preview,
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingPreview = false,
                            errorMessage = error.message ?: "Не удалось подготовить экспорт",
                        )
                    }
                }
            }
        }

        fun exportTo(destination: Uri) {
            viewModelScope.launch {
                _uiState.update {
                    it.copy(isExporting = true, errorMessage = null, successMessage = null)
                }
                runCatching {
                    exportBackupUseCase.invoke(
                        destination = destination,
                        appVersion = BuildConfig.VERSION_NAME,
                        options = BackupExportOptions(includeAudio = _uiState.value.includeAudio),
                    )
                }.onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            successMessage =
                                "Экспортировано наблюдений: ${result.sightingsExported}" +
                                    if (result.audioFilesExported > 0) {
                                        ", аудио: ${result.audioFilesExported}"
                                    } else {
                                        ""
                                    },
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = error.message ?: "Ошибка экспорта",
                        )
                    }
                }
            }
        }

        fun suggestedFileName(): String = WingmarkBackupArtifacts.suggestedFileName()
    }

data class ExportBackupUiState(
    val includeAudio: Boolean = false,
    val isLoadingPreview: Boolean = true,
    val isExporting: Boolean = false,
    val preview: ExportBackupPreview? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
)

data class ExportBackupPreview(
    val sightingCount: Int,
    val audioFileCount: Int,
    val estimatedBytes: Long,
)
