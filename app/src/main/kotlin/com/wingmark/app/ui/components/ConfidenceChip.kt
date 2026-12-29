package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Уверенность распознавания: всегда показывать проценты, цвет только дополняет.
 */
@Composable
fun ConfidenceChip(
    percent: Int,
    modifier: Modifier = Modifier,
) {
    val clamped = percent.coerceIn(0, 100)
    val containerColor =
        when {
            clamped > 70 -> WingmarkTheme.colors.primaryContainer
            clamped >= 40 -> WingmarkTheme.colors.tertiaryContainer
            else -> WingmarkTheme.colors.surfaceContainerHighest
        }
    val labelColor =
        when {
            clamped > 70 -> WingmarkTheme.colors.onPrimaryContainer
            clamped >= 40 -> WingmarkTheme.colors.onTertiaryContainer
            else -> WingmarkTheme.colors.onSurfaceVariant
        }
    WingmarkSurface(
        modifier = modifier,
        shape = WingmarkTheme.shapes.small,
        color = containerColor,
    ) {
        WingmarkText(
            text = "$clamped% · это подсказка",
            style =
                WingmarkTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
            color = labelColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}
