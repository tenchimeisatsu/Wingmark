package com.wingmark.app.catalog

import com.wingmark.core.database.dao.SpeciesDao
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

data class IllustrationBulkProgress(
    val completed: Int,
    val total: Int,
    val saved: Int,
    val photosPerMinute: Int = 0,
    val remainingMinutes: Int? = null,
    val bytesPerSecond: Double = 0.0,
    val speedLabel: String = "",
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
        ): IllustrationBulkResult =
            coroutineScope {
                val species = speciesDao.getAllOrdered()
                val total = species.size
                val saved = AtomicInteger(0)
                val completed = AtomicInteger(0)
                val startedAt = AtomicLong(System.currentTimeMillis())
                val speedMeter = DownloadSpeedMeter()
                diskCache.consumeDownloadedBytes()
                val semaphore = Semaphore(PARALLELISM)
                species.map { row ->
                    async {
                        semaphore.withPermit {
                            coroutineContext.ensureActive()
                            if (diskCache.hasLocalImage(row.id)) {
                                saved.incrementAndGet()
                            } else {
                                val file =
                                    diskCache.fetchAndPersist(
                                        speciesId = row.id,
                                        scientificName = row.scientificName,
                                    )
                                if (file != null) {
                                    saved.incrementAndGet()
                                }
                                kotlinx.coroutines.delay(REQUEST_GAP_MS)
                            }
                            val done = completed.incrementAndGet()
                            val elapsedMs = (System.currentTimeMillis() - startedAt.get()).coerceAtLeast(1_000L)
                            val perMinute = ((done * 60_000L) / elapsedMs).toInt().coerceAtMost(120)
                            val remaining =
                                if (perMinute > 0 && done < total) {
                                    ((total - done) + perMinute - 1) / perMinute
                                } else {
                                    null
                                }
                            val bytesPerSecond =
                                speedMeter.add(diskCache.consumeDownloadedBytes()).coerceAtMost(20.0 * 1024 * 1024)
                            onProgress(
                                IllustrationBulkProgress(
                                    completed = done,
                                    total = total,
                                    saved = saved.get(),
                                    photosPerMinute = perMinute,
                                    remainingMinutes = remaining,
                                    bytesPerSecond = bytesPerSecond,
                                    speedLabel = speedMeter.label(bytesPerSecond),
                                ),
                            )
                        }
                    }
                }.awaitAll()
                IllustrationBulkResult(
                    total = total,
                    saved = saved.get(),
                )
            }

        data class IllustrationBulkResult(
            val total: Int,
            val saved: Int,
        )

        companion object {
            private const val PARALLELISM = 1
            private const val REQUEST_GAP_MS = 1_100L
        }
    }
