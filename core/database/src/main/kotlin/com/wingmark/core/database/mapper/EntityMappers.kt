package com.wingmark.core.database.mapper

import com.wingmark.core.database.entity.SightingEntity
import com.wingmark.core.database.entity.SightingPhotoEntity
import com.wingmark.core.database.entity.SpeciesEntity
import com.wingmark.core.database.entity.WeatherSnapshotEntity
import com.wingmark.core.database.model.LifeListRow
import com.wingmark.core.model.LifeListEntry
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SightingPhoto
import com.wingmark.core.model.Species
import com.wingmark.core.model.WeatherSnapshot

fun SpeciesEntity.toModel(): Species =
    Species(
        id = id,
        scientificName = scientificName,
        commonNameRu = commonNameRu,
        ebirdCode = ebirdCode,
        familyRu = familyRu,
        orderName = orderName,
        breedingStatus = breedingStatus,
        descriptionShort = descriptionShort,
        thumbnailAsset = thumbnailAsset,
    )

fun LifeListRow.toLifeListEntry(): LifeListEntry =
    LifeListEntry(
        species = species.toModel(),
        sightingCount = sightingCount,
        lastSeen = lastSeen,
    )

fun Species.toEntity(): SpeciesEntity =
    SpeciesEntity(
        id = id,
        scientificName = scientificName,
        commonNameRu = commonNameRu,
        ebirdCode = ebirdCode,
        familyRu = familyRu,
        orderName = orderName,
        breedingStatus = breedingStatus,
        descriptionShort = descriptionShort,
        thumbnailAsset = thumbnailAsset,
    )

fun SightingEntity.toModel(): Sighting =
    Sighting(
        id = id,
        speciesId = speciesId,
        observedAtEpoch = observedAtEpoch,
        latitude = latitude,
        longitude = longitude,
        placeLabel = placeLabel,
        note = note,
        audioFilePath = audioFilePath,
        idConfidence = idConfidence,
        idSource = idSource,
        syncStatus = syncStatus,
    )

fun Sighting.toEntity(): SightingEntity =
    SightingEntity(
        id = id,
        speciesId = speciesId,
        observedAtEpoch = observedAtEpoch,
        latitude = latitude,
        longitude = longitude,
        placeLabel = placeLabel,
        note = note,
        audioFilePath = audioFilePath,
        idConfidence = idConfidence,
        idSource = idSource,
        syncStatus = syncStatus,
    )

fun WeatherSnapshotEntity.toModel(): WeatherSnapshot =
    WeatherSnapshot(
        sightingId = sightingId,
        tempC = tempC,
        cloudCoverPct = cloudCoverPct,
        windMs = windMs,
        rawJson = rawJson,
    )

fun WeatherSnapshot.toEntity(): WeatherSnapshotEntity =
    WeatherSnapshotEntity(
        sightingId = sightingId,
        tempC = tempC,
        cloudCoverPct = cloudCoverPct,
        windMs = windMs,
        rawJson = rawJson,
    )

fun SightingPhotoEntity.toModel(): SightingPhoto =
    SightingPhoto(
        id = id,
        sightingId = sightingId,
        filePath = filePath,
        createdAtEpoch = createdAtEpoch,
        sortOrder = sortOrder,
    )

fun SightingPhoto.toEntity(): SightingPhotoEntity =
    SightingPhotoEntity(
        id = id,
        sightingId = sightingId,
        filePath = filePath,
        createdAtEpoch = createdAtEpoch,
        sortOrder = sortOrder,
    )
