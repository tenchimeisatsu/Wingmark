package com.wingmark.app.update

data class GitHubRelease(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val apkFileName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val apkSha256: String?,
)
