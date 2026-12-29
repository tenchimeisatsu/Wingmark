package com.wingmark.app.catalog

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Фото вида: открытые наблюдения iNaturalist, затем категория Wikimedia Commons.
 * Текст справки Wikipedia к картинкам вида не относится.
 */
@Singleton
class SpeciesIllustrationSource
    @Inject
    constructor(
        private val okHttpClient: OkHttpClient,
    ) {
        private val inaturalistLock = Any()
        private var lastINaturalistRequestAt = 0L

        fun resolveRemoteImageUrl(scientificName: String): String? {
            val name = scientificName.trim()
            if (name.isEmpty()) return null
            return fetchGallery(name, limit = 1).coverPhoto()?.url
        }

        fun fetchGallery(
            scientificName: String,
            limit: Int = 5,
        ): List<SpeciesPhoto> {
            val name = scientificName.trim()
            if (name.isEmpty()) return emptyList()
            val poolLimit = (limit * 2).coerceAtLeast(8)
            val photos = LinkedHashMap<String, SpeciesPhoto>()
            fetchINaturalistGallery(name, poolLimit).forEach { photo ->
                photos.putIfAbsent(photo.url, photo)
            }
            if (photos.values.count { it.isBirdPhoto() } < limit) {
                fetchWikimediaGallery(name, poolLimit).forEach { photo ->
                    photos.putIfAbsent(photo.url, photo)
                }
            }
            return photos.values.filter { it.hasOpenCredit() }.withBirdPhotosFirst().take(limit)
        }

        fun fetchWikiExtract(scientificName: String): SpeciesWikiExtract? {
            val article = fetchReferenceArticle(scientificName) ?: return null
            return SpeciesWikiExtract(
                text = article.lead,
                sourceTitle = article.sourceTitle,
                sourceUrl = article.sourceUrl,
                language = article.language,
            )
        }

        fun fetchReferenceArticle(scientificName: String): SpeciesReferenceArticle? {
            val name = scientificName.trim()
            if (name.isEmpty()) return null
            parseWikiArticle(fetchWikipediaExtractJson(name, "ru"), "ru")?.let { return it }
            parseWikiArticle(fetchWikipediaExtractJson(name, "en"), "en")?.let { return it }
            parseWikiExtract(fetchWikipediaSummaryJson(name, "ru"), "ru")?.toArticle()?.let { return it }
            return parseWikiExtract(fetchWikipediaSummaryJson(name, "en"), "en")?.toArticle()
        }

        internal fun fetchINaturalistGallery(
            scientificName: String,
            limit: Int,
        ): List<SpeciesPhoto> {
            val encoded = URLEncoder.encode(scientificName.trim(), StandardCharsets.UTF_8)
            val perPage = (limit * 3).coerceIn(limit, 30)
            val observationsJson =
                getJson(
                    "https://api.inaturalist.org/v1/observations" +
                        "?taxon_name=$encoded&photos=true&quality_grade=research" +
                        "&photo_license=cc0,cc-by,cc-by-sa" +
                        "&per_page=$perPage&order=desc&order_by=votes",
                ) ?: return emptyList()
            return parseINaturalistObservationPhotos(observationsJson, limit)
        }

        internal fun fetchWikimediaGallery(
            scientificName: String,
            limit: Int,
        ): List<SpeciesPhoto> {
            val photos = LinkedHashMap<String, SpeciesPhoto>()
            for (category in commonsCategoryNames(scientificName)) {
                fetchWikimediaCategory(category, limit).forEach { photo ->
                    photos.putIfAbsent(photo.url, photo)
                }
                if (photos.values.count { it.isBirdPhoto() } >= limit) break
            }
            return photos.values.toList().withBirdPhotosFirst().take(limit)
        }

        private fun fetchWikimediaCategory(
            categoryName: String,
            limit: Int,
        ): List<SpeciesPhoto> {
            val title = URLEncoder.encode("Category:${categoryName.replace(' ', '_')}", StandardCharsets.UTF_8)
            val url =
                "https://commons.wikimedia.org/w/api.php?action=query&format=json" +
                    "&generator=categorymembers&gcmtitle=$title&gcmtype=file&gcmlimit=${limit.coerceAtLeast(8)}" +
                    "&prop=imageinfo|categories&cllimit=20" +
                    "&iiprop=url|size|mime|user|extmetadata&iiurlwidth=1600"
            val json = getJson(url) ?: return emptyList()
            if (json.contains("cirrussearch-too-busy-error")) return emptyList()
            return parseWikimediaGallery(json, limit)
        }

        private fun fetchWikipediaSummaryJson(
            scientificName: String,
            lang: String,
        ): String? {
            val title = scientificName.trim().replace(' ', '_')
            val encoded = URLEncoder.encode(title, StandardCharsets.UTF_8).replace("+", "%20")
            val url = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$encoded"
            getJson(url)?.let { return it }
            val searchTitle = searchWikipediaTitle(scientificName, lang) ?: return null
            val searchEncoded = URLEncoder.encode(searchTitle.replace(' ', '_'), StandardCharsets.UTF_8).replace("+", "%20")
            return getJson("https://$lang.wikipedia.org/api/rest_v1/page/summary/$searchEncoded")
        }

        private fun fetchWikipediaExtractJson(
            scientificName: String,
            lang: String,
        ): String? {
            val title = scientificName.trim()
            queryWikipediaExtract(title, lang)?.let { json ->
                if (parseWikiArticle(json, lang) != null) return json
            }
            val summary = parseWikiExtract(fetchWikipediaSummaryJson(title, lang), lang)
            if (summary != null) {
                queryWikipediaExtract(summary.sourceTitle, lang)?.let { return it }
            }
            val searchTitle = searchWikipediaTitle(title, lang) ?: return null
            return queryWikipediaExtract(searchTitle, lang)
        }

        private fun queryWikipediaExtract(
            title: String,
            lang: String,
        ): String? {
            val encoded = URLEncoder.encode(title.trim(), StandardCharsets.UTF_8)
            val url =
                "https://$lang.wikipedia.org/w/api.php?action=query&format=json&redirects=1" +
                    "&prop=extracts|info&inprop=url&explaintext=1&exsectionformat=wiki&titles=$encoded"
            return getJson(url)
        }

        private fun searchWikipediaTitle(
            scientificName: String,
            lang: String,
        ): String? {
            val encoded = URLEncoder.encode(scientificName.trim(), StandardCharsets.UTF_8)
            val url =
                "https://$lang.wikipedia.org/w/api.php?action=query&format=json&list=search" +
                    "&srlimit=1&srsearch=$encoded"
            val json = getJson(url) ?: return null
            return parseWikipediaSearchTitle(json)
        }

        private fun getJson(url: String): String? {
            if (url.contains("api.inaturalist.org")) {
                waitForINaturalistSlot()
            }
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

        private fun waitForINaturalistSlot() {
            synchronized(inaturalistLock) {
                val waitMs = INATURALIST_MIN_INTERVAL_MS - (System.currentTimeMillis() - lastINaturalistRequestAt)
                if (waitMs > 0) {
                    try {
                        Thread.sleep(waitMs)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                    }
                }
                lastINaturalistRequestAt = System.currentTimeMillis()
            }
        }

        companion object {
            const val USER_AGENT =
                "Wingmark/1.0 (Android; species illustrations; https://github.com/tenchimeisatsu/Wingmark; Wikimedia/iNaturalist)"
            private const val INATURALIST_MIN_INTERVAL_MS = 1_100L
            internal const val INATURALIST_MIN_LONG_SIDE = 1280
            internal const val COMMONS_MIN_LONG_SIDE = 1600

            internal fun commonsCategoryNames(scientificName: String): List<String> {
                val name = scientificName.trim()
                if (name.isEmpty()) return emptyList()
                val synonym =
                    when (name.lowercase()) {
                        "leucogeranus leucogeranus" -> "Grus leucogeranus"
                        "ketupa blakistoni" -> "Bubo blakistoni"
                        else -> null
                    }
                return listOfNotNull(name, synonym).distinct()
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

            internal fun parseWikipediaSearchTitle(json: String): String? {
                val search = JSONObject(json).optJSONObject("query")?.optJSONArray("search") ?: return null
                if (search.length() == 0) return null
                return search.getJSONObject(0).optString("title").trim().takeIf { it.isNotEmpty() }
            }

            internal fun parseWikiArticle(
                json: String?,
                language: String,
            ): SpeciesReferenceArticle? {
                if (json.isNullOrBlank()) return null
                val pages = JSONObject(json).optJSONObject("query")?.optJSONObject("pages") ?: return null
                val keys = pages.keys()
                var page: JSONObject? = null
                while (keys.hasNext()) {
                    val candidate = pages.optJSONObject(keys.next()) ?: continue
                    if (candidate.optInt("pageid", 0) > 0 || candidate.has("extract")) {
                        page = candidate
                        break
                    }
                }
                val extract = page?.optString("extract")?.trim().orEmpty()
                if (extract.isEmpty()) return null
                val title = page?.optString("title").orEmpty().ifBlank { "Wikipedia" }
                val pageUrl =
                    page?.optString("fullurl")?.trim().orEmpty().ifBlank {
                        "https://$language.wikipedia.org/wiki/${title.replace(' ', '_')}"
                    }
                val parsed = splitWikiSections(extract)
                return SpeciesReferenceArticle(
                    lead = parsed.first,
                    sections = parsed.second,
                    sourceTitle = title,
                    sourceUrl = pageUrl,
                    language = language,
                )
            }

            internal fun splitWikiSections(extract: String): Pair<String, List<SpeciesWikiSection>> {
                val heading = Regex("^==+\\s*(.+?)\\s*==+\\s*$")
                val lead = StringBuilder()
                val sections = ArrayList<SpeciesWikiSection>()
                var currentTitle: String? = null
                val currentBody = StringBuilder()
                extract.lineSequence().forEach { raw ->
                    val line = raw.trimEnd()
                    val match = heading.matchEntire(line.trim())
                    if (match != null) {
                        if (currentTitle != null) {
                            val body = currentBody.toString().trim()
                            if (body.isNotEmpty() && isUsefulWikiSection(currentTitle!!)) {
                                sections.add(SpeciesWikiSection(currentTitle!!, body.take(2200)))
                            }
                        }
                        currentTitle = match.groupValues[1].trim()
                        currentBody.clear()
                    } else if (currentTitle == null) {
                        if (line.isNotBlank()) {
                            if (lead.isNotEmpty()) lead.append('\n')
                            lead.append(line.trim())
                        }
                    } else if (line.isNotBlank()) {
                        if (currentBody.isNotEmpty()) currentBody.append('\n')
                        currentBody.append(line.trim())
                    }
                }
                if (currentTitle != null) {
                    val body = currentBody.toString().trim()
                    if (body.isNotEmpty() && isUsefulWikiSection(currentTitle!!)) {
                        sections.add(SpeciesWikiSection(currentTitle!!, body.take(2200)))
                    }
                }
                return lead.toString().trim() to sections.take(12)
            }

            private fun isUsefulWikiSection(title: String): Boolean {
                val key = title.lowercase()
                val skip =
                    listOf(
                        "литератур",
                        "ссылк",
                        "примечан",
                        "источник",
                        "см. также",
                        "see also",
                        "references",
                        "notes",
                        "external",
                        "bibliography",
                        "галере",
                        "gallery",
                    )
                return skip.none { key.contains(it) }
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
                return out.withBirdPhotosFirst()
            }

            internal fun parseINaturalistObservationPhotos(
                json: String,
                limit: Int,
            ): List<SpeciesPhoto> {
                val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
                val out = ArrayList<SpeciesPhoto>()
                val seen = HashSet<String>()
                for (index in 0 until results.length()) {
                    val photos = results.getJSONObject(index).optJSONArray("photos") ?: continue
                    if (photos.length() == 0) continue
                    val photo = photos.getJSONObject(0)
                    val parsed = speciesPhotoFromINaturalist(photo) ?: continue
                    val labeled =
                        if (EggPhotoHint.observationLooksLikeEgg(results.getJSONObject(index))) {
                            parsed.copy(label = parsed.label.ifBlank { "egg" })
                        } else {
                            parsed
                        }
                    if (seen.add(labeled.url)) out.add(labeled)
                }
                return out.withBirdPhotosFirst().take(limit)
            }

            internal fun parseWikimediaGallery(
                json: String,
                limit: Int,
            ): List<SpeciesPhoto> {
                val pages = JSONObject(json).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
                val out = ArrayList<SpeciesPhoto>()
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = info.optString("mime").trim().lowercase()
                    if (mime.contains("svg") || mime.contains("tiff") || mime == "image/gif") continue
                    val imageUrl = commonsDisplayUrl(info) ?: continue
                    val meta = info.optJSONObject("extmetadata")
                    val artist =
                        stripHtml(meta?.optJSONObject("Artist")?.optString("value").orEmpty())
                            .ifBlank { info.optString("user") }
                    val license =
                        meta?.optJSONObject("LicenseShortName")?.optString("value")?.trim().orEmpty()
                    val pageTitle = page.optString("title").removePrefix("File:")
                    val categories = wikimediaCategoryText(page)
                    val photo =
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
                            label = listOf(pageTitle, categories).filter { it.isNotBlank() }.joinToString(" "),
                        )
                    if (photo.hasOpenCredit() && !isUnsuitableCommonsSubject(photo.label)) out.add(photo)
                }
                return out.withBirdPhotosFirst().take(limit)
            }

            private fun speciesPhotoFromINaturalist(photo: JSONObject): SpeciesPhoto? {
                val url = iNaturalistOriginalUrl(photo) ?: return null
                if (!hasMinLongSide(photo.optJSONObject("original_dimensions"), INATURALIST_MIN_LONG_SIDE)) {
                    return null
                }
                val attribution = photo.optString("attribution").trim()
                if (attribution.isBlank() || attribution.equals("iNaturalist", ignoreCase = true)) return null
                val license = photo.optString("license_code").trim()
                val parsed =
                    SpeciesPhoto(
                        url = url,
                        author = attribution,
                        license = license,
                        sourceName = "iNaturalist",
                        sourceUrl = photo.optString("attribution_url").takeIf { it.startsWith("http") },
                    )
                return parsed.takeIf { it.hasOpenCredit() }?.copy(
                    label =
                        listOf(
                            photo.optString("native_page_url"),
                            url,
                        ).filter { it.isNotBlank() }.joinToString(" "),
                )
            }

            internal fun iNaturalistOriginalUrl(photo: JSONObject): String? {
                val original = photo.optString("original_url").trim()
                if (isOpenINaturalistUrl(original)) return original
                val raw = photo.optString("url").trim()
                if (!isOpenINaturalistUrl(raw)) return null
                val rewritten =
                    raw.replace(
                        Regex("/(square|small|medium|large)\\.", RegexOption.IGNORE_CASE),
                        "/original.",
                    )
                return rewritten.takeIf { isOpenINaturalistUrl(it) && it.contains("/original.") }
            }

            private fun isOpenINaturalistUrl(url: String): Boolean =
                url.startsWith("http") && url.contains("inaturalist-open-data")

            private fun hasMinLongSide(
                dimensions: JSONObject?,
                minLongSide: Int,
            ): Boolean {
                if (dimensions == null) return false
                val width = dimensions.optInt("width", 0)
                val height = dimensions.optInt("height", 0)
                return maxOf(width, height) >= minLongSide
            }

            private fun commonsDisplayUrl(info: JSONObject): String? {
                val width = info.optInt("width", 0)
                val height = info.optInt("height", 0)
                val originalLong = maxOf(width, height)
                if (originalLong < COMMONS_MIN_LONG_SIDE) return null
                val thumb = info.optString("thumburl").trim()
                val thumbLong = maxOf(info.optInt("thumbwidth", 0), info.optInt("thumbheight", 0))
                if (thumb.startsWith("http") && thumbLong >= COMMONS_MIN_LONG_SIDE) return thumb
                val full = info.optString("url").trim()
                return full.takeIf { it.startsWith("http") }
            }

            private fun isUnsuitableCommonsSubject(label: String): Boolean {
                val key = label.lowercase()
                val skip = listOf(" map", "maps", "карта", "range map", "distribution map", "locator", "diagram", "схем")
                return skip.any { key.contains(it) }
            }

            private fun wikimediaCategoryText(page: JSONObject): String {
                val categories = page.optJSONArray("categories") ?: return ""
                return buildString {
                    for (index in 0 until categories.length()) {
                        val title = categories.optJSONObject(index)?.optString("title").orEmpty()
                        if (title.isBlank()) continue
                        if (isNotEmpty()) append(' ')
                        append(title)
                    }
                }
            }

            private fun stripHtml(value: String): String =
                value.replace(Regex("<[^>]*>"), " ").replace("&nbsp;", " ").replace(Regex("\\s+"), " ").trim()
        }
    }
