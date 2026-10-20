package com.wingmark.app.di

import com.wingmark.core.backup.WingmarkBackupExporter
import com.wingmark.core.backup.WingmarkBackupImporter
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BackupModule {
    @Provides
    @Singleton
    fun provideWingmarkBackupExporter(): WingmarkBackupExporter = WingmarkBackupExporter()

    @Provides
    @Singleton
    fun provideWingmarkBackupImporter(): WingmarkBackupImporter = WingmarkBackupImporter()
}
