package com.wingmark.app.birdnet

import android.util.Log
import com.wingmark.core.birdnet.LabelMappingLogger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidLabelMappingLogger
    @Inject
    constructor() : LabelMappingLogger {
        override fun logUnmapped(
            label: String,
            scientificName: String,
        ) {
            Log.w(
                TAG,
                "Unmapped Sound ID label (label=$label, scientific_name=$scientificName)",
            )
        }

        companion object {
            private const val TAG = "SpeciesLabelMapper"
        }
    }
