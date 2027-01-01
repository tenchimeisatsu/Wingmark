package com.wingmark.app.update

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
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
                    .setBody(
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
                        """.trimIndent(),
                    ),
            )

            val release = client.fetchLatest()
            assertEquals("1.0.4", release.versionName)
            val request = server.takeRequest()
            assertEquals("/repos/tenchimeisatsu/Wingmark/releases/latest", request.path)
            assertEquals("application/vnd.github+json", request.getHeader("Accept"))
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
        }
}
