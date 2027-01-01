package com.wingmark.core.backup

data class BackupApplyResult(
    val imported: Int,
    val skippedConflicts: Int,
    val overwritten: Int,
    val skippedUnknownSpecies: Int,
    val audioFilesRestored: Int,
    val photoFilesRestored: Int = 0,
)
