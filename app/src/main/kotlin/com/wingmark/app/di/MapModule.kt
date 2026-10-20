package com.wingmark.app.di

import android.content.Context
import com.wingmark.app.BuildConfig
import com.wingmark.core.map.MapKitBootstrap
import com.wingmark.core.map.MapProvider
import com.wingmark.core.map.NoOpMapProvider
import com.wingmark.core.map.YandexMapKitMapProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MapModule {
    @Provides
    @Singleton
    fun provideMapProvider(
        @ApplicationContext context: Context,
    ): MapProvider {
        val apiKey = BuildConfig.YANDEX_MAPKIT_API_KEY
        return if (apiKey.isNotBlank()) {
            MapKitBootstrap.ensureInitialized(context, apiKey)
            YandexMapKitMapProvider()
        } else {
            NoOpMapProvider()
        }
    }
}
