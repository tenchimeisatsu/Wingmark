package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun WingmarkText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = WingmarkTheme.typography.bodyLarge,
    color: Color = WingmarkTheme.colors.onSurface,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
) {
    val resolvedStyle =
        if (fontWeight != null) {
            style.copy(fontWeight = fontWeight)
        } else {
            style
        }
    Text(
        text = text,
        modifier = modifier,
        style = resolvedStyle,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign,
        softWrap = softWrap,
    )
}
