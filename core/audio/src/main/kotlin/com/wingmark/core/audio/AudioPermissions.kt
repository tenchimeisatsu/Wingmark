package com.wingmark.core.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

object AudioPermissions {
    val recordAudio: String = Manifest.permission.RECORD_AUDIO

    fun hasRecordAudio(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, recordAudio) == PackageManager.PERMISSION_GRANTED
}
