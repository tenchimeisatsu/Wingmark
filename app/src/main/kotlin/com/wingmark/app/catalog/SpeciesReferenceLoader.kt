package com.wingmark.app.catalog

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

@Singleton
class SpeciesReferenceLoader
    @Inject
    constructor(
        private val illustrationSource: SpeciesIllustrationSource,
        private val remoteCache: SpeciesRemoteCache,
    ) {
        private val galleryLocks = ConcurrentHashMap<String, Mutex>()
        private val articleLocks = ConcurrentHashMap<String, Mutex>()

        fun peekGallery(scientificName: String): List<SpeciesPhoto>? =
            remoteCache.readGallery(scientificName)

        fun peekArticle(scientificName: String): SpeciesReferenceArticle? =
            remoteCache.readArticle(scientificName)?.takeIf { usableCachedArticle(it, scientificName) }

        suspend fun loadGallery(
            scientificName: String,
            commonNameRu: String? = null,
        ): List<SpeciesPhoto> =
            withContext(Dispatchers.IO) {
                val name = scientificName.trim()
                if (name.isEmpty()) return@withContext emptyList()
                remoteCache.readGallery(name)?.let { return@withContext it }
                lockFor(galleryLocks, name).withLock {
                    remoteCache.readGallery(name)?.let { return@withLock it }
                    val photos =
                        illustrationSource.fetchGallery(
                            scientificName = name,
                            commonNameRu = commonNameRu,
                        )
                    if (photos.isNotEmpty()) {
                        remoteCache.writeGallery(name, photos)
                    }
                    photos
                }
            }

        suspend fun loadWikiExtract(scientificName: String): SpeciesWikiExtract? =
            withContext(Dispatchers.IO) {
                illustrationSource.fetchWikiExtract(scientificName)
            }

        suspend fun loadReferenceArticle(
            scientificName: String,
            commonNameRu: String? = null,
        ): SpeciesReferenceArticle? =
            withContext(Dispatchers.IO) {
                val name = scientificName.trim()
                if (name.isEmpty()) return@withContext null
                remoteCache.readArticle(name)
                    ?.takeIf { usableCachedArticle(it, name) }
                    ?.let { return@withContext it }
                lockFor(articleLocks, name).withLock {
                    remoteCache.readArticle(name)
                        ?.takeIf { usableCachedArticle(it, name) }
                        ?.let { return@withLock it }
                    val article = illustrationSource.fetchReferenceArticle(name, commonNameRu)
                    if (article != null) {
                        remoteCache.writeArticle(name, article)
                    }
                    article
                }
            }

        private fun usableCachedArticle(
            article: SpeciesReferenceArticle,
            scientificName: String,
        ): Boolean =
            article.language.equals("ru", ignoreCase = true) &&
                SpeciesIllustrationSource.isSpeciesArticle(article, scientificName)

        private fun lockFor(
            locks: ConcurrentHashMap<String, Mutex>,
            key: String,
        ): Mutex = locks.getOrPut(key) { Mutex() }
    }
