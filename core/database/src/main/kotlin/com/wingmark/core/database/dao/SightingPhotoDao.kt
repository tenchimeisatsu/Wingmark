package com.wingmark.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.wingmark.core.database.entity.SightingPhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SightingPhotoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: SightingPhotoEntity)

    @Query(
        """
        SELECT * FROM sighting_photos
        WHERE sighting_id = :sightingId
        ORDER BY sort_order ASC, created_at_epoch ASC
        """,
    )
    suspend fun getBySightingId(sightingId: String): List<SightingPhotoEntity>

    @Query("SELECT * FROM sighting_photos")
    suspend fun getAll(): List<SightingPhotoEntity>

    @Query("SELECT DISTINCT sighting_id FROM sighting_photos")
    fun observeSightingIdsWithPhotos(): Flow<List<String>>

    @Query("SELECT * FROM sighting_photos WHERE id = :id")
    suspend fun getById(id: String): SightingPhotoEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM sighting_photos WHERE sighting_id = :sightingId")
    suspend fun maxSortOrder(sightingId: String): Int

    @Query("DELETE FROM sighting_photos WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sighting_photos WHERE sighting_id = :sightingId")
    suspend fun deleteBySightingId(sightingId: String)

    @Query("DELETE FROM sighting_photos")
    suspend fun deleteAll()
}
