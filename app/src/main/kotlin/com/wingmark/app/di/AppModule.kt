package com.wingmark.app.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** App-level bindings; database wiring lives in `:core:database`. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule
