package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WingmarkChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val containerColor by animateColorAsState(
        targetValue =
            if (selected) {
                WingmarkTheme.colors.primaryContainer
            } else {
                WingmarkTheme.colors.surfaceContainerHigh
            },
        label = "chipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue =
            if (selected) {
                WingmarkTheme.colors.onPrimaryContainer
            } else {
                WingmarkTheme.colors.onSurfaceVariant
            },
        label = "chipContent",
    )
    val borderColor =
        if (selected) {
            WingmarkTheme.colors.primary.copy(alpha = 0.35f)
        } else {
            WingmarkTheme.colors.outlineVariant
        }

    WingmarkSurface(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        shape = WingmarkTheme.shapes.extraLarge,
        color = containerColor,
        borderColor = borderColor,
    ) {
        WingmarkText(
            text = label,
            style =
                WingmarkTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}
