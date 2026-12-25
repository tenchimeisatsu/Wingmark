package com.wingmark.app.catalog

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Бесплатные источники фото: краткое описание Wikipedia, открытые данные iNaturalist, затем Wikimedia FilePath.
 */
@Singleton
class SpeciesIllustrationSource
    @Inject
    constructor(
        private val okHttpClient: OkHttpClient,
    ) {
        fun resolveRemoteImageUrl(scientificName: String): String? {
            val name = scientificName.trim()
            if (name.isEmpty()) return null
            fetchWikipediaSummaryImage(name, "en")?.let { return it }
            fetchWikipediaSummaryImage(name, "ru")?.let { return it }
            fetchINaturalistPhoto(name)?.let { return it }
            return SpeciesImageResolver.wikimediaFallbackUrlForSpecies(name)
        }

        internal fun fetchWikipediaSummaryImage(
            scientificName: String,
            lang: String,
        ): String? {
            val title = scientificName.trim().replace(' ', '_')
            val encoded = URLEncoder.encode(title, StandardCharsets.UTF_8).replace("+", "%20")
            val url = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encoded"
            return getJson(url)?.let { parseSummaryImage(it) }
        }

        internal fun fetchINaturalistPhoto(scientificName: String): String? {
            val encoded = URLEncoder.encode(scientificName.trim(), StandardCharsets.UTF_8)
            val url = "https://api.inaturalist.org/v1/taxa?q=$encoded&rank=species&per_page=1"
            val json = getJson(url) ?: return null
            return parseINaturalistPhoto(json)
        }

        private fun getJson(url: String): String? {
            val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            return try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return null
                    response.body?.string()?.takeIf { it.isNotBlank() }
                }
            } catch (_: Exception) {
                null
            }
        }

        companion object {
            const val USER_AGENT =
                "Wingmark/1.0 (Android; species illustrations; https://github.com/tenchimeisatsu/Wingmark)"

            internal fun parseSummaryThumbnail(json: String): String? = parseSummaryImage(json)

            internal fun parseSummaryImage(json: String): String? {
                val root = JSONObject(json)
                val original = root.optJSONObject("originalimage")?.optString("source")?.trim().orEmpty()
                if (original.startsWith("http")) return original
                val thumbnail = root.optJSONObject("thumbnail")?.optString("source")?.trim().orEmpty()
                return thumbnail.takeIf { it.startsWith("http") }
            }

            internal fun parseINaturalistPhoto(json: String): String? {
                val results = JSONObject(json).optJSONArray("results") ?: return null
                if (results.length() == 0) return null
                val photo = results.getJSONObject(0).optJSONObject("default_photo") ?: return null
                val medium = photo.optString("medium_url").trim()
                if (medium.startsWith("http")) return medium
                val square = photo.optString("square_url").trim()
                return square.takeIf { it.startsWith("http") }
            }
        }
    }
