package com.wingmark.app.catalog

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore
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
        private val remoteCache: SpeciesRemoteCache,
    ) {
        private val inaturalistLock = Any()
        private var lastINaturalistRequestAt = 0L
        private val wikimediaSlots = Semaphore(WIKIMEDIA_PARALLELISM)
        private val taxonMemory = ConcurrentHashMap<String, INaturalistBirdTaxon>()

        fun resolveRemoteImageUrl(scientificName: String): String? {
            val name = scientificName.trim()
            if (name.isEmpty()) return null
            return fetchGallery(name, limit = 1).coverPhoto()?.url
        }

        fun fetchGallery(
            scientificName: String,
            limit: Int = 5,
            commonNameRu: String? = null,
        ): List<SpeciesPhoto> {
            val name = scientificName.trim()
            if (name.isEmpty()) return emptyList()
            val poolLimit = POOL_LIMIT.coerceAtLeast(limit)
            val taxon = resolveBirdTaxon(name)
            val photos = collectGalleryPhotos(name, poolLimit, commonNameRu, taxon, INATURALIST_MIN_LONG_SIDE, COMMONS_MIN_LONG_SIDE)
            if (photos.values.count { it.isCoverPhoto() } < 2) {
                collectGalleryPhotos(
                    scientificName = name,
                    poolLimit = poolLimit,
                    commonNameRu = commonNameRu,
                    taxon = taxon,
                    inatMinLongSide = RELAXED_MIN_LONG_SIDE,
                    commonsMinLongSide = RELAXED_MIN_LONG_SIDE,
                ).values.forEach { photo -> photos.putIfAbsent(photo.url, photo) }
            }
            return photos.values.filter { it.hasOpenCredit() }.withBirdPhotosFirst().take(limit)
        }

        private fun collectGalleryPhotos(
            scientificName: String,
            poolLimit: Int,
            commonNameRu: String?,
            taxon: INaturalistBirdTaxon?,
            inatMinLongSide: Int,
            commonsMinLongSide: Int,
        ): LinkedHashMap<String, SpeciesPhoto> {
            val photos = LinkedHashMap<String, SpeciesPhoto>()
            fetchINaturalistGallery(scientificName, poolLimit, inatMinLongSide).forEach { photo ->
                photos.putIfAbsent(photo.url, photo)
            }
            fetchWikimediaGallery(
                scientificName = scientificName,
                limit = poolLimit,
                commonNameRu = commonNameRu,
                englishCommonName = taxon?.commonName,
                acceptedName = taxon?.name,
                minLongSide = commonsMinLongSide,
            ).forEach { photo ->
                photos.putIfAbsent(photo.url, photo)
            }
            enrichCommonsLinkedPhotos(photos)
            photos.entries.removeAll { (_, photo) ->
                val title = commonsFileTitle(photo.label) ?: commonsFileTitle(photo.sourceUrl)
                title != null &&
                    BirdPhotoSubject.mentionsOtherSpecies(
                        label = title,
                        scientificName = scientificName,
                        acceptedName = taxon?.name,
                        commonNameRu = commonNameRu,
                        englishCommonName = taxon?.commonName,
                    )
            }
            return photos
        }

        private fun enrichCommonsLinkedPhotos(photos: LinkedHashMap<String, SpeciesPhoto>) {
            val titles =
                photos.values.mapNotNull { photo ->
                    commonsFileTitle(photo.label) ?: commonsFileTitle(photo.sourceUrl)
                }.distinct()
            if (titles.isEmpty()) return
            val encoded = URLEncoder.encode(titles.joinToString("|") { "File:${it.replace(' ', '_')}" }, StandardCharsets.UTF_8)
            val json =
                getWikimediaJsonWithAllCategories(
                    "https://commons.wikimedia.org/w/api.php?action=query&format=json" +
                        "&prop=categories|imageinfo&cllimit=$COMMONS_CATEGORY_LIMIT&iiprop=extmetadata&titles=$encoded",
                )
            if (json == null) {
                markCommonsLinkedUnverified(photos)
                return
            }
            val pages = JSONObject(json).optJSONObject("query")?.optJSONObject("pages")
            if (pages == null) {
                markCommonsLinkedUnverified(photos)
                return
            }
            val extraByTitle = HashMap<String, String>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val title = page.optString("title").removePrefix("File:").replace('_', ' ').lowercase()
                val categories = wikimediaCategoryText(page)
                val meta = page.optJSONArray("imageinfo")?.optJSONObject(0)?.optJSONObject("extmetadata")
                val description =
                    stripHtml(meta?.optJSONObject("ImageDescription")?.optString("value").orEmpty())
                extraByTitle[title] = listOf(categories, description).filter { it.isNotBlank() }.joinToString(" ")
            }
            photos.replaceAll { _, photo ->
                val title = commonsFileTitle(photo.label) ?: commonsFileTitle(photo.sourceUrl) ?: return@replaceAll photo
                val extra = extraByTitle[title.replace('_', ' ').lowercase()].orEmpty()
                if (extra.isBlank()) {
                    markUnverified(photo)
                } else {
                    photo.copy(
                        label =
                            listOf(photo.label.replace("commons-unverified", ""), extra)
                                .filter { it.isNotBlank() }
                                .joinToString(" "),
                    )
                }
            }
        }

        private fun markCommonsLinkedUnverified(photos: LinkedHashMap<String, SpeciesPhoto>) {
            photos.replaceAll { _, photo ->
                if (commonsFileTitle(photo.label) != null || commonsFileTitle(photo.sourceUrl) != null) {
                    markUnverified(photo)
                } else {
                    photo
                }
            }
        }

        private fun markUnverified(photo: SpeciesPhoto): SpeciesPhoto =
            if (photo.label.contains("commons-unverified")) {
                photo
            } else {
                photo.copy(label = listOf(photo.label, "commons-unverified").filter { it.isNotBlank() }.joinToString(" "))
            }

        private fun commonsFileTitle(text: String?): String? {
            val value = text?.trim().orEmpty()
            if (value.isEmpty()) return null
            val marker = "commons.wikimedia.org/wiki/File:"
            val index = value.indexOf(marker, ignoreCase = true)
            if (index < 0) return null
            val raw =
                value.substring(index + marker.length)
                    .substringBefore(' ')
                    .substringBefore('#')
            return runCatching { URLDecoder.decode(raw, StandardCharsets.UTF_8) }
                .getOrDefault(raw)
                .replace('_', ' ')
                .takeIf { it.isNotBlank() }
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

        fun fetchReferenceArticle(
            scientificName: String,
            commonNameRu: String? = null,
        ): SpeciesReferenceArticle? {
            val name = scientificName.trim()
            if (name.isEmpty()) return null
            val russianTitle = commonNameRu?.trim().orEmpty()
            if (russianTitle.isNotEmpty()) {
                parseWikiArticle(queryWikipediaExtract(russianTitle, "ru"), "ru")
                    ?.takeIf { isSpeciesArticle(it, name) }
                    ?.let { return it }
            }
            parseWikiArticle(fetchWikipediaExtractJson(name, "ru"), "ru")
                ?.takeIf { isSpeciesArticle(it, name) }
                ?.let { return it }
            return parseWikiExtract(fetchWikipediaSummaryJson(name, "ru"), "ru")
                ?.toArticle()
                ?.takeIf { isSpeciesArticle(it, name) }
        }

        internal fun fetchINaturalistGallery(
            scientificName: String,
            limit: Int,
            minLongSide: Int = INATURALIST_MIN_LONG_SIDE,
        ): List<SpeciesPhoto> {
            val taxon = resolveBirdTaxon(scientificName) ?: return emptyList()
            val photos = LinkedHashMap<String, SpeciesPhoto>()
            val taxonJson = getJson("https://api.inaturalist.org/v1/taxa/${taxon.id}")
            if (taxonJson != null) {
                parseINaturalistTaxonPhotos(
                    json = taxonJson,
                    limit = limit,
                    scientificName = scientificName,
                    acceptedName = taxon.name,
                    expectedTaxonId = taxon.id,
                    minLongSide = minLongSide,
                ).forEach { photo -> photos.putIfAbsent(photo.url, photo) }
            }
            if (photos.values.count { it.isCoverPhoto() } >= limit) {
                return photos.values.toList().withBirdPhotosFirst().take(limit)
            }
            val perPage = 30
            val observationsJson =
                getJson(
                    "https://api.inaturalist.org/v1/observations" +
                        "?taxon_id=${taxon.id}&iconic_taxa=Aves&photos=true&quality_grade=research" +
                        "&photo_license=cc0,cc-by,cc-by-sa" +
                        "&per_page=$perPage&order=desc&order_by=votes",
                ) ?: return photos.values.toList().withBirdPhotosFirst().take(limit)
            parseINaturalistObservationPhotos(
                json = observationsJson,
                limit = limit,
                scientificName = scientificName,
                acceptedName = taxon.name,
                expectedTaxonId = taxon.id,
                minLongSide = minLongSide,
            ).forEach { photo -> photos.putIfAbsent(photo.url, photo) }
            return photos.values.toList().withBirdPhotosFirst().take(limit)
        }

        internal fun fetchWikimediaGallery(
            scientificName: String,
            limit: Int,
            commonNameRu: String? = null,
            englishCommonName: String? = null,
            acceptedName: String? = null,
            minLongSide: Int = COMMONS_MIN_LONG_SIDE,
        ): List<SpeciesPhoto> {
            val photos = LinkedHashMap<String, SpeciesPhoto>()
            for (category in commonsCategoryNames(scientificName, acceptedName)) {
                fetchWikimediaCategory(
                    categoryName = category,
                    scientificName = scientificName,
                    commonNameRu = commonNameRu,
                    englishCommonName = englishCommonName,
                    acceptedName = acceptedName,
                    limit = limit,
                    minLongSide = minLongSide,
                ).forEach { photo ->
                    photos.putIfAbsent(photo.url, photo)
                }
                if (photos.values.count { it.isCoverPhoto() } >= limit) break
            }
            return photos.values.toList().withBirdPhotosFirst().take(limit)
        }

        private fun resolveBirdTaxon(scientificName: String): INaturalistBirdTaxon? {
            val name = scientificName.trim()
            taxonMemory[name]?.let { return it }
            remoteCache.readTaxon(name)?.let { cached ->
                taxonMemory[name] = cached
                return cached
            }
            for (candidate in BirdPhotoSubject.lookupNames(name)) {
                val encoded = URLEncoder.encode(candidate, StandardCharsets.UTF_8)
                val searchJson =
                    getJson(
                        "https://api.inaturalist.org/v1/taxa?q=$encoded&per_page=30&is_active=true",
                    )
                parseBirdTaxon(searchJson.orEmpty(), candidate)?.let { taxon ->
                    taxonMemory[name] = taxon
                    remoteCache.writeTaxon(name, taxon)
                    return taxon
                }
                val autocompleteJson =
                    getJson(
                        "https://api.inaturalist.org/v1/taxa/autocomplete?q=$encoded&per_page=10",
                    )
                parseBirdTaxon(autocompleteJson.orEmpty(), candidate)?.let { taxon ->
                    taxonMemory[name] = taxon
                    remoteCache.writeTaxon(name, taxon)
                    return taxon
                }
            }
            return null
        }

        private fun fetchWikimediaCategory(
            categoryName: String,
            scientificName: String,
            commonNameRu: String?,
            englishCommonName: String?,
            acceptedName: String?,
            limit: Int,
            minLongSide: Int,
        ): List<SpeciesPhoto> {
            val title = URLEncoder.encode("Category:${categoryName.replace(' ', '_')}", StandardCharsets.UTF_8)
            val url =
                "https://commons.wikimedia.org/w/api.php?action=query&format=json" +
                    "&generator=categorymembers&gcmtitle=$title&gcmtype=file&gcmlimit=40" +
                    "&prop=imageinfo|categories&cllimit=$COMMONS_CATEGORY_LIMIT" +
                    "&iiprop=url|size|mime|user|extmetadata&iiurlwidth=1600"
            val json = getWikimediaJsonWithAllCategories(url) ?: return emptyList()
            if (json.contains("cirrussearch-too-busy-error")) return emptyList()
            return parseWikimediaGallery(
                json = json,
                limit = limit,
                scientificName = scientificName,
                commonNameRu = commonNameRu,
                englishCommonName = englishCommonName,
                acceptedName = acceptedName,
                minLongSide = minLongSide,
            )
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

        private fun fetchWikipediaExtractJson(
            scientificName: String,
            lang: String,
        ): String? {
            val title = scientificName.trim()
            queryWikipediaExtract(title, lang)?.let { json ->
                if (isUsableSpeciesJson(json, lang, title, requireLeadName = true)) return json
            }
            val summary = parseWikiExtract(fetchWikipediaSummaryJson(title, lang), lang)
            if (summary != null) {
                queryWikipediaExtract(summary.sourceTitle, lang)?.let { json ->
                    if (isUsableSpeciesJson(json, lang, title, requireLeadName = true)) return json
                }
            }
            searchWikipediaTitles(title, lang).forEach { searchTitle ->
                queryWikipediaExtract(searchTitle, lang)?.let { json ->
                    if (isUsableSpeciesJson(json, lang, title, requireLeadName = true)) return json
                }
            }
            return null
        }

        private fun isUsableSpeciesJson(
            json: String,
            lang: String,
            scientificName: String,
            requireLeadName: Boolean,
        ): Boolean {
            val article = parseWikiArticle(json, lang) ?: return false
            if (!isSpeciesArticle(article, scientificName)) return false
            return !requireLeadName || leadNamesThisSpecies(article, scientificName)
        }

        private fun queryWikipediaExtract(
            title: String,
            lang: String,
        ): String? {
            val encoded = URLEncoder.encode(title.trim(), StandardCharsets.UTF_8)
            val url =
                "https://$lang.wikipedia.org/w/api.php?action=query&format=json&redirects=1" +
                    "&prop=extracts|info|pageprops&ppprop=disambiguation&inprop=url" +
                    "&explaintext=1&exsectionformat=wiki&titles=$encoded"
            return getJson(url)
        }

        private fun searchWikipediaTitles(
            scientificName: String,
            lang: String,
        ): List<String> {
            val encoded = URLEncoder.encode(scientificName.trim(), StandardCharsets.UTF_8)
            val url =
                "https://$lang.wikipedia.org/w/api.php?action=query&format=json&list=search" +
                    "&srlimit=8&srsearch=$encoded"
            val json = getJson(url) ?: return emptyList()
            return parseWikipediaSearchTitles(json)
        }

        private fun getWikimediaJsonWithAllCategories(url: String): String? {
            val first = getJson(url) ?: return null
            val merged = JSONObject(first)
            var hops = 0
            var continueToken = merged.optJSONObject("continue")?.optString("clcontinue").orEmpty()
            while (continueToken.isNotBlank() && hops < 12) {
                val nextUrl = url + "&clcontinue=" + URLEncoder.encode(continueToken, StandardCharsets.UTF_8)
                val nextJson = getJson(nextUrl) ?: break
                val next = JSONObject(nextJson)
                mergeWikimediaCategories(merged, next)
                continueToken = next.optJSONObject("continue")?.optString("clcontinue").orEmpty()
                hops++
            }
            return merged.toString()
        }

        private fun getJson(url: String): String? {
            if (url.contains("api.inaturalist.org")) {
                waitForINaturalistSlot()
                return executeGet(url)
            }
            if (url.contains("wikipedia.org") || url.contains("wikimedia.org")) {
                wikimediaSlots.acquire()
                try {
                    return executeGet(url)
                } finally {
                    wikimediaSlots.release()
                }
            }
            return executeGet(url)
        }

        private fun executeGet(url: String): String? {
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
            private const val WIKIMEDIA_PARALLELISM = 3
            internal const val INATURALIST_MIN_LONG_SIDE = 1280
            internal const val COMMONS_MIN_LONG_SIDE = 1280
            internal const val RELAXED_MIN_LONG_SIDE = 1024
            private const val POOL_LIMIT = 16
            /** Максимум MediaWiki для обычного клиента: категории файла за один ответ. */
            private const val COMMONS_CATEGORY_LIMIT = 500
            internal const val SECTION_BODY_LIMIT = 5000

            internal fun mergeWikimediaCategories(
                target: JSONObject,
                extra: JSONObject,
            ) {
                val targetPages = target.optJSONObject("query")?.optJSONObject("pages") ?: return
                val extraPages = extra.optJSONObject("query")?.optJSONObject("pages") ?: return
                val keys = extraPages.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val extraPage = extraPages.optJSONObject(id) ?: continue
                    val extraCats = extraPage.optJSONArray("categories") ?: continue
                    val targetPage = targetPages.optJSONObject(id) ?: continue
                    val targetCats =
                        targetPage.optJSONArray("categories")
                            ?: JSONArray().also { targetPage.put("categories", it) }
                    for (index in 0 until extraCats.length()) {
                        targetCats.put(extraCats.get(index))
                    }
                }
            }

            internal fun commonsCategoryNames(
                scientificName: String,
                acceptedName: String? = null,
            ): List<String> {
                val name = scientificName.trim()
                if (name.isEmpty()) return emptyList()
                return (
                    BirdPhotoSubject.lookupNames(name) +
                        listOfNotNull(acceptedName?.trim()?.takeIf { it.isNotEmpty() })
                    ).distinct()
            }

            internal fun parseBirdTaxon(
                json: String,
                scientificName: String,
            ): INaturalistBirdTaxon? {
                if (json.isBlank()) return null
                val results =
                    runCatching { JSONObject(json).optJSONArray("results") }.getOrNull() ?: return null
                val wanted = scientificName.trim()
                if (wanted.isEmpty()) return null
                var fallback: INaturalistBirdTaxon? = null
                for (index in 0 until results.length()) {
                    val taxon = results.optJSONObject(index) ?: continue
                    if (!taxon.optString("iconic_taxon_name").equals("Aves", ignoreCase = true)) continue
                    val rank = taxon.optString("rank").trim().lowercase()
                    if (rank != "species" && rank != "subspecies") continue
                    val id = taxon.optInt("id", 0)
                    val name = taxon.optString("name").trim()
                    if (id <= 0 || name.isEmpty()) continue
                    val matched = taxon.optString("matched_term").trim()
                    val parsed =
                        INaturalistBirdTaxon(
                            id = id,
                            name = name,
                            commonName = taxon.optString("preferred_common_name").trim().takeIf { it.isNotEmpty() },
                        )
                    if (name.equals(wanted, ignoreCase = true) && rank == "species") return parsed
                    if (matched.equals(wanted, ignoreCase = true) && rank == "species" && fallback == null) {
                        fallback = parsed
                    }
                    if (name.equals(wanted, ignoreCase = true) && fallback == null) {
                        fallback = parsed
                    }
                }
                return fallback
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

            internal fun parseWikipediaSearchTitle(json: String): String? =
                parseWikipediaSearchTitles(json).firstOrNull()

            internal fun parseWikipediaSearchTitles(json: String): List<String> {
                val search = JSONObject(json).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
                return buildList {
                    for (index in 0 until search.length()) {
                        val title = search.getJSONObject(index).optString("title").trim()
                        if (title.isNotEmpty()) add(title)
                    }
                }
            }

            internal fun isSpeciesArticle(
                article: SpeciesReferenceArticle,
                scientificName: String,
            ): Boolean {
                val scientific = scientificName.trim().lowercase()
                val lead = article.lead.lowercase()
                val title = article.sourceTitle.lowercase()
                if (lead.contains("род птиц") ||
                    lead.contains(" род ") ||
                    lead.contains(" is a genus") ||
                    lead.contains(" is a family") ||
                    lead.contains("может означать") ||
                    lead.contains("многозначн") ||
                    lead.contains("одно из названий") ||
                    title.startsWith("список ") ||
                    title.startsWith("list of ") ||
                    Regex("""[—–-]\s*(род|семейство|genus|family)(\s|$)""").containsMatchIn(lead)
                ) {
                    return false
                }
                val corpus =
                    buildString {
                        append(article.lead)
                        article.sections.forEach { section ->
                            append(' ')
                            append(section.body)
                        }
                    }.lowercase()
                if (scientific.isNotEmpty() && corpus.contains(scientific)) return true
                if (article.sections.any { it.title.equals("Виды", ignoreCase = true) } &&
                    scientific.isNotEmpty() &&
                    !lead.contains(scientific)
                ) {
                    return false
                }
                return true
            }

            internal fun leadNamesThisSpecies(
                article: SpeciesReferenceArticle,
                scientificName: String,
            ): Boolean {
                val scientific = scientificName.trim()
                if (scientific.isEmpty()) return false
                val opening =
                    article.lead
                        .replace("лат.", "лат", ignoreCase = true)
                        .substringBefore(". ")
                        .substringBefore(".\n")
                val pattern =
                    Regex(
                        """(?i)(?<![A-Za-z])${Regex.escape(scientific)}(?![A-Za-z])""",
                    )
                return pattern.containsMatchIn(opening)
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
                    if (candidate.optJSONObject("pageprops")?.has("disambiguation") == true) {
                        return null
                    }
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
                                sections.add(SpeciesWikiSection(currentTitle!!, body.take(SECTION_BODY_LIMIT)))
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
                        sections.add(SpeciesWikiSection(currentTitle!!, body.take(SECTION_BODY_LIMIT)))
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
                scientificName: String = "",
                acceptedName: String = scientificName,
                expectedTaxonId: Int = 0,
                minLongSide: Int = INATURALIST_MIN_LONG_SIDE,
            ): List<SpeciesPhoto> {
                val root = JSONObject(json)
                val results = root.optJSONArray("results")
                val taxon =
                    when {
                        results != null && results.length() > 0 -> results.getJSONObject(0)
                        root.has("taxon_photos") || root.has("id") -> root
                        else -> return emptyList()
                    }
                if (scientificName.isNotBlank() &&
                    !taxonMatches(taxon, scientificName, acceptedName.ifBlank { scientificName }, expectedTaxonId)
                ) {
                    return emptyList()
                }
                val photos = taxon.optJSONArray("taxon_photos") ?: return emptyList()
                val out = ArrayList<SpeciesPhoto>()
                val taxonLabel = taxon.optString("name").ifBlank { scientificName }
                for (index in 0 until photos.length()) {
                    if (out.size >= limit) break
                    val photo = photos.getJSONObject(index).optJSONObject("photo") ?: continue
                    speciesPhotoFromINaturalist(photo, "$taxonLabel taxon-photo", minLongSide)?.let { out.add(it) }
                }
                return out.withBirdPhotosFirst()
            }

            internal fun parseINaturalistObservationPhotos(
                json: String,
                limit: Int,
                scientificName: String = "",
                acceptedName: String = scientificName,
                expectedTaxonId: Int = 0,
                minLongSide: Int = INATURALIST_MIN_LONG_SIDE,
            ): List<SpeciesPhoto> {
                val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
                val out = ArrayList<SpeciesPhoto>()
                val seen = HashSet<String>()
                for (index in 0 until results.length()) {
                    val observation = results.getJSONObject(index)
                    val taxon = observation.optJSONObject("taxon")
                    if (scientificName.isNotBlank()) {
                        if (taxon == null ||
                            !taxonMatches(
                                taxon,
                                scientificName,
                                acceptedName.ifBlank { scientificName },
                                expectedTaxonId,
                            )
                        ) {
                            continue
                        }
                    } else if (taxon != null &&
                        !taxon.optString("iconic_taxon_name").equals("Aves", ignoreCase = true)
                    ) {
                        continue
                    }
                    val photos = observation.optJSONArray("photos") ?: continue
                    val taxonLabel = taxon?.optString("name").orEmpty().ifBlank { scientificName }
                    val hints = EggPhotoHint.observationCoverHints(observation)
                    for (photoIndex in 0 until photos.length()) {
                        val parsed =
                            speciesPhotoFromINaturalist(
                                photos.getJSONObject(photoIndex),
                                taxonLabel,
                                minLongSide,
                            ) ?: continue
                        val labeled =
                            parsed.copy(
                                label =
                                    (listOf(parsed.label) + hints)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" "),
                            )
                        if (seen.add(labeled.url)) out.add(labeled)
                    }
                }
                return out.withBirdPhotosFirst().take(limit)
            }

            internal fun parseWikimediaGallery(
                json: String,
                limit: Int,
                scientificName: String = "",
                commonNameRu: String? = null,
                englishCommonName: String? = null,
                acceptedName: String? = null,
                minLongSide: Int = COMMONS_MIN_LONG_SIDE,
            ): List<SpeciesPhoto> {
                val pages = JSONObject(json).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
                val out = ArrayList<SpeciesPhoto>()
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val page = pages.optJSONObject(keys.next()) ?: continue
                    val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val mime = info.optString("mime").trim().lowercase()
                    if (mime.isNotEmpty() && !BirdPhotoSubject.isStillPhotoMime(mime)) continue
                    val imageUrl = commonsDisplayUrl(info, minLongSide) ?: continue
                    val meta = info.optJSONObject("extmetadata")
                    val artist =
                        stripHtml(meta?.optJSONObject("Artist")?.optString("value").orEmpty())
                            .ifBlank { info.optString("user") }
                    val license =
                        meta?.optJSONObject("LicenseShortName")?.optString("value")?.trim().orEmpty()
                    val pageTitle = page.optString("title").removePrefix("File:")
                    val categories = wikimediaCategoryText(page)
                    val description =
                        stripHtml(meta?.optJSONObject("ImageDescription")?.optString("value").orEmpty())
                    val combined =
                        listOf(pageTitle, categories, description, artist)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                    if (BirdPhotoSubject.isUnsuitable(combined)) continue
                    if (scientificName.isNotBlank() &&
                        !BirdPhotoSubject.depictsSpecies(
                            label = pageTitle,
                            scientificName = scientificName,
                            commonNameRu = commonNameRu,
                            acceptedName = acceptedName,
                            englishCommonName = englishCommonName,
                        )
                    ) {
                        continue
                    }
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
                            label = combined,
                            width = info.optInt("width", 0),
                            height = info.optInt("height", 0),
                        )
                    if (photo.hasOpenCredit()) out.add(photo)
                }
                return out.withBirdPhotosFirst().take(limit)
            }

            private fun taxonMatches(
                taxon: JSONObject,
                scientificName: String,
                acceptedName: String,
                expectedTaxonId: Int,
            ): Boolean {
                val ancestors = ArrayList<Int>()
                val ancestorIds = taxon.optJSONArray("ancestor_ids")
                if (ancestorIds != null) {
                    for (index in 0 until ancestorIds.length()) {
                        ancestors.add(ancestorIds.optInt(index))
                    }
                }
                return BirdPhotoSubject.matchesINaturalistTaxon(
                    taxonName = taxon.optString("name"),
                    taxonRank = taxon.optString("rank"),
                    iconicTaxonName = taxon.optString("iconic_taxon_name"),
                    taxonId = taxon.optInt("id", 0),
                    ancestorIds = ancestors,
                    expectedTaxonId = expectedTaxonId,
                    scientificName = scientificName,
                    acceptedName = acceptedName,
                )
            }

            private fun speciesPhotoFromINaturalist(
                photo: JSONObject,
                taxonLabel: String = "",
                minLongSide: Int = INATURALIST_MIN_LONG_SIDE,
            ): SpeciesPhoto? {
                val url = iNaturalistOriginalUrl(photo) ?: return null
                if (!hasUsableINaturalistFrame(photo.optJSONObject("original_dimensions"), minLongSide)) {
                    return null
                }
                val attribution = photo.optString("attribution").trim()
                if (attribution.isBlank() || attribution.equals("iNaturalist", ignoreCase = true)) return null
                val license = photo.optString("license_code").trim()
                val dimensions = photo.optJSONObject("original_dimensions")
                val parsed =
                    SpeciesPhoto(
                        url = url,
                        author = attribution,
                        license = license,
                        sourceName = "iNaturalist",
                        sourceUrl = photo.optString("attribution_url").takeIf { it.startsWith("http") },
                        width = dimensions?.optInt("width", 0) ?: 0,
                        height = dimensions?.optInt("height", 0) ?: 0,
                    )
                return parsed.takeIf { it.hasOpenCredit() }?.copy(
                    label =
                        listOf(
                            taxonLabel,
                            photo.optString("native_page_url"),
                            url,
                            if (
                                taxonLabel.contains("taxon-photo") &&
                                    photo.optString("native_page_url").isBlank()
                            ) {
                                "unlinked-taxon-photo"
                            } else {
                                ""
                            },
                            if (
                                photo.optString("native_page_url")
                                    .contains("commons.wikimedia.org/wiki/File:", ignoreCase = true)
                            ) {
                                "commons-unverified"
                            } else {
                                ""
                            },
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

            private fun hasUsableINaturalistFrame(
                dimensions: JSONObject?,
                minLongSide: Int = INATURALIST_MIN_LONG_SIDE,
            ): Boolean {
                if (dimensions == null) return false
                return BirdPhotoSubject.hasUsableFrame(
                    width = dimensions.optInt("width", 0),
                    height = dimensions.optInt("height", 0),
                    minLongSide = minLongSide,
                )
            }

            private fun commonsDisplayUrl(
                info: JSONObject,
                minLongSide: Int = COMMONS_MIN_LONG_SIDE,
            ): String? {
                val width = info.optInt("width", 0)
                val height = info.optInt("height", 0)
                if (!BirdPhotoSubject.hasUsableFrame(width, height, minLongSide)) return null
                val thumb = info.optString("thumburl").trim()
                val thumbWidth = info.optInt("thumbwidth", 0)
                val thumbHeight = info.optInt("thumbheight", 0)
                if (thumb.startsWith("http") &&
                    BirdPhotoSubject.hasUsableFrame(thumbWidth, thumbHeight, minLongSide)
                ) {
                    return thumb
                }
                val full = info.optString("url").trim()
                return full.takeIf { it.startsWith("http") }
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

data class INaturalistBirdTaxon(
    val id: Int,
    val name: String,
    val commonName: String? = null,
)
