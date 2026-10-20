package com.wingmark.core.map

import android.content.Context
import com.yandex.mapkit.MapKitFactory
import java.util.concurrent.atomic.AtomicBoolean

/** One-time MapKit SDK init (API key from app BuildConfig / local.properties). */
object MapKitBootstrap {
    private val initialized = AtomicBoolean(false)

    @Volatile
    var isConfigured: Boolean = false
        private set

    fun ensureInitialized(
        context: Context,
        apiKey: String,
    ) {
        if (apiKey.isBlank()) {
            isConfigured = false
            return
        }
        isConfigured = true
        if (initialized.get()) return
        synchronized(this) {
            if (initialized.compareAndSet(false, true)) {
                MapKitFactory.setApiKey(apiKey)
                MapKitFactory.setLocale("ru_RU")
                MapKitFactory.initialize(context.applicationContext)
            }
        }
    }
}
