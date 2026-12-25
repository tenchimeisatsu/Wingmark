package com.wingmark.app.catalog

sealed class CatalogPackException(message: String) : Exception(message) {
    class DownloadFailed(detail: String) : CatalogPackException(detail)

    class Sha256Mismatch(
        val expected: String,
        val actual: String,
    ) : CatalogPackException("Контрольная сумма пакета не совпала")

    data object Sha256NotConfigured : CatalogPackException("SHA-256 пакета не настроен")

    data object UrlNotConfigured : CatalogPackException("URL пакета не настроен")

    data object NoNetwork : CatalogPackException("Нет подключения к интернету")
}
