package com.wingmark.app.catalog

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/** Дисковый кэш галереи, обложки, таксона iNaturalist и текста Wikipedia. */
@Singleton
class SpeciesRemoteCache
    internal constructor(
        private val root: File,
    ) {
        @Inject
        constructor(
            @ApplicationContext context: Context,
        ) : this(File(context.filesDir, "$CATALOG_ROOT/$REMOTE_DIR"))

        private val galleryMemory = ConcurrentHashMap<String, List<SpeciesPhoto>>()
        private val coverMemory = ConcurrentHashMap<String, SpeciesPhoto>()
        private val articleMemory = ConcurrentHashMap<String, SpeciesReferenceArticle>()
        private val taxonMemory = ConcurrentHashMap<String, INaturalistBirdTaxon>()

        fun readGallery(scientificName: String): List<SpeciesPhoto>? {
            val key = cacheKey(scientificName) ?: return null
            galleryMemory[key]?.let { return it }
            val photos = readPhotoList(galleryFile(key)) ?: return null
            galleryMemory[key] = photos
            photos.coverPhoto()?.let { coverMemory[key] = it }
            return photos
        }

        fun writeGallery(
            scientificName: String,
            photos: List<SpeciesPhoto>,
        ) {
            val key = cacheKey(scientificName) ?: return
            val kept = photos.filter { it.hasOpenCredit() }
            if (kept.isEmpty()) return
            galleryMemory[key] = kept
            kept.coverPhoto()?.let { cover ->
                coverMemory[key] = cover
                writeJson(coverFile(key), photoJson(cover))
            }
            writeJson(galleryFile(key), photoListJson(kept))
        }

        fun readCover(scientificName: String): SpeciesPhoto? {
            val key = cacheKey(scientificName) ?: return null
            coverMemory[key]?.takeIf { it.isCoverPhoto() }?.let { return it }
            readGallery(scientificName)?.coverPhoto()?.let { return it }
            val photo = readPhoto(coverFile(key))?.takeIf { it.isCoverPhoto() } ?: return null
            coverMemory[key] = photo
            return photo
        }

        fun writeCover(
            scientificName: String,
            photo: SpeciesPhoto,
        ) {
            val key = cacheKey(scientificName) ?: return
            if (!photo.isCoverPhoto()) return
            coverMemory[key] = photo
            writeJson(coverFile(key), photoJson(photo))
        }

        fun readArticle(scientificName: String): SpeciesReferenceArticle? {
            val key = cacheKey(scientificName) ?: return null
            articleMemory[key]?.let { return it }
            val article = readArticleFile(articleFile(key)) ?: return null
            articleMemory[key] = article
            return article
        }

        fun writeArticle(
            scientificName: String,
            article: SpeciesReferenceArticle,
        ) {
            val key = cacheKey(scientificName) ?: return
            if (article.lead.isBlank() && article.sections.isEmpty()) return
            articleMemory[key] = article
            writeJson(articleFile(key), articleJson(article))
        }

        fun readTaxon(scientificName: String): INaturalistBirdTaxon? {
            val key = cacheKey(scientificName) ?: return null
            taxonMemory[key]?.let { return it }
            val file = taxonFile(key)
            if (!file.isFile) return null
            val taxon =
                runCatching {
                    val json = JSONObject(file.readText())
                    if (json.optInt("selectionVersion", 0) < SpeciesPhotoSidecar.SELECTION_VERSION) {
                        return@runCatching null
                    }
                    val id = json.optInt("id", 0)
                    val name = json.optString("name").trim()
                    val commonName = json.optString("commonName").trim().takeIf { it.isNotEmpty() }
                    if (id <= 0 || name.isEmpty()) null else INaturalistBirdTaxon(id, name, commonName)
                }.getOrNull() ?: return null
            taxonMemory[key] = taxon
            return taxon
        }

        fun writeTaxon(
            scientificName: String,
            taxon: INaturalistBirdTaxon,
        ) {
            val key = cacheKey(scientificName) ?: return
            taxonMemory[key] = taxon
            writeJson(
                taxonFile(key),
                JSONObject()
                    .put("id", taxon.id)
                    .put("name", taxon.name)
                    .put("commonName", taxon.commonName ?: "")
                    .put("selectionVersion", SpeciesPhotoSidecar.SELECTION_VERSION)
                    .toString(),
            )
        }

        private fun cacheKey(scientificName: String): String? {
            val name = scientificName.trim()
            if (name.isEmpty()) return null
            return name.lowercase().replace(Regex("[^a-z0-9._-]+"), "_")
        }

        private fun galleryFile(key: String) = File(root, "gallery/$key.json")

        private fun coverFile(key: String) = File(root, "cover/$key.json")

        private fun articleFile(key: String) = File(root, "wiki/$key.json")

        private fun taxonFile(key: String) = File(root, "taxon/$key.json")

        private fun writeJson(
            file: File,
            text: String,
        ) {
            file.parentFile?.mkdirs()
            file.writeText(text)
        }

        private fun readPhotoList(file: File): List<SpeciesPhoto>? {
            if (!file.isFile) return null
            return runCatching {
                val json = JSONObject(file.readText())
                if (json.optInt("selectionVersion", 0) < SpeciesPhotoSidecar.SELECTION_VERSION) {
                    return@runCatching null
                }
                val array = json.optJSONArray("photos") ?: return@runCatching null
                val photos = ArrayList<SpeciesPhoto>()
                for (index in 0 until array.length()) {
                    photoFromJson(array.optJSONObject(index))?.let { photos.add(it) }
                }
                photos.takeIf { it.isNotEmpty() }
            }.getOrNull()
        }

        private fun readPhoto(file: File): SpeciesPhoto? {
            if (!file.isFile) return null
            return runCatching {
                val json = JSONObject(file.readText())
                if (json.optInt("selectionVersion", 0) < SpeciesPhotoSidecar.SELECTION_VERSION) {
                    return@runCatching null
                }
                photoFromJson(json)
            }.getOrNull()
        }

        private fun readArticleFile(file: File): SpeciesReferenceArticle? {
            if (!file.isFile) return null
            return runCatching {
                val json = JSONObject(file.readText())
                if (json.optInt("selectionVersion", 0) < SpeciesPhotoSidecar.SELECTION_VERSION) {
                    return@runCatching null
                }
                val sectionsJson = json.optJSONArray("sections") ?: JSONArray()
                val sections = ArrayList<SpeciesWikiSection>()
                for (index in 0 until sectionsJson.length()) {
                    val item = sectionsJson.optJSONObject(index) ?: continue
                    val title = item.optString("title").trim()
                    val body = item.optString("body").trim()
                    if (title.isNotEmpty() && body.isNotEmpty()) {
                        sections.add(SpeciesWikiSection(title, body))
                    }
                }
                SpeciesReferenceArticle(
                    lead = json.optString("lead"),
                    sections = sections,
                    sourceTitle = json.optString("sourceTitle").ifBlank { "Wikipedia" },
                    sourceUrl = json.optString("sourceUrl"),
                    language = json.optString("language").ifBlank { "ru" },
                ).takeIf { it.sourceUrl.isNotBlank() && (it.lead.isNotBlank() || it.sections.isNotEmpty()) }
            }.getOrNull()
        }

        companion object {
            private const val CATALOG_ROOT = "catalog"
            private const val REMOTE_DIR = "remote"

            internal fun photoListJson(photos: List<SpeciesPhoto>): String {
                val array = JSONArray()
                photos.forEach { array.put(JSONObject(photoJson(it))) }
                return JSONObject()
                    .put("selectionVersion", SpeciesPhotoSidecar.SELECTION_VERSION)
                    .put("photos", array)
                    .toString()
            }

            internal fun photoJson(photo: SpeciesPhoto): String = SpeciesPhotoSidecar.toJson(photo)

            internal fun photoFromJson(root: JSONObject?): SpeciesPhoto? {
                if (root == null) return null
                return SpeciesPhotoSidecar.fromJson(root.toString())
            }

            internal fun articleJson(article: SpeciesReferenceArticle): String {
                val sections = JSONArray()
                article.sections.forEach { section ->
                    sections.put(
                        JSONObject()
                            .put("title", section.title)
                            .put("body", section.body),
                    )
                }
                return JSONObject()
                    .put("selectionVersion", SpeciesPhotoSidecar.SELECTION_VERSION)
                    .put("lead", article.lead)
                    .put("sourceTitle", article.sourceTitle)
                    .put("sourceUrl", article.sourceUrl)
                    .put("language", article.language)
                    .put("sections", sections)
                    .toString()
            }
        }
    }
