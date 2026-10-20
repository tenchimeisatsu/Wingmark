package com.wingmark.app.testing

import com.wingmark.app.domain.repository.SpeciesRepository
import com.wingmark.core.model.Species

class FakeSpeciesRepository : SpeciesRepository {
    private val byId = mutableMapOf<String, Species>()

    fun put(species: Species) {
        byId[species.id] = species
    }

    override suspend fun getById(id: String): Species? = byId[id]
}
