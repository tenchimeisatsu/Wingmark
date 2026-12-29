package com.wingmark.core.birdnet

/** One row from the local species catalog used to resolve Sound ID labels. */
data class CatalogSpeciesEntry(
    val id: String,
    val scientificName: String,
)
