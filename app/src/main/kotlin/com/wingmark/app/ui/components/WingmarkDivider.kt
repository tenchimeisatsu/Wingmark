package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkDimens

@Composable
fun WingmarkDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp,
) {
    val color = WingmarkTheme.colors.outlineVariant.copy(alpha = 0.45f)
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = startIndent),
    ) {
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(size.width, 0f),
            strokeWidth = 0.5.dp.toPx(),
        )
    }
}

@Composable
fun WingmarkInsetDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = WingmarkDimens.listRowDividerIndent,
) {
    WingmarkDivider(modifier = modifier, startIndent = startIndent)
}
