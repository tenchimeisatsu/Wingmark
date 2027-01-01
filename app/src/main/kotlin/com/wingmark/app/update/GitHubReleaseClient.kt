package com.wingmark.app.update

import com.wingmark.app.BuildConfig
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class GitHubReleaseClient
    @Inject
    constructor(
        private val okHttpClient: OkHttpClient,
    ) {
        internal var apiBaseUrl: String = DEFAULT_API_BASE_URL
        internal var owner: String = REPO_OWNER
        internal var repo: String = REPO_NAME

        suspend fun fetchLatest(): GitHubRelease =
            withContext(Dispatchers.IO) {
                val url = "${apiBaseUrl.trimEnd('/')}/repos/$owner/$repo/releases/latest"
                val request =
                    Request.Builder()
                        .url(url)
                        .get()
                        .cacheControl(CacheControl.FORCE_NETWORK)
                        .header("Accept", "application/vnd.github+json")
                        .header("X-GitHub-Api-Version", "2022-11-28")
                        .header("User-Agent", userAgent())
                        .build()
                try {
                    okHttpClient.newCall(request).execute().use { response ->
                        when (response.code) {
                            404 -> throw AppUpdateException.ReleasesUnavailable
                            403, 429 -> throw AppUpdateException.DownloadFailed(
                                "GitHub временно ограничил запросы. Попробуйте позже.",
                            )
                            !in 200..299 -> throw AppUpdateException.DownloadFailed(
                                "Не удалось проверить обновления. Попробуйте ещё раз.",
                            )
                        }
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) {
                            throw AppUpdateException.NoPublishedRelease
                        }
                        GitHubReleaseParser.parseLatest(body)
                    }
                } catch (error: AppUpdateException) {
                    throw error
                } catch (_: IOException) {
                    throw AppUpdateException.DownloadFailed(
                        "Не удалось проверить обновления. Проверьте сеть и попробуйте ещё раз.",
                    )
                }
            }

        private fun userAgent(): String =
            "Wingmark/${BuildConfig.VERSION_NAME} (Android; update check; https://github.com/tenchimeisatsu/Wingmark)"

        companion object {
            const val DEFAULT_API_BASE_URL = "https://api.github.com"
            const val REPO_OWNER = "tenchimeisatsu"
            const val REPO_NAME = "Wingmark"
        }
    }
