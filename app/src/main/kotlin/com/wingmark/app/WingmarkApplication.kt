package com.wingmark.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.wingmark.app.catalog.CatalogImporter
import com.wingmark.app.weather.WeatherBackfillScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class WingmarkApplication :
    Application(),
    Configuration.Provider,
    ImageLoaderFactory {
    @Inject
    lateinit var catalogImporter: CatalogImporter

    @Inject
    lateinit var weatherBackfillScheduler: WeatherBackfillScheduler

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var imageLoader: ImageLoader

    override fun newImageLoader(): ImageLoader = imageLoader

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() =
            Configuration
                .Builder()
                .setWorkerFactory(workerFactory)
                .build()

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            runCatching { catalogImporter.importIfNeeded() }
                .onFailure { error ->
                    android.util.Log.e("WingmarkApplication", "Не удалось открыть справочник", error)
                }
        }
        weatherBackfillScheduler.enqueuePendingBackfill()
    }
}
