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

        fun fetchGallery(
            scientificName: String,
            limit: Int = 5,
        ): List<SpeciesPhoto> {
            val name = scientificName.trim()
            if (name.isEmpty()) return emptyList()
            val photos = LinkedHashMap<String, SpeciesPhoto>()
            fetchINaturalistGallery(name, limit).forEach { photo ->
                photos.putIfAbsent(photo.url, photo)
            }
            if (photos.size < limit) {
                fetchWikimediaGallery(name, limit).forEach { photo ->
                    photos.putIfAbsent(photo.url, photo)
                }
            }
            if (photos.isEmpty()) {
                resolveRemoteImageUrl(name)?.let { url ->
                    photos[url] =
                        SpeciesPhoto(
                            url = url,
                            author = "",
                            license = "",
                            sourceName = "Wikipedia / Wikimedia",
                        )
                }
            }
            return photos.values.take(limit)
        }

        fun fetchWikiExtract(scientificName: String): SpeciesWikiExtract? {
            val name = scientificName.trim()
            if (name.isEmpty()) return null
            parseWikiExtract(fetchWikipediaSummaryJson(name, "ru"), "ru")?.let { return it }
            return parseWikiExtract(fetchWikipediaSummaryJson(name, "en"), "en")
        }

        internal fun fetchWikipediaSummaryImage(
            scientificName: String,
            lang: String,
        ): String? = fetchWikipediaSummaryJson(scientificName, lang)?.let { parseSummaryImage(it) }

        internal fun fetchINaturalistPhoto(scientificName: String): String? {
            val encoded = URLEncoder.encode(scientificName.trim(), StandardCharsets.UTF_8)
            val url = "https://api.inaturalist.org/v1/taxa?q=$encoded&rank=species&per_page=1"
            val json = getJson(url) ?: return null
            return parseINaturalistPhoto(json)
        }

        internal fun fetchINaturalistGallery(
            scientificName: String,
            limit: Int,
        ): List<SpeciesPhoto> {
            val encoded = URLEncoder.encode(scientificName.trim(), StandardCharsets.UTF_8)
            val searchJson =
                getJson("https://api.inaturalist.org/v1/taxa?q=$encoded&rank=species&per_page=1")
                    ?: return emptyList()
            val taxonId = parseINaturalistTaxonId(searchJson) ?: return emptyList()
            val taxonJson = getJson("https://api.inaturalist.org/v1/taxa/$taxonId") ?: return emptyList()
            val fromTaxon = parseINaturalistTaxonPhotos(taxonJson, limit)
            if (fromTaxon.isNotEmpty()) return fromTaxon
            val observationsJson =
                getJson(
                    "https://api.inaturalist.org/v1/observations" +
                        "?taxon_id=$taxonId&photos=true&quality_grade=research" +
                        "&per_page=$limit&order=desc&order_by=votes",
                ) ?: return emptyList()
            return parseINaturalistObservationPhotos(observationsJson, limit)
        }

        internal fun fetchWikimediaGallery(
            scientificName: String,
            limit: Int,
        ): List<SpeciesPhoto> {
            val query = URLEncoder.encode(scientificName.trim(), StandardCharsets.UTF_8)
            val url =
                "https://commons.wikimedia.org/w/api.php?action=query&format=json" +
                    "&generator=search&gsrsearch=$query&gsrnamespace=6&gsrlimit=$limit" +
                    "&prop=imageinfo&iiprop=url|user|extmetadata&iiurlwidth=1280"
            val json = getJson(url) ?: return emptyList()
            return parseWikimediaGallery(json, limit)
        }

        private fun fetchWikipediaSummaryJson(
            scientificName: String,
            lang: String,
        ): String? {
            val title = scientificName.trim().replace(' ', '_')
            val encoded = URLEncoder.encode(title, StandardCharsets.UTF_8).replace("+", "%20")
            val url = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encoded"
            return getJson(url)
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

            internal fun parseWikiExtract(
                json: String?,
                language: String,
            ): SpeciesWikiExtract? {
                if (json.isNullOrBlank()) return null
                val root = JSONObject(json)
                val extract = root.optString("extract").trim()
                if (extract.isEmpty()) return null
                val title = root.optString("title").ifBlank { root.optString("displaytitle") }
                val pageUrl =
                    root.optJSONObject("content_urls")
                        ?.optJSONObject("desktop")
                        ?.optString("page")
                        ?.trim()
                        .orEmpty()
                        .ifBlank {
                            val slug = title.replace(' ', '_')
                            "https://$language.wikipedia.org/wiki/$slug"
                        }
                return SpeciesWikiExtract(
                    text = extract,
                    sourceTitle = title.ifBlank { "Wikipedia" },
                    sourceUrl = pageUrl,
                    language = language,
                )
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

            internal fun parseINaturalistTaxonId(json: String): Int? {
                val results = JSONObject(json).optJSONArray("results") ?: return null
                if (results.length() == 0) return null
                val id = results.getJSONObject(0).optInt("id", 0)
                return id.takeIf { it > 0 }
            }

            internal fun parseINaturalistTaxonPhotos(
                json: String,
                limit: Int,
            ): List<SpeciesPhoto> {
                val root = JSONObject(json)
                val results = root.optJSONArray("results")
                val taxon =
                    when {
                        results != null && results.length() > 0 -> results.getJSONObject(0)
                        root.has("taxon_photos") || root.has("id") -> root
                        else -> return emptyList()
                    }
                val photos = taxon.optJSONArray("taxon_photos") ?: return emptyList()
                val out = ArrayList<SpeciesPhoto>()
                for (index in 0 until photos.length()) {
                    if (out.size >= limit) break
                    val photo = photos.getJSONObject(index).optJSONObject("photo") ?: continue
                    speciesPhotoFromINaturalist(photo)?.let { out.add(it) }
                }
                return out
            }

            internal fun parseINaturalistObservationPhotos(
                json: String,
                limit: Int,
            ): List<SpeciesPhoto> {
                val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
                val out = ArrayList<SpeciesPhoto>()
                val seen = HashSet<String>()
                for (index in 0 until results.length()) {
                    if (out.size >= limit) break
                    val photos = results.getJSONObject(index).optJSONArray("photos") ?: continue
                    if (photos.length() == 0) continue
                    val photo = photos.getJSONObject(0)
                    val parsed = speciesPhotoFromINaturalist(photo) ?: continue
                    if (seen.add(parsed.url)) out.add(parsed)
                }
                return out
            }

            internal fun parseWikimediaGallery(
                json: String,
                limit: Int,
            ): List<SpeciesPhoto> {
                val pages = JSONObject(json).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
                val out = ArrayList<SpeciesPhoto>()
                val keys = pages.keys()
                while (keys.hasNext() && out.size < limit) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val thumb = info.optString("thumburl").trim()
                    val full = info.optString("url").trim()
                    val imageUrl = thumb.takeIf { it.startsWith("http") } ?: full.takeIf { it.startsWith("http") }
                    if (imageUrl == null) continue
                    val meta = info.optJSONObject("extmetadata")
                    val artist =
                        stripHtml(meta?.optJSONObject("Artist")?.optString("value").orEmpty())
                            .ifBlank { info.optString("user") }
                    val license =
                        meta?.optJSONObject("LicenseShortName")?.optString("value")?.trim().orEmpty()
                    val pageTitle = page.optString("title").removePrefix("File:")
                    out.add(
                        SpeciesPhoto(
                            url = imageUrl,
                            author = artist,
                            license = license,
                            sourceName = "Wikimedia Commons",
                            sourceUrl =
                                if (pageTitle.isNotBlank()) {
                                    "https://commons.wikimedia.org/wiki/File:${pageTitle.replace(' ', '_')}"
                                } else {
                                    null
                                },
                        ),
                    )
                }
                return out
            }

            private fun speciesPhotoFromINaturalist(photo: JSONObject): SpeciesPhoto? {
                val large = photo.optString("large_url").trim()
                val medium = photo.optString("medium_url").trim()
                val url =
                    large.takeIf { it.startsWith("http") }
                        ?: medium.takeIf { it.startsWith("http") }
                        ?: return null
                val attribution = photo.optString("attribution").trim()
                val license = photo.optString("license_code").trim()
                return SpeciesPhoto(
                    url = url,
                    author = attribution.ifBlank { "iNaturalist" },
                    license = license,
                    sourceName = "iNaturalist",
                    sourceUrl = photo.optString("attribution_url").takeIf { it.startsWith("http") },
                )
            }

            private fun stripHtml(value: String): String =
                value.replace(Regex("<[^>]*>"), " ").replace("&nbsp;", " ").replace(Regex("\\s+"), " ").trim()
        }
    }
