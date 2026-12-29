package com.wingmark.app.birdnet

import com.wingmark.core.birdnet.CatalogSpeciesEntry
import com.wingmark.core.birdnet.CatalogSpeciesIndex
import com.wingmark.core.birdnet.CatalogSpeciesIndexSource
import com.wingmark.core.database.dao.SpeciesDao
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class RoomCatalogSpeciesIndexSource
    @Inject
    constructor(
        private val speciesDao: SpeciesDao,
    ) : CatalogSpeciesIndexSource {
        private val mutex = Mutex()
        private var cached: CatalogSpeciesIndex? = null

        override suspend fun getIndex(): CatalogSpeciesIndex =
            mutex.withLock {
                cached ?: buildIndex().also { cached = it }
            }

        suspend fun invalidate() {
            mutex.withLock {
                cached = null
            }
        }

        private suspend fun buildIndex(): CatalogSpeciesIndex {
            val rows = speciesDao.getScientificIndexRows()
            val entries =
                rows.map { row ->
                    CatalogSpeciesEntry(
                        id = row.id,
                        scientificName = row.scientificName,
                    )
                }
            return CatalogSpeciesIndex.from(entries)
        }
    }
