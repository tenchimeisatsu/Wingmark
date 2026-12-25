package com.wingmark.core.map

import android.content.Context
import org.osmdroid.config.Configuration
import java.io.File

/** Однократная настройка osmdroid: User-Agent и каталоги кэша. Ключ API не нужен. */
object OsmBootstrap {
    @Volatile
    private var configured = false

    fun ensureInitialized(
        context: Context,
        userAgent: String,
    ) {
        if (configured) return
        synchronized(this) {
            if (configured) return
            val app = context.applicationContext
            val config = Configuration.getInstance()
            config.load(app, app.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
            config.userAgentValue = userAgent
            config.osmdroidBasePath = File(app.cacheDir, "osmdroid")
            config.osmdroidTileCache = File(config.osmdroidBasePath, "tiles")
            configured = true
        }
    }
}
