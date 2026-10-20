package com.wingmark.app.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

object WingmarkMotion {
    const val fastMs = 180
    const val mediumMs = 280
    const val slowMs = 360

    fun gentleTween(durationMs: Int = mediumMs) = tween<Float>(durationMillis = durationMs)

    val springSoft =
        spring<Float>(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
}
