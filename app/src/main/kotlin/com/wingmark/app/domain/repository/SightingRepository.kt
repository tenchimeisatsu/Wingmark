package com.wingmark.app.domain.repository

import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.Sighting
import kotlinx.coroutines.flow.Flow

interface SightingRepository {
    suspend fun save(sighting: Sighting)

    suspend fun deleteById(id: String)

    suspend fun getById(id: String): Sighting?

    fun observeBySpeciesId(speciesId: String): Flow<List<Sighting>>

    fun observeAllOrdered(): Flow<List<Sighting>>

    fun observeLifeList(): Flow<List<LifeListEntry>>
}
