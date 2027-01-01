package com.wingmark.app.di

import com.wingmark.app.data.repository.DefaultCatalogPackRepository
import com.wingmark.app.data.repository.DefaultSightingPhotoRepository
import com.wingmark.app.data.repository.DefaultSightingRepository
import com.wingmark.app.data.repository.DefaultSpeciesRepository
import com.wingmark.app.domain.repository.CatalogPackRepository
import com.wingmark.app.domain.repository.SightingPhotoRepository
import com.wingmark.app.domain.repository.SightingRepository
import com.wingmark.app.domain.repository.SpeciesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindSightingRepository(impl: DefaultSightingRepository): SightingRepository

    @Binds
    @Singleton
    abstract fun bindSightingPhotoRepository(impl: DefaultSightingPhotoRepository): SightingPhotoRepository

    @Binds
    @Singleton
    abstract fun bindSpeciesRepository(impl: DefaultSpeciesRepository): SpeciesRepository

    @Binds
    @Singleton
    abstract fun bindCatalogPackRepository(impl: DefaultCatalogPackRepository): CatalogPackRepository
}
