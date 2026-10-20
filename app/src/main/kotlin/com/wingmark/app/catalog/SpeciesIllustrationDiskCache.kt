package com.wingmark.app.catalog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.wingmark.core.database.dao.SpeciesDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeciesIllustrationDiskCache
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val speciesDao: SpeciesDao,
        private val okHttpClient: OkHttpClient,
        private val illustrationSource: SpeciesIllustrationSource,
    ) {
        fun localImageFile(speciesId: String): File =
            File(imagesDir(), "$speciesId.webp")

        fun hasLocalImage(speciesId: String): Boolean = localImageFile(speciesId).isFile

        suspend fun persistFromUrl(
            speciesId: String,
            imageUrl: String,
        ): File? =
            withContext(Dispatchers.IO) {
                if (hasLocalImage(speciesId)) {
                    return@withContext localImageFile(speciesId)
                }
                val bytes = downloadBytes(imageUrl) ?: return@withContext null
                saveBytesAsWebp(speciesId, bytes)
            }

        suspend fun persistFromBitmap(
            speciesId: String,
            bitmap: Bitmap,
        ): File? =
            withContext(Dispatchers.IO) {
                if (hasLocalImage(speciesId)) {
                    return@withContext localImageFile(speciesId)
                }
                writeWebp(speciesId, bitmap)
            }

        suspend fun resolveRemoteDisplayUrl(scientificName: String): String? =
            withContext(Dispatchers.IO) {
                illustrationSource.resolveRemoteImageUrl(scientificName.trim())
            }

        suspend fun fetchAndPersist(
            speciesId: String,
            scientificName: String,
        ): File? =
            withContext(Dispatchers.IO) {
                if (hasLocalImage(speciesId)) {
                    return@withContext localImageFile(speciesId)
                }
                val url =
                    illustrationSource.resolveRemoteImageUrl(scientificName)
                        ?: return@withContext null
                persistFromUrl(speciesId, url)
            }

        suspend fun registerSavedFile(
            speciesId: String,
            file: File,
        ) {
            withContext(Dispatchers.IO) {
                speciesDao.updateThumbnailAsset(speciesId, file.absolutePath)
            }
        }

        fun countLocalImages(): Int =
            imagesDir().listFiles()?.count { file ->
                file.isFile && file.extension.equals("webp", ignoreCase = true)
            } ?: 0

        fun imagesDir(): File {
            val dir = File(catalogRoot(), CatalogPackImporter.IMAGES_DIR)
            dir.mkdirs()
            return dir
        }

        private fun catalogRoot(): File =
            File(context.filesDir, SpeciesImageResolver.CATALOG_ROOT_DIR)

        private fun downloadBytes(url: String): ByteArray? {
            val request =
                Request.Builder()
                    .url(url)
                    .header("User-Agent", SpeciesIllustrationSource.USER_AGENT)
                    .build()
            return try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return null
                    response.body?.bytes()?.takeIf { it.isNotEmpty() }
                }
            } catch (_: Exception) {
                null
            }
        }

        private suspend fun saveBytesAsWebp(
            speciesId: String,
            bytes: ByteArray,
        ): File? {
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val file = writeWebp(speciesId, bitmap)
            bitmap.recycle()
            return file
        }

        private suspend fun writeWebp(
            speciesId: String,
            bitmap: Bitmap,
        ): File? {
            val outFile = localImageFile(speciesId)
            outFile.parentFile?.mkdirs()
            return try {
                FileOutputStream(outFile).use { stream ->
                    @Suppress("DEPRECATION")
                    val format =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            Bitmap.CompressFormat.WEBP
                        }
                    if (!bitmap.compress(format, 85, stream)) {
                        outFile.delete()
                        null
                    } else {
                        registerSavedFile(speciesId, outFile)
                        outFile
                    }
                }
            } catch (_: Exception) {
                outFile.delete()
                null
            }
        }
    }
