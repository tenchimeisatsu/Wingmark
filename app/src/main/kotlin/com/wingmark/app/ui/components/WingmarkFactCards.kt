package com.wingmark.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkTheme
import java.util.Locale

/** Ячейка факта в ряду карточек: подпись, значение и необязательная подсказка. */
data class WingmarkFactCardItem(
    val label: String,
    val value: String,
    val hint: String? = null,
)

/**
 * Ряд карточек одной высоты. Если узкая карточка не вмещает длинное слово,
 * ряд переносится, чтобы текст читался целиком.
 */
@Composable
fun WingmarkFactCardRow(
    items: List<WingmarkFactCardItem>,
    modifier: Modifier = Modifier,
    shape: Shape = WingmarkTheme.shapes.medium,
) {
    if (items.isEmpty()) return
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 1.8f)
    val minCardWidth = 148.dp * fontScale
    val gap = 8.dp
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = factCardColumns(maxWidth, items.size, minCardWidth, gap)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            items.chunked(columns).forEach { rowItems ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    rowItems.forEach { item ->
                        WingmarkFactCard(
                            item = item,
                            shape = shape,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WingmarkFactCard(
    item: WingmarkFactCardItem,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier = modifier,
        shape = shape,
        color = WingmarkTheme.colors.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            WingmarkText(
                text = item.label.uppercase(Locale("ru")),
                style = WingmarkTheme.typography.labelSmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
            WingmarkText(
                text = item.value,
                style = WingmarkTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
            )
            item.hint?.takeIf { it.isNotBlank() }?.let { hint ->
                WingmarkText(
                    text = hint,
                    style = WingmarkTheme.typography.bodySmall,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                )
            }
        }
    }
}

internal fun factCardColumns(
    availableWidth: Dp,
    itemCount: Int,
    minCardWidth: Dp,
    gap: Dp,
): Int {
    if (itemCount <= 1) return 1
    var columns = itemCount
    while (columns > 1) {
        val cardWidth = (availableWidth - gap * (columns - 1)) / columns
        if (cardWidth >= minCardWidth) return columns
        columns -= 1
    }
    return 1
}
