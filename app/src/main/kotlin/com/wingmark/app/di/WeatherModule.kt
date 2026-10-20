package com.wingmark.app.di

import com.wingmark.app.weather.WeatherBackfillScheduler
import com.wingmark.app.weather.WorkManagerWeatherBackfillScheduler
import com.wingmark.core.weather.OpenMeteoClient
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
abstract class WeatherModule {
    @Binds
    @Singleton
    abstract fun bindWeatherBackfillScheduler(
        impl: WorkManagerWeatherBackfillScheduler,
    ): WeatherBackfillScheduler

    companion object {
        @Provides
        @Singleton
        fun provideOpenMeteoClient(okHttpClient: OkHttpClient): OpenMeteoClient =
            OpenMeteoClient(okHttpClient = okHttpClient)
    }
}
