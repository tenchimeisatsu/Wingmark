package com.wingmark.app.catalog

import com.wingmark.app.birdnet.RoomCatalogSpeciesIndexSource
import com.wingmark.core.database.dao.SpeciesDao
import com.wingmark.core.database.dao.SpeciesTraitDao
import com.wingmark.core.database.entity.SpeciesEntity
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogPackImporter
    @Inject
    constructor(
        private val speciesDao: SpeciesDao,
        private val speciesTraitDao: SpeciesTraitDao,
        private val catalogSpeciesIndexSource: RoomCatalogSpeciesIndexSource,
    ) {
        suspend fun importFromDirectory(catalogRoot: File): ImportResult {
            val manifestFile = File(catalogRoot, MANIFEST_FILE)
            val speciesFile = File(catalogRoot, SPECIES_FILE)
            require(speciesFile.isFile) { "Missing $SPECIES_FILE in catalog pack" }

            val manifest =
                if (manifestFile.isFile) {
                    CatalogJsonParser.parsePackManifest(manifestFile.readText())
                } else {
                    null
                }

            val parsed = CatalogJsonParser.parseSpeciesCatalog(speciesFile)
            val imagesDir = File(catalogRoot, IMAGES_DIR)
            val speciesWithImages =
                parsed.species.map { species ->
                    resolveThumbnail(species, imagesDir, catalogRoot)
                }

            speciesDao.importCatalog(speciesWithImages)
            catalogSpeciesIndexSource.invalidate()

            val traitsFile = File(catalogRoot, TRAITS_FILE)
            if (traitsFile.isFile) {
                val traits = CatalogJsonParser.parseTraitsCatalog(traitsFile.readText())
                speciesTraitDao.replaceAll(traits)
            }

            return ImportResult(
                catalogVersion = parsed.catalogVersion,
                speciesCount = speciesWithImages.size,
                imageCount = countImages(imagesDir),
                manifestSpeciesCount = manifest?.speciesCount ?: -1,
            )
        }

        private fun resolveThumbnail(
            species: SpeciesEntity,
            imagesDir: File,
            catalogRoot: File,
        ): SpeciesEntity {
            val webp = File(imagesDir, "${species.id}.webp")
            if (webp.isFile) {
                return species.copy(thumbnailAsset = webp.absolutePath)
            }
            val fromJson = species.thumbnailAsset
            if (fromJson != null && !fromJson.startsWith("catalog/")) {
                val relative = File(catalogRoot, fromJson)
                if (relative.isFile) {
                    return species.copy(thumbnailAsset = relative.absolutePath)
                }
            }
            return species
        }

        private fun countImages(imagesDir: File): Int =
            if (!imagesDir.isDirectory) {
                0
            } else {
                imagesDir.listFiles()?.count { it.isFile && it.extension.equals("webp", ignoreCase = true) }
                    ?: 0
            }

        data class ImportResult(
            val catalogVersion: String,
            val speciesCount: Int,
            val imageCount: Int,
            val manifestSpeciesCount: Int,
        )

        companion object {
            const val MANIFEST_FILE = "manifest.json"
            const val SPECIES_FILE = "species_ru_v1.json"
            const val TRAITS_FILE = "traits_ru_v1.json"
            const val IMAGES_DIR = "images"
        }
    }
