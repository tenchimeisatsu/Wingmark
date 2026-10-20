package com.wingmark.app.di

import com.wingmark.app.catalog.SpeciesIllustrationDiskCache
import com.wingmark.app.catalog.SpeciesImageResolver
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SpeciesImageResolverEntryPoint {
    fun speciesImageResolver(): SpeciesImageResolver

    fun speciesIllustrationDiskCache(): SpeciesIllustrationDiskCache
}
