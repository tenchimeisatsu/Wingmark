package com.wingmark.app.update

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File

class UpdateApkDownloaderTest {
    private lateinit var server: MockWebServer
    private lateinit var downloader: UpdateApkDownloader

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        downloader =
            UpdateApkDownloader(OkHttpClient()).apply {
                urlAllowed = { true }
            }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun download_writesFileAndChecksDigest() =
        runTest {
            val bytes = byteArrayOf(1, 2, 3, 4)
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(Buffer().write(bytes)),
            )
            val destination = File.createTempFile("wingmark-update", ".apk")
            try {
                downloader.download(
                    release =
                        sampleRelease(
                            url = server.url("/wingmark-release.apk").toString(),
                            sha256 = "9f64a747e1b97f131fabb6b447296c9b6f0201e79fb3c5356e6c77e89b6a806a",
                        ),
                    destination = destination,
                )
                assertTrue(destination.isFile)
                assertEquals(4, destination.length())
            } finally {
                destination.delete()
            }
        }

    @Test
    fun download_rejectsDigestMismatch() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(Buffer().write(byteArrayOf(9))),
            )
            val destination = File.createTempFile("wingmark-update", ".apk")
            try {
                try {
                    downloader.download(
                        release =
                            sampleRelease(
                                url = server.url("/wingmark-release.apk").toString(),
                                sha256 = "00".repeat(32),
                            ),
                        destination = destination,
                    )
                    fail("ожидали IntegrityFailed")
                } catch (_: AppUpdateException.IntegrityFailed) {
                }
            } finally {
                destination.delete()
            }
        }

    @Test
    fun download_rejectsUntrustedUrl() =
        runTest {
            downloader.urlAllowed = GitHubDownloadHosts::isAllowed
            val destination = File.createTempFile("wingmark-update", ".apk")
            try {
                try {
                    downloader.download(
                        release =
                            sampleRelease(
                                url = "https://evil.example/wingmark-release.apk",
                                sha256 = null,
                            ),
                        destination = destination,
                    )
                    fail("ожидали UntrustedDownload")
                } catch (_: AppUpdateException.UntrustedDownload) {
                }
            } finally {
                destination.delete()
            }
        }

    private fun sampleRelease(
        url: String,
        sha256: String?,
    ): GitHubRelease =
        GitHubRelease(
            tagName = "v1.0.4",
            versionName = "1.0.4",
            title = "Wingmark 1.0.4",
            notes = "",
            apkFileName = "wingmark-release.apk",
            apkDownloadUrl = url,
            apkSizeBytes = 4L,
            apkSha256 = sha256,
        )
}
