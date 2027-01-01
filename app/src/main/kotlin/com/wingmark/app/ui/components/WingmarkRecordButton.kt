package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.wingmark.app.ui.components.WingmarkIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RecordingContainerColor = Color(0xFFBA1A1A)
private val RecordingIconColor = Color.White

@Composable
fun WingmarkRecordButton(
    recording: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String,
) {
    val containerColor =
        if (recording) {
            RecordingContainerColor
        } else {
            WingmarkTheme.colors.tertiary
        }
    val iconTint =
        if (recording) {
            RecordingIconColor
        } else {
            WingmarkTheme.colors.onPrimary
        }
    WingmarkSurface(
        modifier = modifier.size(92.dp),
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
                imageVector = if (recording) WingmarkIcons.StopFilled else WingmarkIcons.Mic,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}
