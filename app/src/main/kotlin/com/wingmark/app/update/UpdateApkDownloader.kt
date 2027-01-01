package com.wingmark.app.update

import com.wingmark.app.BuildConfig
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.coroutines.coroutineContext

@Singleton
class UpdateApkDownloader
    @Inject
    constructor(
        private val okHttpClient: OkHttpClient,
    ) {
        internal var urlAllowed: (String) -> Boolean = GitHubDownloadHosts::isAllowed

        suspend fun download(
            release: GitHubRelease,
            destination: File,
            onProgress: (bytesRead: Long, contentLength: Long?) -> Unit = { _, _ -> },
        ) = withContext(Dispatchers.IO) {
            if (!urlAllowed(release.apkDownloadUrl)) {
                throw AppUpdateException.UntrustedDownload
            }
            val request =
                Request.Builder()
                    .url(release.apkDownloadUrl)
                    .get()
                    .header("Accept", "application/octet-stream")
                    .header("User-Agent", userAgent())
                    .build()
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val finalUrl = response.request.url.toString()
                    if (!urlAllowed(finalUrl)) {
                        throw AppUpdateException.UntrustedDownload
                    }
                    if (!response.isSuccessful) {
                        throw AppUpdateException.DownloadFailed(
                            "Не удалось скачать обновление. Попробуйте ещё раз.",
                        )
                    }
                    val body =
                        response.body
                            ?: throw AppUpdateException.DownloadFailed(
                                "Не удалось скачать обновление. Попробуйте ещё раз.",
                            )
                    val contentLength =
                        body.contentLength().takeIf { it >= 0 }
                            ?: release.apkSizeBytes.takeIf { it > 0 }
                    if (contentLength != null && contentLength > MAX_APK_BYTES) {
                        throw AppUpdateException.DownloadFailed("Файл обновления слишком большой.")
                    }
                    destination.parentFile?.mkdirs()
                    val temp = File(destination.parentFile, "${destination.name}.part")
                    try {
                        body.byteStream().use { input ->
                            temp.outputStream().use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                var total = 0L
                                while (true) {
                                    coroutineContext.ensureActive()
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    total += read
                                    if (total > MAX_APK_BYTES) {
                                        throw AppUpdateException.DownloadFailed(
                                            "Файл обновления слишком большой.",
                                        )
                                    }
                                    output.write(buffer, 0, read)
                                    onProgress(total, contentLength)
                                }
                            }
                        }
                        if (destination.exists()) {
                            destination.delete()
                        }
                        if (!temp.renameTo(destination)) {
                            temp.copyTo(destination, overwrite = true)
                            temp.delete()
                        }
                    } catch (error: Exception) {
                        temp.delete()
                        destination.delete()
                        throw error
                    }
                }
            } catch (error: AppUpdateException) {
                throw error
            } catch (_: IOException) {
                destination.delete()
                throw AppUpdateException.DownloadFailed(
                    "Не удалось скачать обновление. Проверьте сеть и попробуйте ещё раз.",
                )
            }
            val expected = release.apkSha256
            if (expected != null) {
                verifySha256(destination, expected)
            }
        }

        fun verifySha256(
            file: File,
            expectedHex: String,
        ) {
            val normalized = expectedHex.trim().lowercase()
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual != normalized) {
                file.delete()
                throw AppUpdateException.IntegrityFailed
            }
        }

        private fun userAgent(): String =
            "Wingmark/${BuildConfig.VERSION_NAME} (Android; update download; https://github.com/tenchimeisatsu/Wingmark)"

        companion object {
            const val MAX_APK_BYTES = 80L * 1024L * 1024L
        }
    }
