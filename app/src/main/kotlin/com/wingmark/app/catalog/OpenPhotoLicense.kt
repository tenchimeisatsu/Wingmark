package com.wingmark.app.catalog

/** Открытые лицензии, при которых фото можно показать вместе с автором. */
object OpenPhotoLicense {
    fun isAllowed(
        license: String,
        author: String,
    ): Boolean {
        if (author.isBlank()) return false
        val normalized = normalize(license)
        if (normalized.isEmpty()) return false
        if (normalized.contains("nc") || normalized.contains("nd")) return false
        if (normalized.contains("allrightsreserved") || normalized.contains("copyright")) return false
        return normalized == "cc0" ||
            normalized == "cczero" ||
            normalized == "pd" ||
            normalized.contains("publicdomain") ||
            normalized.startsWith("ccby")
    }

    private fun normalize(license: String): String =
        license
            .lowercase()
            .replace("licence", "license")
            .replace(Regex("[^a-z0-9]+"), "")
}
