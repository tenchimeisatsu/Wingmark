package com.wingmark.app.catalog

sealed class CatalogPackException(message: String) : Exception(message) {
    class DownloadFailed(detail: String) : CatalogPackException(detail)

    class Sha256Mismatch(
        val expected: String,
        val actual: String,
    ) : CatalogPackException("Файл скачался с ошибкой")

    data object Sha256NotConfigured : CatalogPackException("Не удалось начать загрузку")

    data object UrlNotConfigured : CatalogPackException("Не удалось начать загрузку")

    data object NoNetwork : CatalogPackException("Нет интернета")
}
