package com.wingmark.core.birdnet

import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody

/**
 * Бесплатное распознавание: POST multipart `file` на WildEcho `/v1/identify`.
 * Ключ API не нужен. Публичный сервер ограничивает частоту запросов; ошибки показываются честно.
 */
class WildEchoSoundIdClient(
    private val okHttpClient: OkHttpClient,
    private val identifyUrl: String = DEFAULT_IDENTIFY_URL,
    private val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    private val retryDelayMs: Long = DEFAULT_RETRY_DELAY_MS,
) : SoundIdClient {
    override suspend fun analyze(
        audioFile: File,
        geoHint: GeoHint?,
    ): SoundIdAnalyzeResult {
        require(audioFile.isFile) { "Audio file missing: ${audioFile.path}" }
        val request =
            Request
                .Builder()
                .url(identifyUrl)
                .header("User-Agent", USER_AGENT)
                .post(buildMultipartBody(audioFile))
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
                        response.isSuccessful -> WildEchoResponseParser.parse(bodyText)
                        response.code == 413 ->
                            SoundIdAnalyzeResult.Failure(
                                kind = SoundIdAnalyzeResult.Failure.Kind.PayloadTooLarge,
                                message = "Запись слишком большая для отправки на сервер.",
                            )
                        response.code == 429 ->
                            SoundIdAnalyzeResult.Failure(
                                kind = SoundIdAnalyzeResult.Failure.Kind.ServiceUnavailable,
                                message = "Сервис распознавания ограничил частоту запросов. Подождите и повторите.",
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
        const val DEFAULT_IDENTIFY_URL = "https://wildecho.arunrajiah.com/v1/identify"
        const val DEFAULT_MAX_ATTEMPTS = 2
        const val DEFAULT_RETRY_DELAY_MS = 1_000L
        const val USER_AGENT = "Wingmark/1.0 (personal birdwatching; Android)"

        fun defaultOkHttpClient(): OkHttpClient =
            OkHttpClient
                .Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()

        internal fun buildMultipartBody(audioFile: File): MultipartBody {
            val mediaType =
                when (audioFile.extension.lowercase()) {
                    "flac" -> "audio/flac".toMediaType()
                    "wav" -> "audio/wav".toMediaType()
                    "mp3" -> "audio/mpeg".toMediaType()
                    "ogg" -> "audio/ogg".toMediaType()
                    else -> "application/octet-stream".toMediaType()
                }
            return MultipartBody
                .Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    audioFile.name,
                    audioFile.asRequestBody(mediaType),
                )
                .build()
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
