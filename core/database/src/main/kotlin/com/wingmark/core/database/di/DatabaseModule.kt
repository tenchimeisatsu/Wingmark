package com.wingmark.core.database.di

import android.content.Context
import androidx.room.Room
import com.wingmark.core.database.WingmarkDatabase
import com.wingmark.core.database.dao.SightingDao
import com.wingmark.core.database.dao.SightingPhotoDao
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesTraitDao
import com.wingmark.core.database.dao.WeatherSnapshotDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideWingmarkDatabase(
        @ApplicationContext context: Context,
    ): WingmarkDatabase =
        Room.databaseBuilder(
            context,
            WingmarkDatabase::class.java,
            WingmarkDatabase.DB_NAME,
        ).build()

    @Provides
    fun provideSpeciesDao(database: WingmarkDatabase): SpeciesDao = database.speciesDao()

    @Provides
    fun provideSpeciesTraitDao(database: WingmarkDatabase): SpeciesTraitDao = database.speciesTraitDao()

    @Provides
    fun provideSightingDao(database: WingmarkDatabase): SightingDao = database.sightingDao()

    @Provides
    fun provideSightingPhotoDao(database: WingmarkDatabase): SightingPhotoDao =
        database.sightingPhotoDao()

    @Provides
    fun provideWeatherSnapshotDao(database: WingmarkDatabase): WeatherSnapshotDao =
        database.weatherSnapshotDao()
}
