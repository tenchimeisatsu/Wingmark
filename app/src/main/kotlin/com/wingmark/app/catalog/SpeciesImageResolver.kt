package com.wingmark.app.catalog

import android.content.Context
import com.wingmark.app.BuildConfig
import com.wingmark.core.model.Species
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves a Coil [model] for species illustrations: local pack file, explicit URL in catalog,
 * CDN base from BuildConfig. Online Wikipedia/Wikimedia resolution is done in [SpeciesThumbnail].
 */
@Singleton
class SpeciesImageResolver
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun imageModel(
            speciesId: String,
            thumbnailAsset: String?,
        ): Any? {
            localPackImageFile(speciesId)?.let { return it }
            resolveLocalOrRemoteAsset(thumbnailAsset)?.let { return it }
            remoteUrlForSpecies(speciesId)?.let { return it }
            return null
        }

        fun imageModel(species: Species): Any? =
            imageModel(
                speciesId = species.id,
                thumbnailAsset = species.thumbnailAsset,
            )

        internal fun remoteUrlForSpecies(speciesId: String): String? {
            val explicitBase = BuildConfig.CATALOG_IMAGES_BASE_URL.trim().trimEnd('/')
            if (explicitBase.isNotEmpty()) {
                return "$explicitBase/$speciesId.webp"
            }
            val derived = deriveImagesBaseFromPackUrl(BuildConfig.CATALOG_PACK_URL.trim())
            return derived?.let { "$it/$speciesId.webp" }
        }

        private fun localPackImageFile(speciesId: String): File? {
            val webp = File(catalogRoot(), "${CatalogPackImporter.IMAGES_DIR}/$speciesId.webp")
            return webp.takeIf { it.isFile }
        }

        private fun catalogRoot(): File = File(context.filesDir, CATALOG_ROOT_DIR)

        private fun resolveLocalOrRemoteAsset(thumbnailAsset: String?): Any? {
            val asset = thumbnailAsset?.trim().orEmpty()
            if (asset.isEmpty()) return null
            if (asset.startsWith("http://", ignoreCase = true) ||
                asset.startsWith("https://", ignoreCase = true)
            ) {
                return asset
            }
            val direct = File(asset)
            if (direct.isFile) return direct
            resolveUnderCatalogRoot(asset)?.let { return it }
            return null
        }

        private fun resolveUnderCatalogRoot(relativePath: String): File? {
            val normalized = relativePath.trim().trimStart('/')
            if (normalized.isEmpty()) return null
            val withoutCatalogPrefix =
                normalized.removePrefix("${CATALOG_ROOT_DIR}/").trimStart('/')
            val candidates =
                listOf(
                    File(catalogRoot(), normalized),
                    File(catalogRoot(), withoutCatalogPrefix),
                )
            return candidates.firstOrNull { it.isFile }
        }

        companion object {
            const val CATALOG_ROOT_DIR = "catalog"

            internal fun wikimediaFallbackUrlForSpecies(scientificName: String?): String? {
                val name = scientificName?.trim().orEmpty()
                if (name.isEmpty()) return null
                val fileName =
                    URLEncoder.encode(name.replace(' ', '_') + ".jpg", StandardCharsets.UTF_8)
                        .replace("+", "%20")
                return "https://commons.wikimedia.org/wiki/Special:FilePath/$fileName"
            }

            internal fun deriveImagesBaseFromPackUrl(packUrl: String): String? {
                if (packUrl.isBlank()) return null
                val withoutQuery = packUrl.substringBefore('?').trim()
                if (!withoutQuery.startsWith("http://", ignoreCase = true) &&
                    !withoutQuery.startsWith("https://", ignoreCase = true)
                ) {
                    return null
                }
                val lastSlash = withoutQuery.lastIndexOf('/')
                if (lastSlash < 0) return null
                val parent = withoutQuery.substring(0, lastSlash).trimEnd('/')
                if (parent.isEmpty()) return null
                return "$parent/images"
            }
        }
    }
