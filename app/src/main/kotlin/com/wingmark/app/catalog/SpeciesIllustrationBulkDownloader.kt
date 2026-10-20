package com.wingmark.app.catalog

import com.wingmark.core.database.dao.SpeciesDao
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

data class IllustrationBulkProgress(
    val completed: Int,
    val total: Int,
    val saved: Int,
)

@Singleton
class SpeciesIllustrationBulkDownloader
    @Inject
    constructor(
        private val speciesDao: SpeciesDao,
        private val diskCache: SpeciesIllustrationDiskCache,
    ) {
        suspend fun downloadAll(
            onProgress: (IllustrationBulkProgress) -> Unit,
        ): IllustrationBulkResult {
            val species = speciesDao.getAllOrdered()
            val total = species.size
            var saved = 0
            species.forEachIndexed { index, row ->
                if (diskCache.hasLocalImage(row.id)) {
                    saved++
                } else {
                    val file =
                        diskCache.fetchAndPersist(
                            speciesId = row.id,
                            scientificName = row.scientificName,
                        )
                    if (file != null) {
                        saved++
                    }
                    delay(REQUEST_DELAY_MS)
                }
                onProgress(
                    IllustrationBulkProgress(
                        completed = index + 1,
                        total = total,
                        saved = saved,
                    ),
                )
            }
            return IllustrationBulkResult(
                total = total,
                saved = saved,
            )
        }

        data class IllustrationBulkResult(
            val total: Int,
            val saved: Int,
        )

        companion object {
            private const val REQUEST_DELAY_MS = 120L
        }
    }
