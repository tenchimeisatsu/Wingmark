package com.wingmark.app.ui.more

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.usecase.ImportBackupUseCase
import com.wingmark.core.backup.BackupImportException
import com.wingmark.core.backup.BackupImportMode
import com.wingmark.core.database.dao.SightingDao
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ImportBackupViewModel
    @Inject
    constructor(
        private val importBackupUseCase: ImportBackupUseCase,
        private val sightingDao: SightingDao,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ImportBackupUiState())
        val uiState: StateFlow<ImportBackupUiState> = _uiState.asStateFlow()

        private var selectedUri: Uri? = null

        fun onArchiveSelected(uri: Uri) {
            selectedUri = uri
            viewModelScope.launch {
                _uiState.update {
                    it.copy(
                        isLoadingPreview = true,
                        errorMessage = null,
                        successMessage = null,
                        preview = null,
                    )
                }
                runCatching {
                    val parsed = importBackupUseCase.parseArchive(uri)
                    val existingIds =
                        sightingDao.getAllOrdered().map { entity -> entity.id }.toSet()
                    val conflicts =
                        parsed.sightings.count { row -> row.sighting.id in existingIds }
                    ImportBackupPreview(
                        exportedAt = parsed.manifest.exportedAt,
                        appVersion = parsed.manifest.appVersion,
                        catalogVersion = parsed.manifest.speciesCatalogVersion,
                        sightingCount = parsed.sightings.size,
                        includesAudio = parsed.manifest.includesAudio,
                        conflictCount = conflicts,
                        localSightingCount = existingIds.size,
                    )
                }.onSuccess { preview ->
                    _uiState.update {
                        it.copy(isLoadingPreview = false, preview = preview)
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingPreview = false,
                            errorMessage = error.toUserMessage(),
                        )
                    }
                }
            }
        }

        fun setImportMode(mode: BackupImportMode) {
            _uiState.update { it.copy(importMode = mode) }
        }

        fun importSelectedArchive() {
            val uri = selectedUri ?: return
            viewModelScope.launch {
                _uiState.update {
                    it.copy(isImporting = true, errorMessage = null, successMessage = null)
                }
                runCatching {
                    importBackupUseCase.import(uri, _uiState.value.importMode)
                }.onSuccess { result ->
                    val message =
                        buildString {
                            append("Добавлено встреч: ${result.imported}.")
                            if (result.skippedConflicts > 0) {
                                append(" Пропущено уже существующих: ${result.skippedConflicts}.")
                            }
                            if (result.overwritten > 0) {
                                append(" Обновлено: ${result.overwritten}.")
                            }
                            if (result.skippedUnknownSpecies > 0) {
                                append(" Без вида в справочнике: ${result.skippedUnknownSpecies}.")
                            }
                            if (result.photoFilesRestored > 0) {
                                append(" Своих фото: ${result.photoFilesRestored}.")
                            }
                            if (result.audioFilesRestored > 0) {
                                append(" Записей пения: ${result.audioFilesRestored}.")
                            }
                        }
                    _uiState.update {
                        it.copy(isImporting = false, successMessage = message)
                    }
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            errorMessage = error.toUserMessage(),
                        )
                    }
                }
            }
        }

        private fun Throwable.toUserMessage(): String =
            when (this) {
                is BackupImportException.UnsupportedFormatVersion ->
                    "Эта копия сделана в другой версии приложения."
                is BackupImportException ->
                    "Не удалось прочитать файл копии."
                else ->
                    "Не удалось вернуть журнал."
            }
    }

data class ImportBackupUiState(
    val importMode: BackupImportMode = BackupImportMode.MERGE_SKIP_CONFLICTS,
    val isLoadingPreview: Boolean = false,
    val isImporting: Boolean = false,
    val preview: ImportBackupPreview? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
)

data class ImportBackupPreview(
    val exportedAt: String,
    val appVersion: String,
    val catalogVersion: String,
    val sightingCount: Int,
    val includesAudio: Boolean,
    val conflictCount: Int,
    val localSightingCount: Int,
)
