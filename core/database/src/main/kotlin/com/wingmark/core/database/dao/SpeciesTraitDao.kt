package com.wingmark.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.wingmark.core.database.entity.SpeciesTraitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeciesTraitDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(traits: List<SpeciesTraitEntity>)

    @Query("SELECT * FROM species_traits WHERE species_id = :speciesId")
    suspend fun getBySpeciesId(speciesId: String): List<SpeciesTraitEntity>

    @Query("SELECT * FROM species_traits")
    suspend fun getAll(): List<SpeciesTraitEntity>

    @Query("SELECT * FROM species_traits")
    fun observeAll(): Flow<List<SpeciesTraitEntity>>

    @Query("SELECT COUNT(*) FROM species_traits")
    suspend fun count(): Int

    @Query("DELETE FROM species_traits")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(traits: List<SpeciesTraitEntity>) {
        deleteAll()
        if (traits.isNotEmpty()) {
            insertAll(traits)
        }
    }
}
