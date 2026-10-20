package com.wingmark.core.database

import androidx.room.TypeConverter
import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.SyncStatus

class WingmarkTypeConverters {
    @TypeConverter
    fun breedingStatusToInt(value: BreedingStatus): Int = value.ordinal

    @TypeConverter
    fun intToBreedingStatus(value: Int): BreedingStatus = BreedingStatus.entries[value]

    @TypeConverter
    fun idSourceToString(value: IdSource): String =
        when (value) {
            IdSource.BIRDNET -> "birdnet"
            IdSource.MANUAL -> "manual"
        }

    @TypeConverter
    fun stringToIdSource(value: String): IdSource =
        when (value) {
            "birdnet" -> IdSource.BIRDNET
            "manual" -> IdSource.MANUAL
            else -> throw IllegalArgumentException("Unknown id_source: $value")
        }

    @TypeConverter
    fun syncStatusToString(value: SyncStatus): String =
        when (value) {
            SyncStatus.LOCAL -> "local"
        }

    @TypeConverter
    fun stringToSyncStatus(value: String): SyncStatus =
        when (value) {
            "local" -> SyncStatus.LOCAL
            else -> throw IllegalArgumentException("Unknown sync_status: $value")
        }
}
