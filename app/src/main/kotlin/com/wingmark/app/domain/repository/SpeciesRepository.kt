package com.wingmark.app.domain.repository

import com.wingmark.core.model.Species

interface SpeciesRepository {
    suspend fun getById(id: String): Species?
}
