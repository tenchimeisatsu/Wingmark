package com.wingmark.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.wingmark.core.database.entity.SightingEntity
import com.wingmark.core.database.model.LifeListRow
import kotlinx.coroutines.flow.Flow

@Dao
interface SightingDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(sighting: SightingEntity)

    @Update
    suspend fun update(sighting: SightingEntity)

    /** Вставка новой встречи или правка существующей без DELETE и без CASCADE по фото. */
    @Upsert
    suspend fun upsert(sighting: SightingEntity)

    @Delete
    suspend fun delete(sighting: SightingEntity)

    @Query("SELECT * FROM sightings WHERE id = :id")
    suspend fun getById(id: String): SightingEntity?

    @Query(
        """
        SELECT * FROM sightings
        WHERE species_id = :speciesId
        ORDER BY observed_at_epoch DESC
        """,
    )
    fun observeBySpeciesId(speciesId: String): Flow<List<SightingEntity>>

    @Query(
        """
        SELECT s.*,
               COUNT(sg.id) AS sighting_count,
               MAX(sg.observed_at_epoch) AS last_seen
        FROM species s
        INNER JOIN sightings sg ON sg.species_id = s.id
        GROUP BY s.id
        ORDER BY last_seen DESC
        """,
    )
    fun observeLifeList(): Flow<List<LifeListRow>>

    @Query(
        """
        SELECT * FROM sightings
        ORDER BY observed_at_epoch DESC
        """,
    )
    fun observeAllOrdered(): Flow<List<SightingEntity>>

    @Query(
        """
        SELECT * FROM sightings
        ORDER BY observed_at_epoch DESC
        """,
    )
    suspend fun getAllOrdered(): List<SightingEntity>

    @Query(
        """
        SELECT s.*,
               COUNT(sg.id) AS sighting_count,
               MAX(sg.observed_at_epoch) AS last_seen
        FROM species s
        INNER JOIN sightings sg ON sg.species_id = s.id
        GROUP BY s.id
        ORDER BY last_seen DESC
        """,
    )
    suspend fun getLifeListSnapshot(): List<LifeListRow>

    @Query("DELETE FROM sightings")
    suspend fun deleteAll()

    @Query(
        """
        SELECT s.id FROM sightings s
        LEFT JOIN weather_snapshots w ON w.sighting_id = s.id
        WHERE w.sighting_id IS NULL
        AND (s.latitude != 0.0 OR s.longitude != 0.0)
        """,
    )
    suspend fun getIdsNeedingWeatherBackfill(): List<String>
}
