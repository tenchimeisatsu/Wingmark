package com.wingmark.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubDownloadHostsTest {
    @Test
    fun allowsGitHubHttpsHosts() {
        assertTrue(
            GitHubDownloadHosts.isAllowed(
                "https://github.com/tenchimeisatsu/Wingmark/releases/download/v1.0.4/wingmark-release.apk",
            ),
        )
        assertTrue(
            GitHubDownloadHosts.isAllowed(
                "https://objects.githubusercontent.com/github-production-release-asset/file.apk",
            ),
        )
        assertTrue(
            GitHubDownloadHosts.isAllowed(
                "https://release-assets.githubusercontent.com/github-production-release-asset/file.apk",
            ),
        )
    }

    @Test
    fun rejectsHttpAndForeignHosts() {
        assertFalse(
            GitHubDownloadHosts.isAllowed(
                "http://github.com/tenchimeisatsu/Wingmark/releases/download/v1.0.4/wingmark-release.apk",
            ),
        )
        assertFalse(GitHubDownloadHosts.isAllowed("https://evil.example/wingmark-release.apk"))
        assertFalse(GitHubDownloadHosts.isAllowed("https://github.com.evil.example/file.apk"))
    }
}
