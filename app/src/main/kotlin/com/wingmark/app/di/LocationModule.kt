package com.wingmark.app.di

import com.wingmark.app.location.DefaultDeviceLocationReader
import com.wingmark.app.location.DeviceLocationReader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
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
}
