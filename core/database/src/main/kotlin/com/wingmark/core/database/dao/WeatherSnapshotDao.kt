package com.wingmark.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.wingmark.core.database.entity.WeatherSnapshotEntity

@Dao
interface WeatherSnapshotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: WeatherSnapshotEntity)

    @Query("SELECT * FROM weather_snapshots WHERE sighting_id = :sightingId")
    suspend fun getBySightingId(sightingId: String): WeatherSnapshotEntity?

    @Query("SELECT * FROM weather_snapshots")
    suspend fun getAll(): List<WeatherSnapshotEntity>
}
