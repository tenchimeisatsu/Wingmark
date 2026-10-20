package com.wingmark.app.catalog

sealed class CatalogPackException(message: String) : Exception(message) {
    class DownloadFailed(detail: String) : CatalogPackException(detail)

    class Sha256Mismatch(
        val expected: String,
        val actual: String,
    ) : CatalogPackException("SHA-256 mismatch")

    data object Sha256NotConfigured : CatalogPackException("Catalog pack SHA-256 is not configured")

    data object UrlNotConfigured : CatalogPackException("Catalog pack URL is not configured")

    data object NoNetwork : CatalogPackException("No network connection")
}
