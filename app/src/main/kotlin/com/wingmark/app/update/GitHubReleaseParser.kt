package com.wingmark.app.update

import org.json.JSONObject

object GitHubReleaseParser {
    fun parseLatest(json: String): GitHubRelease {
        val root = JSONObject(json)
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) {
            throw AppUpdateException.NoPublishedRelease
        }
        val tagName = root.optString("tag_name").trim()
        if (tagName.isEmpty()) {
            throw AppUpdateException.NoPublishedRelease
        }
        val versionName = AppVersion.normalize(tagName)
        if (versionName.isEmpty()) {
            throw AppUpdateException.NoPublishedRelease
        }
        val assets = root.optJSONArray("assets") ?: throw AppUpdateException.ApkMissing
        var chosen: JSONObject? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name").trim()
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            if (name.equals(PREFERRED_APK_NAME, ignoreCase = true)) {
                chosen = asset
                break
            }
            if (chosen == null) {
                chosen = asset
            }
        }
        val apk = chosen ?: throw AppUpdateException.ApkMissing
        val downloadUrl = apk.optString("browser_download_url").trim()
        if (downloadUrl.isEmpty() || !GitHubDownloadHosts.isAllowed(downloadUrl)) {
            throw AppUpdateException.UntrustedDownload
        }
        val notes = root.optString("body").trim()
        return GitHubRelease(
            tagName = tagName,
            versionName = versionName,
            title = root.optString("name").trim().ifEmpty { "Wingmark $versionName" },
            notes = notes,
            apkFileName = apk.optString("name").trim().ifEmpty { PREFERRED_APK_NAME },
            apkDownloadUrl = downloadUrl,
            apkSizeBytes = apk.optLong("size", 0L).coerceAtLeast(0L),
            apkSha256 = parseSha256(apk.optString("digest")),
        )
    }

    internal fun parseSha256(digest: String?): String? {
        val value = digest?.trim().orEmpty()
        if (value.isEmpty()) return null
        val hex =
            if (value.startsWith("sha256:", ignoreCase = true)) {
                value.substringAfter(':')
            } else {
                value
            }.trim().lowercase()
        return hex.takeIf { it.length == 64 && it.all { char -> char in HEX } }
    }

    internal const val PREFERRED_APK_NAME = "wingmark-release.apk"
    private val HEX = ('0'..'9') + ('a'..'f')
}
