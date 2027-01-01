package com.wingmark.app.catalog

import org.json.JSONObject

/** Автор и лицензия локального WebP. Без открытого кредита кадр не считается сохранённым. */
object SpeciesPhotoSidecar {
    const val SELECTION_VERSION = 5

    fun toJson(photo: SpeciesPhoto): String =
        JSONObject()
            .put("url", photo.url)
            .put("author", photo.author)
            .put("license", photo.license)
            .put("sourceName", photo.sourceName)
            .put("sourceUrl", photo.sourceUrl ?: "")
            .put("label", photo.label)
            .put("width", photo.width)
            .put("height", photo.height)
            .put("selectionVersion", SELECTION_VERSION)
            .toString()

    fun fromJson(text: String): SpeciesPhoto? {
        if (text.isBlank()) return null
        return runCatching {
            val root = JSONObject(text)
            SpeciesPhoto(
                url = root.optString("url"),
                author = root.optString("author"),
                license = root.optString("license"),
                sourceName = root.optString("sourceName"),
                sourceUrl = root.optString("sourceUrl").takeIf { it.isNotBlank() },
                label = root.optString("label"),
                width = root.optInt("width", 0),
                height = root.optInt("height", 0),
            ).takeIf { it.hasOpenCredit() }
        }.getOrNull()
    }

    fun isCurrentSelection(text: String): Boolean {
        if (text.isBlank()) return false
        return runCatching {
            JSONObject(text).optInt("selectionVersion", 0) >= SELECTION_VERSION
        }.getOrDefault(false)
    }
}
