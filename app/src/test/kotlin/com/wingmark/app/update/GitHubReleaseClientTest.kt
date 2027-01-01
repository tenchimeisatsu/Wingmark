package com.wingmark.app.update

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class GitHubReleaseClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: GitHubReleaseClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client =
            GitHubReleaseClient(OkHttpClient()).apply {
                apiBaseUrl = server.url("/").toString()
                webBaseUrl = server.url("/").toString()
            }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun fetchLatest_parsesPublicRelease() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(sampleReleaseJson()),
            )

            val release = client.fetchLatest()
            assertEquals("1.0.4", release.versionName)
            val request = server.takeRequest()
            assertEquals("/repos/tenchimeisatsu/Wingmark/releases/latest", request.path)
            assertEquals("application/vnd.github+json", request.getHeader("Accept"))
            assertTrue(request.getHeader("User-Agent").orEmpty().startsWith("Wingmark/"))
            assertEquals(1, server.requestCount)
        }

    @Test
    fun fetchLatest_mapsNotFoundToUnavailable() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))
            try {
                client.fetchLatest()
                fail("ожидали ReleasesUnavailable")
            } catch (error: AppUpdateException.ReleasesUnavailable) {
                assertEquals("Релизы недоступны", error.message)
            }
            assertEquals(1, server.requestCount)
        }

    @Test
    fun fetchLatest_fallsBackToGitHubWebWhenApiRateLimited() =
        runTest {
            server.dispatcher =
                object : Dispatcher() {
                    override fun dispatch(request: RecordedRequest): MockResponse =
                        when (request.path) {
                            "/repos/tenchimeisatsu/Wingmark/releases/latest" ->
                                MockResponse()
                                    .setResponseCode(403)
                                    .setHeader("x-ratelimit-remaining", "0")
                                    .setBody("""{"message":"API rate limit exceeded"}""")
                            "/tenchimeisatsu/Wingmark/releases/latest" ->
                                MockResponse()
                                    .setResponseCode(302)
                                    .setHeader(
                                        "Location",
                                        server.url("/tenchimeisatsu/Wingmark/releases/tag/v1.1.0").toString(),
                                    )
                            else -> MockResponse().setResponseCode(404)
                        }
                }

            val release = client.fetchLatest()
            assertEquals("1.1.0", release.versionName)
            assertEquals("v1.1.0", release.tagName)
            assertEquals(
                "https://github.com/tenchimeisatsu/Wingmark/releases/download/v1.1.0/wingmark-release.apk",
                release.apkDownloadUrl,
            )
            assertEquals(2, server.requestCount)
        }

    @Test
    fun fetchLatest_doesNotTreatOtherForbiddenAsRateLimit() =
        runTest {
            server.dispatcher =
                object : Dispatcher() {
                    override fun dispatch(request: RecordedRequest): MockResponse =
                        when (request.path) {
                            "/repos/tenchimeisatsu/Wingmark/releases/latest" ->
                                MockResponse()
                                    .setResponseCode(403)
                                    .setHeader("x-ratelimit-remaining", "41")
                                    .setBody(
                                        "Request forbidden by administrative rules. Please make sure your request has a User-Agent header.",
                                    )
                            else -> MockResponse().setResponseCode(500)
                        }
                }

            try {
                client.fetchLatest()
                fail("ожидали DownloadFailed")
            } catch (error: AppUpdateException.DownloadFailed) {
                assertEquals("Не удалось проверить обновления. Попробуйте ещё раз.", error.detail)
                assertFalse(error.detail.contains("ограничил"))
            }
        }

    @Test
    fun fetchLatest_keepsRateLimitMessageWhenFallbackAlsoFails() =
        runTest {
            server.dispatcher =
                object : Dispatcher() {
                    override fun dispatch(request: RecordedRequest): MockResponse =
                        when (request.path) {
                            "/repos/tenchimeisatsu/Wingmark/releases/latest" ->
                                MockResponse()
                                    .setResponseCode(429)
                                    .setBody("""{"message":"You have exceeded a secondary rate limit"}""")
                            else -> MockResponse().setResponseCode(503)
                        }
                }

            try {
                client.fetchLatest()
                fail("ожидали DownloadFailed")
            } catch (error: AppUpdateException.DownloadFailed) {
                assertEquals("GitHub временно ограничил запросы. Попробуйте позже.", error.detail)
            }
            assertEquals(2, server.requestCount)
        }

    @Test
    fun isRateLimited_distinguishesPrimaryLimitFromOtherForbidden() {
        val limited =
            GitHubReleaseClient.isRateLimited(
                code = 403,
                headers = okhttp3.Headers.headersOf("x-ratelimit-remaining", "0"),
                body = """{"message":"API rate limit exceeded"}""",
            )
        val forbidden =
            GitHubReleaseClient.isRateLimited(
                code = 403,
                headers = okhttp3.Headers.headersOf("x-ratelimit-remaining", "17"),
                body = "Request forbidden by administrative rules.",
            )
        assertTrue(limited)
        assertFalse(forbidden)
    }

    private fun sampleReleaseJson(): String =
        """
        {
          "tag_name": "v1.0.4",
          "name": "Wingmark 1.0.4",
          "draft": false,
          "prerelease": false,
          "body": "notes",
          "assets": [
            {
              "name": "wingmark-release.apk",
              "browser_download_url": "https://github.com/tenchimeisatsu/Wingmark/releases/download/v1.0.4/wingmark-release.apk",
              "size": 10,
              "digest": "sha256:09663d55f3109524d0d44b7f816376697ef2e450114b2a2916ef0a42e9e3dbdd"
            }
          ]
        }
        """.trimIndent()
}
