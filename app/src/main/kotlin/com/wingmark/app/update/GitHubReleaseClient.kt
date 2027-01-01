package com.wingmark.app.update

import com.wingmark.app.BuildConfig
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class GitHubReleaseClient
    @Inject
    constructor(
        private val okHttpClient: OkHttpClient,
    ) {
        internal var apiBaseUrl: String = DEFAULT_API_BASE_URL
        internal var webBaseUrl: String = DEFAULT_WEB_BASE_URL
        internal var owner: String = REPO_OWNER
        internal var repo: String = REPO_NAME

        private val redirectlessClient: OkHttpClient by lazy {
            okHttpClient
                .newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
        }

        suspend fun fetchLatest(): GitHubRelease =
            withContext(Dispatchers.IO) {
                try {
                    fetchLatestFromApi()
                } catch (error: ApiRejected) {
                    try {
                        fetchLatestFromWeb()
                    } catch (fallback: AppUpdateException) {
                        throw fallbackForApiRejection(error, fallback)
                    } catch (_: IOException) {
                        throw fallbackForApiRejection(error, fallback = null)
                    }
                } catch (error: AppUpdateException) {
                    throw error
                } catch (_: IOException) {
                    throw AppUpdateException.DownloadFailed(
                        "Не удалось проверить обновления. Проверьте сеть и попробуйте ещё раз.",
                    )
                }
            }

        private fun fetchLatestFromApi(): GitHubRelease {
            val url = "${apiBaseUrl.trimEnd('/')}/repos/$owner/$repo/releases/latest"
            val request =
                Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", userAgent())
                    .build()
            okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when (response.code) {
                    404 -> throw AppUpdateException.ReleasesUnavailable
                    403, 429 -> throw ApiRejected(rateLimited = isRateLimited(response.code, response.headers, body))
                    !in 200..299 -> throw AppUpdateException.DownloadFailed(CHECK_FAILED)
                }
                if (body.isBlank()) {
                    throw AppUpdateException.NoPublishedRelease
                }
                return GitHubReleaseParser.parseLatest(body)
            }
        }

        private fun fetchLatestFromWeb(): GitHubRelease {
            val url = "${webBaseUrl.trimEnd('/')}/$owner/$repo/releases/latest"
            val request =
                Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "text/html")
                    .header("User-Agent", userAgent())
                    .build()
            redirectlessClient.newCall(request).execute().use { response ->
                when (response.code) {
                    404 -> throw AppUpdateException.ReleasesUnavailable
                    in REDIRECT_CODES -> {
                        val location = response.header("Location").orEmpty()
                        val tag = tagFromLatestRedirect(location)
                        if (tag != null) {
                            return releaseFromTag(tag)
                        }
                        if (isReleasesIndexRedirect(location)) {
                            throw AppUpdateException.NoPublishedRelease
                        }
                        throw AppUpdateException.DownloadFailed(CHECK_FAILED)
                    }
                    else -> throw AppUpdateException.DownloadFailed(CHECK_FAILED)
                }
            }
        }

        private fun releaseFromTag(tagName: String): GitHubRelease {
            val versionName = AppVersion.normalize(tagName)
            if (versionName.isEmpty()) {
                throw AppUpdateException.NoPublishedRelease
            }
            val downloadUrl =
                "https://github.com/$owner/$repo/releases/download/$tagName/${GitHubReleaseParser.PREFERRED_APK_NAME}"
            if (!GitHubDownloadHosts.isAllowed(downloadUrl)) {
                throw AppUpdateException.UntrustedDownload
            }
            return GitHubRelease(
                tagName = tagName,
                versionName = versionName,
                title = "Wingmark $versionName",
                notes = "",
                apkFileName = GitHubReleaseParser.PREFERRED_APK_NAME,
                apkDownloadUrl = downloadUrl,
                apkSizeBytes = 0L,
                apkSha256 = null,
            )
        }

        private fun tagFromLatestRedirect(location: String): String? {
            val uri = resolveRedirect(location) ?: return null
            if (!isTrustedWebHost(uri)) return null
            val parts = uri.path.orEmpty().trim('/').split('/')
            if (parts.size < 5) return null
            if (parts[0] != owner || parts[1] != repo) return null
            if (parts[2] != "releases" || parts[3] != "tag") return null
            return parts[4].takeIf { it.isNotBlank() }
        }

        private fun isReleasesIndexRedirect(location: String): Boolean {
            val uri = resolveRedirect(location) ?: return false
            if (!isTrustedWebHost(uri)) return false
            val parts = uri.path.orEmpty().trim('/').split('/')
            return parts.size == 3 &&
                parts[0] == owner &&
                parts[1] == repo &&
                parts[2] == "releases"
        }

        private fun resolveRedirect(location: String): URI? {
            val raw = location.trim()
            if (raw.isEmpty()) return null
            val parsed = runCatching { URI(raw) }.getOrNull() ?: return null
            if (parsed.isAbsolute) return parsed
            val base = runCatching { URI(webBaseUrl.trimEnd('/') + "/") }.getOrNull() ?: return null
            return runCatching { base.resolve(parsed) }.getOrNull()
        }

        private fun isTrustedWebHost(uri: URI): Boolean {
            val host = uri.host?.lowercase() ?: return false
            if (host == "github.com") return true
            val webHost =
                runCatching { URI(webBaseUrl).host?.lowercase() }.getOrNull()
            return webHost != null && host == webHost
        }

        private fun fallbackForApiRejection(
            error: ApiRejected,
            fallback: AppUpdateException?,
        ): AppUpdateException {
            if (fallback is AppUpdateException.NoPublishedRelease ||
                fallback is AppUpdateException.ReleasesUnavailable ||
                fallback is AppUpdateException.ApkMissing ||
                fallback is AppUpdateException.UntrustedDownload
            ) {
                return fallback
            }
            return if (error.rateLimited) {
                AppUpdateException.DownloadFailed(RATE_LIMITED)
            } else {
                AppUpdateException.DownloadFailed(CHECK_FAILED)
            }
        }

        private fun userAgent(): String =
            "Wingmark/${BuildConfig.VERSION_NAME} (Android; update check; https://github.com/tenchimeisatsu/Wingmark)"

        private class ApiRejected(
            val rateLimited: Boolean,
        ) : Exception()

        companion object {
            const val DEFAULT_API_BASE_URL = "https://api.github.com"
            const val DEFAULT_WEB_BASE_URL = "https://github.com"
            const val REPO_OWNER = "tenchimeisatsu"
            const val REPO_NAME = "Wingmark"

            private const val RATE_LIMITED = "GitHub временно ограничил запросы. Попробуйте позже."
            private const val CHECK_FAILED = "Не удалось проверить обновления. Попробуйте ещё раз."
            private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

            internal fun isRateLimited(
                code: Int,
                headers: Headers,
                body: String,
            ): Boolean {
                if (code == 429) return true
                if (headers["x-ratelimit-remaining"] == "0") return true
                return body.contains("rate limit", ignoreCase = true)
            }
        }
    }
