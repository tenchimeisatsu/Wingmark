package com.wingmark.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GitHubReleaseParserTest {
    @Test
    fun parseLatest_readsPreferredApkAndDigest() {
        val release = GitHubReleaseParser.parseLatest(sampleReleaseJson())
        assertEquals("v1.0.4", release.tagName)
        assertEquals("1.0.4", release.versionName)
        assertEquals("wingmark-release.apk", release.apkFileName)
        assertEquals(
            "https://github.com/tenchimeisatsu/Wingmark/releases/download/v1.0.4/wingmark-release.apk",
            release.apkDownloadUrl,
        )
        assertEquals(14277159L, release.apkSizeBytes)
        assertEquals(
            "09663d55f3109524d0d44b7f816376697ef2e450114b2a2916ef0a42e9e3dbdd",
            release.apkSha256,
        )
    }

    @Test
    fun parseLatest_rejectsDraft() {
        assertThrows(AppUpdateException.NoPublishedRelease::class.java) {
            GitHubReleaseParser.parseLatest(sampleReleaseJson(draft = true))
        }
    }

    @Test
    fun parseLatest_requiresApkAsset() {
        val json =
            """
            {
              "tag_name": "v1.0.4",
              "name": "Wingmark 1.0.4",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "notes.txt",
                  "browser_download_url": "https://github.com/tenchimeisatsu/Wingmark/releases/download/v1.0.4/notes.txt",
                  "size": 12
                }
              ]
            }
            """.trimIndent()
        assertThrows(AppUpdateException.ApkMissing::class.java) {
            GitHubReleaseParser.parseLatest(json)
        }
    }

    @Test
    fun parseLatest_rejectsForeignDownloadHost() {
        val json =
            sampleReleaseJson(
                downloadUrl = "https://evil.example/wingmark-release.apk",
            )
        assertThrows(AppUpdateException.UntrustedDownload::class.java) {
            GitHubReleaseParser.parseLatest(json)
        }
    }

    @Test
    fun parseSha256_acceptsGitHubDigest() {
        assertEquals(
            "09663d55f3109524d0d44b7f816376697ef2e450114b2a2916ef0a42e9e3dbdd",
            GitHubReleaseParser.parseSha256(
                "sha256:09663d55f3109524d0d44b7f816376697ef2e450114b2a2916ef0a42e9e3dbdd",
            ),
        )
        assertNull(GitHubReleaseParser.parseSha256("md5:abcd"))
        assertNull(GitHubReleaseParser.parseSha256(""))
    }

    private fun sampleReleaseJson(
        draft: Boolean = false,
        downloadUrl: String =
            "https://github.com/tenchimeisatsu/Wingmark/releases/download/v1.0.4/wingmark-release.apk",
    ): String =
        """
        {
          "tag_name": "v1.0.4",
          "name": "Wingmark 1.0.4",
          "draft": $draft,
          "prerelease": false,
          "body": "Wingmark 1.0.4",
          "assets": [
            {
              "name": "wingmark-release.apk",
              "browser_download_url": "$downloadUrl",
              "size": 14277159,
              "digest": "sha256:09663d55f3109524d0d44b7f816376697ef2e450114b2a2916ef0a42e9e3dbdd"
            }
          ]
        }
        """.trimIndent()
}
