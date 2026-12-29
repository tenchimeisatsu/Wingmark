package com.wingmark.app.domain.usecase

import com.wingmark.core.birdnet.BirdIdEngine
import com.wingmark.core.birdnet.BirdIdResult
import com.wingmark.core.birdnet.GeoHint
import java.io.File
import javax.inject.Inject

class IdentifyBySoundUseCase
    @Inject
    constructor(
        private val birdIdEngine: BirdIdEngine,
    ) {
        suspend operator fun invoke(
            audioFile: File,
            geoHint: GeoHint? = null,
        ): BirdIdResult = birdIdEngine.identify(audioFile, geoHint)
    }
