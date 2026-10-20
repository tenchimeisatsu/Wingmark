package com.wingmark.app.ui.identify.sound

import com.wingmark.core.audio.RecordedClip
import com.wingmark.core.birdnet.SoundPrediction
import javax.inject.Inject
import javax.inject.Singleton

/** In-memory handoff SoundRecord → SoundResults within one identify flow. */
@Singleton
class SoundIdentifySession
    @Inject
    constructor() {
        var recordedClip: RecordedClip? = null
            private set
        var predictions: List<SoundPrediction> = emptyList()
            private set

        fun setSuccess(
            clip: RecordedClip,
            predictions: List<SoundPrediction>,
        ) {
            recordedClip = clip
            this.predictions = predictions
        }

        fun clear() {
            recordedClip = null
            predictions = emptyList()
        }
    }
