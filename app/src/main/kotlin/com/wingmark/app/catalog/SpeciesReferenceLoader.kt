package com.wingmark.app.catalog

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class SpeciesReferenceLoader
    @Inject
    constructor(
        private val illustrationSource: SpeciesIllustrationSource,
    ) {
        suspend fun loadGallery(
            scientificName: String,
            commonNameRu: String? = null,
        ): List<SpeciesPhoto> =
            withContext(Dispatchers.IO) {
                illustrationSource.fetchGallery(scientificName, commonNameRu = commonNameRu)
            }

        suspend fun loadWikiExtract(scientificName: String): SpeciesWikiExtract? =
            withContext(Dispatchers.IO) {
                illustrationSource.fetchWikiExtract(scientificName)
            }

        suspend fun loadReferenceArticle(scientificName: String): SpeciesReferenceArticle? =
            withContext(Dispatchers.IO) {
                illustrationSource.fetchReferenceArticle(scientificName)
            }
    }
