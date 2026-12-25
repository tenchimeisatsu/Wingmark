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
    const val MORE_EXPORT = "more/export"
    const val MORE_IMPORT = "more/import"

    const val SPECIES_DETAIL = "species/{speciesId}"
    const val LOG_SIGHTING = "sighting/new/{speciesId}"
    const val SIGHTING_DETAIL = "sighting/{sightingId}"

    fun speciesDetail(speciesId: String): String = "species/$speciesId"

    fun logSighting(speciesId: String): String = "sighting/new/$speciesId"

    fun sightingDetail(sightingId: String): String = "sighting/$sightingId"
}
