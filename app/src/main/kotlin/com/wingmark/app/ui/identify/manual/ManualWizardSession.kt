package com.wingmark.app.ui.identify.manual

import javax.inject.Inject
import javax.inject.Singleton

/** In-memory handoff SoundResults → ManualWizard (optional top-N species pre-filter). */
@Singleton
class ManualWizardSession
    @Inject
    constructor() {
        private var preFilterSpeciesIds: List<String>? = null

        fun setPreFilterFromSoundResults(speciesIds: List<String>) {
            preFilterSpeciesIds = speciesIds.distinct().takeIf { it.isNotEmpty() }
        }

        fun clearPreFilter() {
            preFilterSpeciesIds = null
        }

        /** Returns and clears pre-filter so the next wizard entry uses the full catalog. */
        fun consumePreFilter(): List<String>? {
            val ids = preFilterSpeciesIds
            preFilterSpeciesIds = null
            return ids?.takeIf { it.isNotEmpty() }
        }
    }
