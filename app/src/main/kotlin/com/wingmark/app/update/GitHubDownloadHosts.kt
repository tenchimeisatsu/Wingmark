package com.wingmark.app.update

import java.net.URI

object GitHubDownloadHosts {
    fun isAllowed(url: String): Boolean {
        val uri =
            runCatching { URI(url.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host in EXACT_HOSTS || ALLOWED_SUFFIXES.any { suffix -> host.endsWith(suffix) }
    }

    private val EXACT_HOSTS =
        setOf(
            "github.com",
            "api.github.com",
        )

    private val ALLOWED_SUFFIXES =
        listOf(
            ".github.com",
            ".githubusercontent.com",
        )
}
