package com.wingmark.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme

/** На широком экране Fold не растягивает текст и карточки на всю ширину. */
@Composable
fun WingmarkReadableBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier =
                Modifier
                    .widthIn(max = WingmarkDimens.contentMaxWidth)
                    .fillMaxWidth(),
            content = content,
        )
    }
}

@Composable
fun galleryWidthModifier(): Modifier =
    if (WingmarkTheme.wideLayout) {
        Modifier
            .widthIn(max = WingmarkDimens.galleryMaxWidth)
            .fillMaxWidth()
    } else {
        Modifier.fillMaxWidth()
    }
