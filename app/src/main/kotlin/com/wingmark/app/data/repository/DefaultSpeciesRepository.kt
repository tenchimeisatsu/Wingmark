package com.wingmark.app.data.repository

import com.wingmark.app.domain.repository.SpeciesRepository
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.mapper.toModel
import com.wingmark.core.model.Species
import javax.inject.Inject

class DefaultSpeciesRepository
    @Inject
    constructor(
        private val speciesDao: SpeciesDao,
    ) : SpeciesRepository {
        override suspend fun getById(id: String): Species? =
            speciesDao.getById(id)?.toModel()
    }
