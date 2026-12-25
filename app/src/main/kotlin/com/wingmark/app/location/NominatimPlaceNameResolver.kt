package com.wingmark.app.location

import com.wingmark.core.birdnet.NetworkStatusProvider
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

@Singleton
class DefaultPlaceNameResolver
    @Inject
    constructor(
        private val offlinePlaceIndex: OfflinePlaceIndex,
        private val okHttpClient: OkHttpClient,
        private val networkStatus: NetworkStatusProvider,
    ) : PlaceNameResolver {
        override suspend fun resolve(
            latitude: Double,
            longitude: Double,
        ): String {
            val offline = offlinePlaceIndex.labelFor(latitude, longitude)
            if (!networkStatus.isOnline()) {
                return offline ?: formatCoordinates(latitude, longitude)
            }
            val online = reverseNominatim(latitude, longitude)
            return online ?: offline ?: formatCoordinates(latitude, longitude)
        }

        private suspend fun reverseNominatim(
            latitude: Double,
            longitude: Double,
        ): String? =
            withContext(Dispatchers.IO) {
                try {
                    val url =
                        "https://nominatim.openstreetmap.org/reverse"
                            .toHttpUrl()
                            .newBuilder()
                            .addQueryParameter("lat", latitude.toString())
                            .addQueryParameter("lon", longitude.toString())
                            .addQueryParameter("format", "jsonv2")
                            .addQueryParameter("accept-language", "ru")
                            .addQueryParameter("zoom", "14")
                            .build()
                    val request =
                        Request
                            .Builder()
                            .url(url)
                            .header("User-Agent", USER_AGENT)
                            .header("Accept", "application/json")
                            .build()
                    okHttpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use null
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) return@use null
                        parseNominatimLabel(body)
                    }
                } catch (_: Exception) {
                    null
                }
            }

        companion object {
            const val USER_AGENT = "Wingmark/1.0 (personal birdwatching; Android)"

            internal fun parseNominatimLabel(body: String): String? {
                val root = JSONObject(body)
                val address = root.optJSONObject("address")
                val locality =
                    listOf(
                        "city",
                        "town",
                        "village",
                        "hamlet",
                        "municipality",
                        "county",
                        "state",
                    ).firstNotNullOfOrNull { key ->
                        address?.optString(key)?.takeIf { it.isNotBlank() }
                    }
                val name = root.optString("name").takeIf { it.isNotBlank() }
                return when {
                    locality != null && name != null && name != locality -> "$locality, $name"
                    locality != null -> locality
                    name != null -> name
                    else ->
                        root.optString("display_name")
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString(", ")
                            .takeIf { it.isNotBlank() }
                }
            }

            fun formatCoordinates(
                latitude: Double,
                longitude: Double,
            ): String = "%.5f, %.5f".format(Locale.US, latitude, longitude)
        }
    }
