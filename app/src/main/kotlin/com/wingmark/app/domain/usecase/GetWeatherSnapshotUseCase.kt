package com.wingmark.app.domain.usecase

import com.wingmark.core.database.dao.WeatherSnapshotDao
import com.wingmark.core.database.mapper.toModel
import com.wingmark.core.model.WeatherSnapshot
import javax.inject.Inject

class GetWeatherSnapshotUseCase
    @Inject
    constructor(
        private val weatherSnapshotDao: WeatherSnapshotDao,
    ) {
        suspend operator fun invoke(sightingId: String): WeatherSnapshot? =
            weatherSnapshotDao.getBySightingId(sightingId)?.toModel()
    }
