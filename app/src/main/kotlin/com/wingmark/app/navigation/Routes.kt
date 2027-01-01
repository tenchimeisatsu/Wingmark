package com.wingmark.app.navigation

object Routes {
    const val FIELD = "field"
    const val FIELD_HOME = "field/home"
    const val SOUND_RECORD = "field/sound-record"
    const val SOUND_RESULTS = "field/sound-results"
    const val MANUAL_WIZARD = "field/manual-wizard"

    const val CATALOG = "catalog"
    const val CATALOG_LIST = "catalog/list"

    const val JOURNAL = "journal"
    const val JOURNAL_FEED = "journal/feed"

    const val MORE = "more"
    const val MORE_CATALOG = "more/catalog"
    const val MORE_SETTINGS = "more/settings"
    const val MORE_ABOUT = "more/about"
    const val MORE_PRIVACY = "more/privacy"
    const val MORE_EXPORT = "more/export"
    const val MORE_IMPORT = "more/import"
    const val MORE_UPDATE = "more/update"

    const val SPECIES_DETAIL = "species/{speciesId}?photosOnly={photosOnly}"
    const val LOG_SIGHTING =
        "sighting/new/{speciesId}?audio={audio}&confidence={confidence}&source={source}"
    const val EDIT_SIGHTING = "sighting/edit/{sightingId}"
    const val MAP_PICK = "sighting/map-pick"
    const val SIGHTING_DETAIL = "sighting/{sightingId}"

    fun speciesDetail(
        speciesId: String,
        photosOnly: Boolean = false,
    ): String =
        if (photosOnly) {
            "species/$speciesId?photosOnly=true"
        } else {
            "species/$speciesId"
        }

    fun logSighting(
        speciesId: String,
        audioFilePath: String? = null,
        confidence: Float? = null,
        source: String = "manual",
    ): String {
        val audio = android.net.Uri.encode(audioFilePath.orEmpty())
        val conf = confidence?.toString().orEmpty()
        return "sighting/new/$speciesId?audio=$audio&confidence=$conf&source=$source"
    }

    fun editSighting(sightingId: String): String = "sighting/edit/$sightingId"

    fun sightingDetail(sightingId: String): String = "sighting/$sightingId"
}
