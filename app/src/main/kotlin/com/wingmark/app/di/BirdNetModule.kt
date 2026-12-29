package com.wingmark.app.di

import com.wingmark.app.BuildConfig
import com.wingmark.app.birdnet.AndroidLabelMappingLogger
import com.wingmark.app.birdnet.RoomCatalogSpeciesIndexSource
import com.wingmark.app.network.AndroidNetworkStatusProvider
import com.wingmark.core.birdnet.BirdIdEngine
import com.wingmark.core.birdnet.CatalogSpeciesIndexSource
import com.wingmark.core.birdnet.DefaultBirdIdEngine
import com.wingmark.core.birdnet.HttpSoundIdClient
import com.wingmark.core.birdnet.LabelMappingLogger
import com.wingmark.core.birdnet.NetworkStatusProvider
import com.wingmark.core.birdnet.SoundIdClient
import com.wingmark.core.birdnet.SpeciesLabelMapper
import com.wingmark.core.birdnet.WildEchoSoundIdClient
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BirdNetModule {
    @Binds
    @Singleton
    abstract fun bindNetworkStatusProvider(impl: AndroidNetworkStatusProvider): NetworkStatusProvider

    @Binds
    @Singleton
    abstract fun bindCatalogSpeciesIndexSource(
        impl: RoomCatalogSpeciesIndexSource,
    ): CatalogSpeciesIndexSource

    @Binds
    @Singleton
    abstract fun bindLabelMappingLogger(impl: AndroidLabelMappingLogger): LabelMappingLogger

    companion object {
        @Provides
        @Singleton
        fun provideSoundIdClient(okHttpClient: OkHttpClient): SoundIdClient {
            val baseUrl = BuildConfig.SOUND_ID_API_BASE_URL.trim()
            return if (baseUrl.isEmpty()) {
                WildEchoSoundIdClient(okHttpClient = okHttpClient)
            } else {
                HttpSoundIdClient(
                    okHttpClient = okHttpClient,
                    baseUrl = baseUrl,
                )
            }
        }

        @Provides
        @Singleton
        fun provideSpeciesLabelMapper(logger: LabelMappingLogger): SpeciesLabelMapper =
            SpeciesLabelMapper(logger)

        @Provides
        @Singleton
        fun provideBirdIdEngine(
            soundIdClient: SoundIdClient,
            networkStatus: NetworkStatusProvider,
            labelMapper: SpeciesLabelMapper,
            catalogIndexSource: CatalogSpeciesIndexSource,
        ): BirdIdEngine =
            DefaultBirdIdEngine(
                soundIdClient = soundIdClient,
                networkStatus = networkStatus,
                labelMapper = labelMapper,
                catalogIndexSource = catalogIndexSource,
            )
    }
}
