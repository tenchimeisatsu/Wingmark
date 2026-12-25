package com.wingmark.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.wingmark.core.database.entity.SpeciesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeciesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(species: List<SpeciesEntity>)

    @Transaction
    suspend fun importCatalog(species: List<SpeciesEntity>) {
        insertAll(species)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(species: SpeciesEntity)

    @Query("SELECT * FROM species WHERE id = :id")
    suspend fun getById(id: String): SpeciesEntity?

    @Query("SELECT * FROM species ORDER BY common_name_ru ASC")
    fun observeAllOrdered(): Flow<List<SpeciesEntity>>

    @Query(
        """
        SELECT species.* FROM species
        INNER JOIN species_fts ON species.rowid = species_fts.rowid
        WHERE species_fts MATCH :matchQuery
        ORDER BY species.common_name_ru ASC
        """,
    )
    fun searchFts(matchQuery: String): Flow<List<SpeciesEntity>>

    @Query(
        """
        SELECT * FROM species
        WHERE family_ru LIKE :prefix || '%'
        ORDER BY common_name_ru ASC
        """,
    )
    fun searchFamily(prefix: String): Flow<List<SpeciesEntity>>

    @Query("SELECT COUNT(*) FROM species")
    suspend fun count(): Int

    @Query("SELECT id, scientific_name FROM species")
    suspend fun getScientificIndexRows(): List<SpeciesScientificIndexRow>

    @Query("SELECT id FROM species")
    suspend fun getAllIds(): List<String>

    @Query("SELECT * FROM species ORDER BY common_name_ru ASC")
    suspend fun getAllOrdered(): List<SpeciesEntity>

    @Query("UPDATE species SET thumbnail_asset = :thumbnailAsset WHERE id = :id")
    suspend fun updateThumbnailAsset(
        id: String,
        thumbnailAsset: String,
    )

    @Query(
        """
        SELECT * FROM species
        WHERE id IN (:ids)
        ORDER BY common_name_ru ASC
        """,
    )
    suspend fun getByIds(ids: List<String>): List<SpeciesEntity>
}
