package com.wingmark.app.di

import android.content.Context
import com.wingmark.app.location.DefaultDeviceLocationReader
import com.wingmark.app.location.DefaultPlaceNameResolver
import com.wingmark.app.location.DeviceLocationReader
import com.wingmark.app.location.OfflinePlaceIndex
import com.wingmark.app.location.PlaceNameResolver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LocationModule {
    @Provides
    @Singleton
    fun provideDeviceLocationReader(
        impl: DefaultDeviceLocationReader,
    ): DeviceLocationReader = impl

    @Provides
    @Singleton
    fun provideOfflinePlaceIndex(
        @ApplicationContext context: Context,
    ): OfflinePlaceIndex {
        val json =
            context.assets
                .open("geo/ru_places.json")
                .bufferedReader()
                .use { it.readText() }
        return OfflinePlaceIndex.fromJson(json)
    }

    @Provides
    @Singleton
    fun providePlaceNameResolver(
        impl: DefaultPlaceNameResolver,
    ): PlaceNameResolver = impl
}
