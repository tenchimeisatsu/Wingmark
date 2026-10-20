package com.wingmark.app.ui
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun PlaceholderTabScreen(
    title: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WingmarkTheme.colors.surface),
        contentAlignment = Alignment.Center,
    ) {
        WingmarkText(
            text = title,
            style = WingmarkTheme.typography.headlineMedium,
            color = WingmarkTheme.colors.onSurface,
        )
    }
}
