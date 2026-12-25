package com.wingmark.app.catalog

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogPackDownloader
    @Inject
    constructor(
        private val okHttpClient: OkHttpClient,
    ) {
        suspend fun download(
            url: String,
            destination: File,
            onProgress: (bytesRead: Long, contentLength: Long?) -> Unit = { _, _ -> },
        ) = withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url).get().build()
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw CatalogPackException.DownloadFailed(
                        "Не удалось скачать файл. Попробуйте ещё раз.",
                    )
                }
                val body = response.body ?: throw CatalogPackException.DownloadFailed("Не удалось скачать файл. Попробуйте ещё раз.")
                val contentLength = body.contentLength().takeIf { it >= 0 }
                destination.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    destination.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            total += read
                            onProgress(total, contentLength)
                        }
                    }
                }
            }
        }

        fun verifySha256(
            file: File,
            expectedHex: String,
        ) {
            val normalized = expectedHex.trim().lowercase()
            if (normalized.isEmpty()) {
                throw CatalogPackException.Sha256NotConfigured
            }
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
                throw CatalogPackException.Sha256Mismatch(expected = normalized, actual = actual)
            }
        }
    }
