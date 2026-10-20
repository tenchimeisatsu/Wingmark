package com.wingmark.core.birdnet

/** Loads (and may cache) the catalog index for [SpeciesLabelMapper]. */
fun interface CatalogSpeciesIndexSource {
    suspend fun getIndex(): CatalogSpeciesIndex
}
