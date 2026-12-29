package com.wingmark.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wingmark.app.R
import com.wingmark.app.ui.theme.WingmarkTheme

@Composable
fun WingmarkMark(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    withBackground: Boolean = true,
) {
    if (withBackground) {
        WingmarkSurface(
            modifier = modifier.size(size),
            shape = CircleShape,
            color = WingmarkTheme.colors.primaryContainer,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_wingmark_mark),
                    contentDescription = null,
                    modifier = Modifier.size(size * 0.62f),
                )
            }
        }
    } else {
        Image(
            painter = painterResource(R.drawable.ic_wingmark_mark),
            contentDescription = null,
            modifier = modifier.size(size),
        )
    }
}

/** Силуэт текущего знака Wingmark: заглушка, когда фото птицы нет. */
@Composable
fun WingmarkLogoSilhouette(
    modifier: Modifier = Modifier,
    tint: Color = WingmarkTheme.colors.onPrimaryContainer,
) {
    Image(
        painter = painterResource(R.drawable.ic_wingmark_silhouette),
        contentDescription = null,
        modifier = modifier,
        colorFilter = ColorFilter.tint(tint),
    )
}
