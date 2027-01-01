package com.wingmark.app.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Сжатые JPEG своих фото встречи в закрытой папке приложения. */
@Singleton
class SightingPhotoStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun photosRoot(): File = File(context.filesDir, PHOTOS_DIR).apply { mkdirs() }

        fun sightingDir(sightingId: String): File =
            File(photosRoot(), safeSegment(sightingId)).apply { mkdirs() }

        fun cameraCaptureDir(): File = File(context.cacheDir, CAMERA_DIR).apply { mkdirs() }

        fun createCameraCaptureFile(): File =
            File(cameraCaptureDir(), "capture-${UUID.randomUUID()}.jpg")

        suspend fun saveCompressedCopy(
            sightingId: String,
            photoId: String,
            source: Uri,
        ): File =
            withContext(Dispatchers.IO) {
                val target = File(sightingDir(sightingId), "${safeSegment(photoId)}.jpg")
                compressUriToJpeg(source, target)
                target
            }

        suspend fun saveCompressedCopy(
            sightingId: String,
            photoId: String,
            sourceFile: File,
        ): File =
            withContext(Dispatchers.IO) {
                val target = File(sightingDir(sightingId), "${safeSegment(photoId)}.jpg")
                compressFileToJpeg(sourceFile, target)
                target
            }

        fun deletePhotoFile(path: String) {
            runCatching { File(path).delete() }
        }

        fun deleteSightingPhotos(sightingId: String) {
            runCatching { File(photosRoot(), safeSegment(sightingId)).deleteRecursively() }
        }

        fun listPhotoFiles(sightingId: String): List<File> {
            val dir = File(photosRoot(), safeSegment(sightingId))
            if (!dir.isDirectory) return emptyList()
            return dir.listFiles()
                ?.filter { file -> file.isFile && file.extension.equals("jpg", ignoreCase = true) }
                ?.sortedBy { it.lastModified() }
                .orEmpty()
        }

        fun deleteAllPhotos() {
            runCatching { photosRoot().deleteRecursively() }
            photosRoot()
        }

        fun restorePhotoFile(
            sightingId: String,
            fileName: String,
            writer: (File) -> Unit,
        ): File {
            val safeName = safeFileName(fileName)
            val target = File(sightingDir(sightingId), safeName)
            writer(target)
            return target
        }

        private fun compressUriToJpeg(
            source: Uri,
            target: File,
        ) {
            val bitmap = decodeBitmap(source) ?: error("Не удалось прочитать фото.")
            try {
                writeJpeg(bitmap, target)
            } finally {
                bitmap.recycle()
            }
        }

        private fun compressFileToJpeg(
            source: File,
            target: File,
        ) {
            val bitmap = decodeBitmap(source) ?: error("Не удалось прочитать фото.")
            try {
                writeJpeg(bitmap, target)
            } finally {
                bitmap.recycle()
            }
        }

        private fun decodeBitmap(source: Uri): Bitmap? {
            return if (Build.VERSION.SDK_INT >= 28) {
                runCatching {
                    val decoded =
                        ImageDecoder.decodeBitmap(
                            ImageDecoder.createSource(context.contentResolver, source),
                        ) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.isMutableRequired = true
                            val maxSide = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
                            if (maxSide > MAX_SIDE_PX) {
                                val scale = MAX_SIDE_PX.toFloat() / maxSide.toFloat()
                                decoder.setTargetSize(
                                    (info.size.width * scale).toInt().coerceAtLeast(1),
                                    (info.size.height * scale).toInt().coerceAtLeast(1),
                                )
                            }
                        }
                    decoded
                }.getOrNull() ?: decodeBitmapWithFactory(source)
            } else {
                decodeBitmapWithFactory(source)
            }
        }

        private fun decodeBitmap(source: File): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            val sample = sampleSize(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeFile(source.absolutePath, options) ?: return null
            return applyExifRotation(decoded, source)
        }

        private fun decodeBitmapWithFactory(source: Uri): Bitmap? {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(source)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            val sample = sampleSize(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded =
                resolver.openInputStream(source)?.use { input ->
                    BitmapFactory.decodeStream(input, null, options)
                } ?: return null
            val orientation =
                resolver.openInputStream(source)?.use { input ->
                    ExifInterface(input).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            return rotateIfNeeded(decoded, orientation)
        }

        private fun applyExifRotation(
            bitmap: Bitmap,
            source: File,
        ): Bitmap {
            val orientation =
                runCatching {
                    ExifInterface(source.absolutePath).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            return rotateIfNeeded(bitmap, orientation)
        }

        private fun rotateIfNeeded(
            bitmap: Bitmap,
            orientation: Int,
        ): Bitmap {
            val degrees =
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            if (degrees == 0f) return scaleDown(bitmap)
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated =
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) {
                bitmap.recycle()
            }
            return scaleDown(rotated)
        }

        private fun scaleDown(bitmap: Bitmap): Bitmap {
            val maxSide = maxOf(bitmap.width, bitmap.height)
            if (maxSide <= MAX_SIDE_PX) return bitmap
            val scale = MAX_SIDE_PX.toFloat() / maxSide.toFloat()
            val scaled =
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            if (scaled != bitmap) {
                bitmap.recycle()
            }
            return scaled
        }

        private fun writeJpeg(
            bitmap: Bitmap,
            target: File,
        ) {
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                    error("Не удалось сохранить фото.")
                }
            }
        }

        private fun sampleSize(
            width: Int,
            height: Int,
        ): Int {
            var sample = 1
            var maxSide = maxOf(width, height).coerceAtLeast(1)
            while (maxSide / (sample * 2) >= MAX_SIDE_PX) {
                sample *= 2
            }
            return sample
        }

        companion object {
            const val PHOTOS_DIR = "sighting-photos"
            const val CAMERA_DIR = "camera"
            const val MAX_SIDE_PX = 1600
            const val JPEG_QUALITY = 82

            fun safeSegment(value: String): String {
                val cleaned = value.replace(Regex("[^A-Za-z0-9._-]"), "_")
                require(cleaned.isNotBlank() && cleaned != "." && cleaned != "..") {
                    "Некорректный идентификатор фото."
                }
                return cleaned
            }

            fun safeFileName(value: String): String {
                val name = File(value).name
                require(!name.contains("..") && name.isNotBlank()) {
                    "Некорректное имя файла фото."
                }
                return safeSegment(name)
            }
        }
    }
