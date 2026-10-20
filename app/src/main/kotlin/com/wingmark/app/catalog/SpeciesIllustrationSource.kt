package com.wingmark.app.catalog

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves a direct image URL for a species (Wikipedia summary thumbnail, then Wikimedia FilePath).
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
            fetchWikipediaSummaryThumbnail(name)?.let { return it }
            return SpeciesImageResolver.wikimediaFallbackUrlForSpecies(name)
        }

        internal fun fetchWikipediaSummaryThumbnail(scientificName: String): String? {
            val title = scientificName.trim().replace(' ', '_')
            val encoded =
                URLEncoder.encode(title, StandardCharsets.UTF_8)
                    .replace("+", "%20")
            val url = "https://en.wikipedia.org/api/rest_v1/page/summary/$encoded"
            val request =
                Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .build()
            return try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return null
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) return null
                    parseSummaryThumbnail(body)
                }
            } catch (_: Exception) {
                null
            }
        }

        companion object {
            const val USER_AGENT =
                "Wingmark/1.0 (Android; species illustrations; contact: local-dev)"

            internal fun parseSummaryThumbnail(json: String): String? {
                val thumbnail =
                    JSONObject(json)
                        .optJSONObject("thumbnail")
                        ?.optString("source")
                        ?.trim()
                        .orEmpty()
                return thumbnail.takeIf { it.startsWith("http") }
            }
        }
    }
