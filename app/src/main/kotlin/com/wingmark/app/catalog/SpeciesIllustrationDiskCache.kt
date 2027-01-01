package com.wingmark.app.catalog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.wingmark.core.database.dao.SpeciesDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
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
        private val remoteCache: SpeciesRemoteCache,
    ) {
        private val remotePhotoCache = ConcurrentHashMap<String, SpeciesPhoto>()
        private val resolveSemaphore = Semaphore(3)
        private val resolveLocks = ConcurrentHashMap<String, Mutex>()
        private val downloadedBytes = AtomicLong(0)

        fun consumeDownloadedBytes(): Long = downloadedBytes.getAndSet(0)

        fun localImageFile(speciesId: String): File =
            File(imagesDir(), "$speciesId.webp")

        fun localCreditFile(speciesId: String): File =
            File(imagesDir(), "$speciesId.json")

        fun readCredit(speciesId: String): SpeciesPhoto? {
            val file = localCreditFile(speciesId)
            if (!file.isFile) return null
            val text = file.readText()
            if (!SpeciesPhotoSidecar.isCurrentSelection(text)) return null
            return SpeciesPhotoSidecar.fromJson(text)
        }

        fun hasLocalImage(speciesId: String): Boolean =
            localImageFile(speciesId).isFile && readCredit(speciesId)?.isCoverPhoto() == true

        suspend fun persistFromUrl(
            speciesId: String,
            photo: SpeciesPhoto,
            overwrite: Boolean = false,
        ): File? =
            withContext(Dispatchers.IO) {
                if (!photo.isCoverPhoto()) return@withContext null
                if (!overwrite && hasLocalImage(speciesId)) {
                    return@withContext localImageFile(speciesId)
                }
                val bytes = downloadBytes(photo.url) ?: return@withContext null
                val file = saveBytesAsWebp(speciesId, bytes) ?: return@withContext null
                writeCredit(speciesId, photo)
                file
            }

        fun peekRemotePhoto(scientificName: String): SpeciesPhoto? {
            val name = scientificName.trim()
            remotePhotoCache[name]?.takeIf { it.isCoverPhoto() }?.let { return it }
            return remoteCache.readCover(name)
        }

        fun rememberRemotePhoto(
            scientificName: String,
            photo: SpeciesPhoto,
        ) {
            val name = scientificName.trim()
            if (name.isNotEmpty() && photo.isCoverPhoto()) {
                remotePhotoCache[name] = photo
                remoteCache.writeCover(name, photo)
            }
        }

        suspend fun persistFromBitmap(
            speciesId: String,
            bitmap: Bitmap,
            photo: SpeciesPhoto,
        ): File? =
            withContext(Dispatchers.IO) {
                if (!photo.isCoverPhoto()) return@withContext null
                if (hasLocalImage(speciesId)) {
                    return@withContext localImageFile(speciesId)
                }
                val file = writeWebp(speciesId, bitmap) ?: return@withContext null
                writeCredit(speciesId, photo)
                file
            }

        suspend fun resolveRemotePhoto(
            scientificName: String,
            speciesId: String? = null,
        ): SpeciesPhoto? =
            withContext(Dispatchers.IO) {
                val name = scientificName.trim()
                if (name.isEmpty()) return@withContext null
                peekRemotePhoto(name)?.let { photo ->
                    remotePhotoCache[name] = photo
                    return@withContext photo
                }
                val lock = resolveLocks.getOrPut(name) { Mutex() }
                lock.withLock {
                    peekRemotePhoto(name)?.let { photo ->
                        remotePhotoCache[name] = photo
                        return@withLock photo
                    }
                    resolveSemaphore.withPermit {
                        peekRemotePhoto(name)?.let { photo ->
                            remotePhotoCache[name] = photo
                            return@withPermit photo
                        }
                        val commonNameRu = speciesId?.let { speciesDao.getById(it)?.commonNameRu }
                        val photos =
                            illustrationSource.fetchGallery(
                                scientificName = name,
                                limit = 5,
                                commonNameRu = commonNameRu,
                            )
                        if (photos.isNotEmpty()) {
                            remoteCache.writeGallery(name, photos)
                        }
                        val photo = photos.coverPhoto()
                        if (photo != null && photo.isCoverPhoto()) {
                            remotePhotoCache[name] = photo
                            remoteCache.writeCover(name, photo)
                            photo
                        } else {
                            null
                        }
                    }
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
                val photo = resolveRemotePhoto(scientificName, speciesId) ?: return@withContext null
                persistFromUrl(speciesId, photo, overwrite = true)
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
                file.isFile &&
                    file.extension.equals("webp", ignoreCase = true) &&
                    hasLocalImage(file.nameWithoutExtension)
            } ?: 0

        private fun writeCredit(
            speciesId: String,
            photo: SpeciesPhoto,
        ) {
            localCreditFile(speciesId).writeText(SpeciesPhotoSidecar.toJson(photo))
        }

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
