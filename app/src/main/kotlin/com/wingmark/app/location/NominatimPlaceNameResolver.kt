package com.wingmark.app.location

import android.content.Context
import com.wingmark.core.birdnet.NetworkStatusProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class PlaceSearchHit(
    val label: String,
    val latitude: Double,
    val longitude: Double,
)

@Singleton
class DefaultPlaceNameResolver
    @Inject
    constructor(
        @ApplicationContext context: Context,
        private val offlinePlaceIndex: OfflinePlaceIndex,
        private val okHttpClient: OkHttpClient,
        private val networkStatus: NetworkStatusProvider,
    ) : PlaceNameResolver {
        private val cacheFile = File(context.filesDir, "nominatim_cache.json")
        private val cache = ConcurrentHashMap<String, String>()
        private val rateMutex = Mutex()
        private var lastRequestAtMs = 0L

        init {
            loadCache()
        }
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

        override suspend fun search(query: String): List<PlaceSearchHit> {
            val trimmed = query.trim()
            if (trimmed.length < 2 || !networkStatus.isOnline()) return emptyList()
            val cacheKey = "search:${trimmed.lowercase(Locale.US)}"
            cache[cacheKey]?.let { cached ->
                return parseSearchHits(cached)
            }
            return withContext(Dispatchers.IO) {
                try {
                    awaitRateLimit()
                    val url =
                        NOMINATIM_BASE_URL.plus("/search")
                            .toHttpUrl()
                            .newBuilder()
                            .addQueryParameter("q", trimmed)
                            .addQueryParameter("format", "jsonv2")
                            .addQueryParameter("accept-language", "ru")
                            .addQueryParameter("countrycodes", "ru")
                            .addQueryParameter("addressdetails", "1")
                            .addQueryParameter("limit", "6")
                            .build()
                    val request =
                        Request
                            .Builder()
                            .url(url)
                            .header("User-Agent", USER_AGENT)
                            .header("Accept", "application/json")
                            .build()
                    okHttpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use emptyList()
                        val body = response.body?.string().orEmpty()
                        if (body.isNotBlank()) {
                            cache[cacheKey] = body
                            persistCache()
                        }
                        parseSearchHits(body)
                    }
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }

        private suspend fun reverseNominatim(
            latitude: Double,
            longitude: Double,
        ): String? =
            withContext(Dispatchers.IO) {
                try {
                    val precise = reverseOnce(latitude, longitude, zoom = 18)
                    if (precise != null) return@withContext precise
                    reverseOnce(latitude, longitude, zoom = 16)
                } catch (_: Exception) {
                    null
                }
            }

        private suspend fun reverseOnce(
            latitude: Double,
            longitude: Double,
            zoom: Int,
        ): String? {
            val cacheKey = "reverse:$latitude:$longitude:$zoom"
            cache[cacheKey]?.let { cached ->
                return parseNominatimLabel(cached, latitude, longitude)
            }
            awaitRateLimit()
            val url =
                NOMINATIM_BASE_URL.plus("/reverse")
                    .toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("lat", latitude.toString())
                    .addQueryParameter("lon", longitude.toString())
                    .addQueryParameter("format", "jsonv2")
                    .addQueryParameter("accept-language", "ru")
                    .addQueryParameter("zoom", zoom.toString())
                    .addQueryParameter("addressdetails", "1")
                    .build()
            val request =
                Request
                    .Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()
            return okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                cache[cacheKey] = body
                persistCache()
                parseNominatimLabel(body, latitude, longitude)
            }
        }

        private suspend fun awaitRateLimit() {
            rateMutex.withLock {
                val waitMs = MIN_REQUEST_INTERVAL_MS - (System.currentTimeMillis() - lastRequestAtMs)
                if (waitMs > 0) delay(waitMs)
                lastRequestAtMs = System.currentTimeMillis()
            }
        }

        private fun loadCache() {
            if (!cacheFile.isFile) return
            runCatching {
                val root = JSONObject(cacheFile.readText())
                root.keys().forEach { key ->
                    cache[key] = root.optString(key)
                }
            }
        }

        private fun persistCache() {
            runCatching {
                val root = JSONObject()
                cache.entries.take(200).forEach { (key, value) ->
                    root.put(key, value)
                }
                cacheFile.writeText(root.toString())
            }
        }

        companion object {
            const val NOMINATIM_BASE_URL = "https://nominatim.openstreetmap.org"
            const val USER_AGENT =
                "Wingmark/1.0 (Android; bird journal; https://github.com/tenchimeisatsu/Wingmark)"
            private const val MIN_REQUEST_INTERVAL_MS = 1_100L

            internal fun parseNominatimLabel(
                body: String,
                latitude: Double? = null,
                longitude: Double? = null,
            ): String? {
                val root = JSONObject(body)
                if (latitude != null && longitude != null && !bboxContains(root, latitude, longitude)) {
                    return coarserLabel(root)
                }
                val address = root.optJSONObject("address")
                val locality = localityOf(address)
                val detail = detailOf(root, address, locality)
                return when {
                    locality != null && detail != null && detail != locality -> "$locality, $detail"
                    locality != null -> locality
                    detail != null -> detail
                    else -> coarserLabel(root)
                }
            }

            internal fun parseSearchHits(body: String): List<PlaceSearchHit> {
                val array = JSONArray(body)
                return buildList {
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        val lat = item.optString("lat").toDoubleOrNull() ?: continue
                        val lon = item.optString("lon").toDoubleOrNull() ?: continue
                        val label =
                            parseNominatimLabel(item.toString(), lat, lon)
                                ?: item.optString("display_name").takeIf { it.isNotBlank() }
                                ?: continue
                        add(PlaceSearchHit(label = label, latitude = lat, longitude = lon))
                    }
                }
            }

            private fun localityOf(address: JSONObject?): String? =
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

            private fun detailOf(
                root: JSONObject,
                address: JSONObject?,
                locality: String?,
            ): String? {
                val candidates =
                    listOf(
                        address?.optString("square"),
                        address?.optString("pedestrian"),
                        address?.optString("road"),
                        address?.optString("neighbourhood"),
                        address?.optString("suburb"),
                        address?.optString("city_district"),
                        address?.optString("quarter"),
                        root.optString("name"),
                    )
                return candidates
                    .mapNotNull { it?.trim()?.takeIf { value -> value.isNotBlank() } }
                    .firstOrNull { candidate -> isUsefulPlaceName(candidate, locality) }
            }

            internal fun isUsefulPlaceName(
                name: String,
                locality: String?,
            ): Boolean {
                if (name == locality) return false
                if (name.all { it.isDigit() || it == '-' || it == '/' }) return false
                if (name.matches(Regex("\\d{5,6}"))) return false
                return true
            }

            private fun bboxContains(
                root: JSONObject,
                latitude: Double,
                longitude: Double,
            ): Boolean {
                val box = root.optJSONArray("boundingbox") ?: return true
                if (box.length() < 4) return true
                val south = box.optString(0).toDoubleOrNull() ?: return true
                val north = box.optString(1).toDoubleOrNull() ?: return true
                val west = box.optString(2).toDoubleOrNull() ?: return true
                val east = box.optString(3).toDoubleOrNull() ?: return true
                val pad = 0.01
                return latitude in (south - pad)..(north + pad) &&
                    longitude in (west - pad)..(east + pad)
            }

            private fun coarserLabel(root: JSONObject): String? {
                val address = root.optJSONObject("address")
                val locality = localityOf(address)
                val district =
                    listOf("suburb", "city_district", "borough")
                        .firstNotNullOfOrNull { key ->
                            address?.optString(key)?.takeIf { it.isNotBlank() && it != locality }
                        }
                return when {
                    locality != null && district != null -> "$locality, $district"
                    locality != null -> locality
                    else ->
                        root.optString("display_name")
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() && isUsefulPlaceName(it, null) }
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
