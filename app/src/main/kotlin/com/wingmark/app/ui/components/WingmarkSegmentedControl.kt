package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun <T> WingmarkSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(WingmarkTheme.shapes.extraLarge)
                .background(WingmarkTheme.colors.surfaceContainerHigh)
                .padding(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val background by animateColorAsState(
                targetValue =
                    if (isSelected) {
                        WingmarkTheme.colors.surface
                    } else {
                        WingmarkTheme.colors.surfaceContainerHigh
                    },
                label = "segmentBackground",
            )
            val textColor by animateColorAsState(
                targetValue =
                    if (isSelected) {
                        WingmarkTheme.colors.primary
                    } else {
                        WingmarkTheme.colors.onSurfaceVariant
                    },
                label = "segmentText",
            )
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(WingmarkTheme.shapes.large)
                        .background(background)
                        .clickable { onSelected(value) },
                contentAlignment = Alignment.Center,
            ) {
                WingmarkText(
                    text = label,
                    style =
                        WingmarkTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    color = textColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = true,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                )
            }
        }
    }
}
