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
                    val photoBytes =
                        payload.sightings.sumOf { row ->
                            row.photos.sumOf { photo ->
                                File(photo.filePath).takeIf { file -> file.isFile }?.length() ?: 0L
                            }
                        }
                    val photoFileCount =
                        payload.sightings.sumOf { row ->
                            row.photos.count { photo -> File(photo.filePath).isFile }
                        }
                    val estimatedBytes = audioBytes + photoBytes + payload.sightings.size * 512L + 4_096L
                    ExportBackupPreview(
                        sightingCount = payload.sightings.size,
                        audioFileCount =
                            payload.sightings.count { row ->
                                val path = row.sighting.audioFilePath
                                path != null && File(path).isFile
                            },
                        photoFileCount = photoFileCount,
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
                            errorMessage = "Не удалось подготовить копию журнала.",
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
                                buildString {
                                    append("Сохранено встреч: ${result.sightingsExported}.")
                                    if (result.photoFilesExported > 0) {
                                        append(" Своих фото: ${result.photoFilesExported}.")
                                    }
                                    if (result.audioFilesExported > 0) {
                                        append(" Записей пения: ${result.audioFilesExported}.")
                                    }
                                },
                        )
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = "Не удалось сохранить копию журнала.",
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
    val photoFileCount: Int,
    val estimatedBytes: Long,
)
