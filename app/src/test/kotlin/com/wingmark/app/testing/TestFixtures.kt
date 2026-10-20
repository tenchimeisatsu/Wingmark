package com.wingmark.app.testing

import com.wingmark.core.model.BreedingStatus
import com.wingmark.core.model.Species

fun sampleSpecies(
    id: String = "sp1",
    commonNameRu: String = "Большая синица",
): Species =
    Species(
        id = id,
        scientificName = "Parus major",
        commonNameRu = commonNameRu,
        ebirdCode = "gretit",
        familyRu = "Синицы",
        orderName = "Passeriformes",
        breedingStatus = BreedingStatus.NESTING,
        descriptionShort = "Описание",
    )
