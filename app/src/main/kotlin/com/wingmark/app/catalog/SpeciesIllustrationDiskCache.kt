package com.wingmark.app.catalog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.wingmark.core.database.dao.SpeciesDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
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
        private val remoteUrlCache = ConcurrentHashMap<String, String>()
        private val resolveSemaphore = Semaphore(3)
        private val downloadedBytes = AtomicLong(0)

        fun consumeDownloadedBytes(): Long = downloadedBytes.getAndSet(0)

        fun localImageFile(speciesId: String): File =
            File(imagesDir(), "$speciesId.webp")

        fun hasLocalImage(speciesId: String): Boolean = localImageFile(speciesId).isFile

        suspend fun persistFromUrl(
            speciesId: String,
            imageUrl: String,
            overwrite: Boolean = false,
        ): File? =
            withContext(Dispatchers.IO) {
                if (!overwrite && hasLocalImage(speciesId)) {
                    return@withContext localImageFile(speciesId)
                }
                val bytes = downloadBytes(imageUrl) ?: return@withContext null
                saveBytesAsWebp(speciesId, bytes)
            }

        fun peekRemoteUrl(scientificName: String): String? =
            remoteUrlCache[scientificName.trim()]

        fun rememberRemoteUrl(
            scientificName: String,
            url: String,
        ) {
            val name = scientificName.trim()
            if (name.isNotEmpty() && url.isNotBlank()) {
                remoteUrlCache[name] = url
            }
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
                val name = scientificName.trim()
                if (name.isEmpty()) return@withContext null
                remoteUrlCache[name]?.let { return@withContext it }
                resolveSemaphore.withPermit {
                    remoteUrlCache[name]?.let { return@withPermit it }
                    val url = illustrationSource.resolveRemoteImageUrl(name)
                    if (!url.isNullOrBlank()) {
                        remoteUrlCache[name] = url
                    }
                    url
                }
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
                    response.body?.bytes()?.takeIf { it.isNotEmpty() }?.also { bytes ->
                        downloadedBytes.addAndGet(bytes.size.toLong())
                    }
                }
            } catch (_: Exception) {
                null
            }
        }

        private suspend fun saveBytesAsWebp(
            speciesId: String,
            bytes: ByteArray,
        ): File? {
            val bitmap = decodeSampledBitmap(bytes) ?: return null
            val file = writeWebp(speciesId, bitmap)
            bitmap.recycle()
            return file
        }

        private fun decodeSampledBitmap(
            bytes: ByteArray,
            maxSide: Int = 1280,
        ): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            val width = bounds.outWidth.coerceAtLeast(1)
            val height = bounds.outHeight.coerceAtLeast(1)
            while (width / sample > maxSide || height / sample > maxSide) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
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
                        // Не пишем путь в Room: иначе observeAllOrdered пересобирает весь справочник.
                        outFile
                    }
                }
            } catch (_: Exception) {
                outFile.delete()
                null
            }
        }
    }
