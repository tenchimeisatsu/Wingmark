package com.wingmark.app.catalog

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CatalogImportSnapshot(
    val inProgress: Boolean = false,
    val stage: String = "",
    val detail: String = "",
    val progress: Float? = null,
)

@Singleton
class CatalogImportProgress
    @Inject
    constructor() {
        private val _snapshot = MutableStateFlow(CatalogImportSnapshot())
        val snapshot: StateFlow<CatalogImportSnapshot> = _snapshot.asStateFlow()

        fun start(
            stage: String,
            detail: String = "",
        ) {
            _snapshot.value =
                CatalogImportSnapshot(
                    inProgress = true,
                    stage = stage,
                    detail = detail,
                    progress = null,
                )
        }

        fun update(
            stage: String,
            detail: String = "",
            progress: Float? = null,
        ) {
            _snapshot.value =
                CatalogImportSnapshot(
                    inProgress = true,
                    stage = stage,
                    detail = detail,
                    progress = progress,
                )
        }

        fun finish() {
            _snapshot.value = CatalogImportSnapshot()
        }
    }
