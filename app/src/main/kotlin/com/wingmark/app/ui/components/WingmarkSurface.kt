package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun WingmarkSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = WingmarkTheme.shapes.large,
    color: Color = WingmarkTheme.colors.surface,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    var result =
        modifier
            .shadow(shadowElevation, shape, clip = false)
            .clip(shape)
            .background(color)

    if (borderColor != null) {
        result =
            result.border(
                BorderStroke(borderWidth, borderColor),
                shape,
            )
    }

    if (onClick != null) {
        result =
            result.clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
    }

    Box(
        modifier = result.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
        content = content,
    )
}
