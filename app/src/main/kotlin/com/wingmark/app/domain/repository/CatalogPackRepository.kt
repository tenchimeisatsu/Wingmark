package com.wingmark.app.domain.repository

import com.wingmark.app.catalog.CatalogPackException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface CatalogPackRepository {
    val status: StateFlow<CatalogPackStatus>

    fun observeCatalogVersion(): Flow<String?>

    fun observeDownloadCompleted(): Flow<Boolean>

    suspend fun refreshStatus()

    fun markDownloadQueued()

    suspend fun downloadAndImport()

    fun cancelDownload()

    suspend fun removeDownloadedPack()

    suspend fun installedSizeBytes(): Long
}

data class CatalogPackStatus(
    val speciesCount: Int = 0,
    val catalogVersion: String? = null,
    val fullPackInstalled: Boolean = false,
    val illustrationCount: Int = 0,
    val downloadInProgress: Boolean = false,
    val downloadProgress: Float? = null,
    val downloadStage: String = "",
    val downloadDetail: String = "",
    val lastError: CatalogPackException? = null,
    val installedSizeBytes: Long = 0L,
    /** ZIP pack CDN (optional); without it, photos load from the internet into local storage. */
    val packUrlConfigured: Boolean = false,
)
