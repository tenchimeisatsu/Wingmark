package com.wingmark.app.navigation

object Routes {
    const val IDENTIFY = "identify"
    const val IDENTIFY_SEARCH = "identify/search"
    const val SOUND_RECORD = "identify/sound-record"
    const val SOUND_RESULTS = "identify/sound-results"
    const val MANUAL_WIZARD = "identify/manual-wizard"
    const val IDENTIFY_LOG_SIGHTING = "identify/log-sighting/{speciesId}"
    const val LIBRARY = "library"
    const val MORE = "more"
    const val MORE_CATALOG = "more/catalog"
    const val MORE_SETTINGS = "more/settings"
    const val MORE_ABOUT = "more/about"
    const val MORE_EXPORT = "more/export"
    const val MORE_IMPORT = "more/import"

    const val SPECIES_DETAIL = "library/species/{speciesId}"
    const val SIGHTING_DETAIL = "library/sighting/{sightingId}"

    fun speciesDetail(speciesId: String): String = "library/species/$speciesId"

    fun identifyLogSighting(speciesId: String): String = "identify/log-sighting/$speciesId"

    fun sightingDetail(sightingId: String): String = "library/sighting/$sightingId"
}
