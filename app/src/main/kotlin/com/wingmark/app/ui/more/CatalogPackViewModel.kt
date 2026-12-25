package com.wingmark.app.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wingmark.app.domain.repository.CatalogPackRepository
import com.wingmark.app.domain.repository.CatalogPackStatus
import com.wingmark.app.work.CatalogDownloadScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CatalogPackViewModel
    @Inject
    constructor(
        private val catalogPackRepository: CatalogPackRepository,
        private val catalogDownloadScheduler: CatalogDownloadScheduler,
    ) : ViewModel() {
        val status: StateFlow<CatalogPackStatus> =
            catalogPackRepository.status.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CatalogPackStatus(),
            )

        init {
            viewModelScope.launch {
                catalogPackRepository.refreshStatus()
            }
        }

        fun downloadPack() {
            if (catalogPackRepository.status.value.downloadInProgress) return
            catalogPackRepository.markDownloadQueued()
            catalogDownloadScheduler.enqueue()
        }

        fun cancelDownload() {
            catalogDownloadScheduler.cancel()
            catalogPackRepository.cancelDownload()
        }

        fun removePack() {
            viewModelScope.launch {
                catalogPackRepository.removeDownloadedPack()
            }
        }
    }
