package com.wingmark.app.testing

import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.Sighting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeSightingRepository : SightingRepository {
    val saved = mutableListOf<Sighting>()
    private val sightingsById = mutableMapOf<String, Sighting>()
    private val lifeList = MutableStateFlow<List<LifeListEntry>>(emptyList())
    private val allSightings = MutableStateFlow<List<Sighting>>(emptyList())
    private val bySpecies = mutableMapOf<String, MutableStateFlow<List<Sighting>>>()

    fun setLifeList(entries: List<LifeListEntry>) {
        lifeList.value = entries
    }

    override suspend fun save(sighting: Sighting) {
        saved.add(sighting)
        sightingsById[sighting.id] = sighting
    }

    override suspend fun deleteById(id: String) {
        sightingsById.remove(id)
    }

    override suspend fun getById(id: String): Sighting? = sightingsById[id]

    override fun observeBySpeciesId(speciesId: String): Flow<List<Sighting>> =
        bySpecies.getOrPut(speciesId) { MutableStateFlow(emptyList()) }.asStateFlow()

    override fun observeAllOrdered(): Flow<List<Sighting>> = allSightings.asStateFlow()

    override fun observeLifeList(): Flow<List<LifeListEntry>> = lifeList.asStateFlow()
}
