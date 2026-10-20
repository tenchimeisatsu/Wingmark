package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun <T> WingmarkRadioGroup(
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            WingmarkRadioRow(
                label = label,
                selected = value == selected,
                onClick = { onSelected(value) },
            )
        }
    }
}

@Composable
fun WingmarkRadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: @Composable (() -> Unit)? = null,
    multiSelect: Boolean = false,
) {
    WingmarkSurface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        shape = WingmarkTheme.shapes.large,
        color =
            if (selected) {
                WingmarkTheme.colors.primaryContainer.copy(alpha = 0.45f)
            } else {
                WingmarkTheme.colors.surface
            },
        borderColor =
            if (selected) {
                WingmarkTheme.colors.primary.copy(alpha = 0.4f)
            } else {
                WingmarkTheme.colors.outlineVariant
            },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading?.invoke()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                WingmarkText(
                    text = label,
                    style = WingmarkTheme.typography.titleSmall,
                    color = WingmarkTheme.colors.onSurface,
                )
                if (subtitle != null) {
                    WingmarkText(
                        text = subtitle,
                        style = WingmarkTheme.typography.bodySmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                }
            }
            if (multiSelect) {
                WingmarkCheckboxIndicator(selected = selected)
            } else {
                WingmarkRadioIndicator(selected = selected)
            }
        }
    }
}

@Composable
private fun WingmarkCheckboxIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val boxColor =
        if (selected) {
            WingmarkTheme.colors.primary
        } else {
            WingmarkTheme.colors.surface
        }
    val borderColor =
        if (selected) {
            WingmarkTheme.colors.primary
        } else {
            WingmarkTheme.colors.outline
        }
    Box(
        modifier =
            modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(boxColor)
                .border(width = 2.dp, color = borderColor, shape = RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            WingmarkIcon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = WingmarkTheme.colors.onPrimary,
            )
        }
    }
}

@Composable
private fun WingmarkRadioIndicator(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val ringColor =
        if (selected) {
            WingmarkTheme.colors.primary
        } else {
            WingmarkTheme.colors.outline
        }
    Box(
        modifier =
            modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(width = 2.dp, color = ringColor, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier =
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(WingmarkTheme.colors.primary),
            )
        }
    }
}
