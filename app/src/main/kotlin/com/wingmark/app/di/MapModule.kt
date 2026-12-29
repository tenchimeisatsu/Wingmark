package com.wingmark.app.di

import android.content.Context
import com.wingmark.app.BuildConfig
import com.wingmark.core.map.MapProvider
import com.wingmark.core.map.OsmBootstrap
import com.wingmark.core.map.OsmMapProvider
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
        OsmBootstrap.ensureInitialized(
            context = context,
            userAgent = "Wingmark/${BuildConfig.VERSION_NAME} (Android; https://github.com/tenchimeisatsu/Wingmark)",
        )
        return OsmMapProvider()
    }
}
