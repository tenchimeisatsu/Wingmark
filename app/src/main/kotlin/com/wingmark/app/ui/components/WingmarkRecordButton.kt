package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import com.wingmark.app.ui.components.WingmarkIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkMotion

@Composable
fun WingmarkRecordButton(
    recording: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String,
) {
    val scale by animateFloatAsState(
        targetValue = if (recording) 1.08f else 1f,
        animationSpec = WingmarkMotion.springSoft,
        label = "recordScale",
    )
    val containerColor =
        if (recording) {
            WingmarkTheme.colors.error
        } else {
            WingmarkTheme.colors.primary
        }
    WingmarkSurface(
        modifier =
            modifier
                .scale(scale)
                .size(92.dp),
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        shadowElevation = 8.dp,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            WingmarkIcon(
                imageVector = if (recording) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = contentDescription,
                tint = WingmarkTheme.colors.onPrimary,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}
