package com.wingmark.core.birdnet

import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody

/**
 * Online Sound ID: multipart upload to `POST {baseUrl}/v1/analyze`.
 *
 * @see docs/INTEGRATIONS.md §2
 */
class HttpSoundIdClient(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String,
    private val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    private val retryDelayMs: Long = DEFAULT_RETRY_DELAY_MS,
) : SoundIdClient {
    init {
        require(baseUrl.isNotBlank()) { "Sound ID base URL must not be blank." }
    }

    override suspend fun analyze(
        audioFile: File,
        geoHint: GeoHint?,
    ): SoundIdAnalyzeResult {
        require(audioFile.isFile) { "Audio file missing: ${audioFile.path}" }
        val analyzeUrl = resolveAnalyzeUrl(baseUrl)
        val requestBody = buildMultipartBody(audioFile, geoHint)
        val request =
            Request
                .Builder()
                .url(analyzeUrl)
                .post(requestBody)
                .build()

        var lastFailure: SoundIdAnalyzeResult.Failure? = null
        repeat(maxAttempts.coerceAtLeast(1)) { attempt ->
            if (attempt > 0) {
                delay(retryDelayMs * attempt)
            }
            when (val outcome = executeOnce(request)) {
                is SoundIdAnalyzeResult.Success -> return outcome
                is SoundIdAnalyzeResult.Failure -> {
                    lastFailure = outcome
                    if (!outcome.isRetryable || attempt >= maxAttempts - 1) {
                        return outcome
                    }
                }
            }
        }
        return lastFailure ?: networkFailure("Не удалось отправить запись на распознавание.")
    }

    private suspend fun executeOnce(request: Request): SoundIdAnalyzeResult =
        withContext(Dispatchers.IO) {
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    when {
                        response.isSuccessful -> SoundIdResponseParser.parse(bodyText)
                        response.code == 413 ->
                            SoundIdAnalyzeResult.Failure(
                                kind = SoundIdAnalyzeResult.Failure.Kind.PayloadTooLarge,
                                message = "Запись слишком большая для отправки на сервер.",
                            )
                        response.code == 503 ->
                            SoundIdAnalyzeResult.Failure(
                                kind = SoundIdAnalyzeResult.Failure.Kind.ServiceUnavailable,
                                message = "Сервис распознавания временно недоступен.",
                            )
                        else ->
                            SoundIdAnalyzeResult.Failure(
                                kind = SoundIdAnalyzeResult.Failure.Kind.Http,
                                message =
                                    "Ошибка сервера (${response.code}). " +
                                        response.message.ifBlank { "Повторите позже." },
                            )
                    }
                }
            } catch (_: SocketTimeoutException) {
                networkFailure("Сервер слишком долго не отвечал. Попробуйте ещё раз.")
            } catch (_: IOException) {
                networkFailure("Не удалось связаться с сервером. Проверьте интернет.")
            }
        }

    companion object {
        const val ANALYZE_PATH = "/v1/analyze"
        const val DEFAULT_MAX_ATTEMPTS = 2
        const val DEFAULT_RETRY_DELAY_MS = 1_000L

        fun defaultOkHttpClient(): OkHttpClient =
            OkHttpClient
                .Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()

        fun resolveAnalyzeUrl(baseUrl: String): String {
            val trimmed = baseUrl.trim().trimEnd('/')
            return trimmed + ANALYZE_PATH
        }

        internal fun buildMultipartBody(
            audioFile: File,
            geoHint: GeoHint?,
        ): MultipartBody {
            val mediaType = audioMediaType(audioFile)
            val builder =
                MultipartBody
                    .Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                        "audio",
                        audioFile.name,
                        audioFile.asRequestBody(mediaType),
                    )
            geoHint?.latitude?.let { builder.addFormDataPart("lat", it.toString()) }
            geoHint?.longitude?.let { builder.addFormDataPart("lng", it.toString()) }
            geoHint?.weekOfYear?.let { builder.addFormDataPart("week_of_year", it.toString()) }
            return builder.build()
        }

        private fun audioMediaType(file: File) =
            when (file.extension.lowercase()) {
                "flac" -> "audio/flac".toMediaType()
                "wav" -> "audio/wav".toMediaType()
                else -> "application/octet-stream".toMediaType()
            }

        private fun networkFailure(message: String): SoundIdAnalyzeResult.Failure =
            SoundIdAnalyzeResult.Failure(
                kind = SoundIdAnalyzeResult.Failure.Kind.Network,
                message = message,
            )
    }
}

private val SoundIdAnalyzeResult.Failure.isRetryable: Boolean
    get() =
        kind == SoundIdAnalyzeResult.Failure.Kind.ServiceUnavailable ||
            kind == SoundIdAnalyzeResult.Failure.Kind.Network
