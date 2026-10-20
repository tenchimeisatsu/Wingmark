package com.wingmark.core.birdnet

fun interface LabelMappingLogger {
    fun logUnmapped(
        label: String,
        scientificName: String,
    )

    companion object {
        val NoOp =
            LabelMappingLogger { _, _ ->
            }
    }
}
