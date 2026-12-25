package com.wingmark.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkTheme

/** Узкая полоска «нет сети» под верхней панелью. */
@Composable
fun OfflineBanner(
    modifier: Modifier = Modifier,
    message: String = OFFLINE_BANNER_DEFAULT_MESSAGE,
) {
    WingmarkSurface(
        modifier = modifier.fillMaxWidth(),
        shape = WingmarkTheme.shapes.medium,
        color = WingmarkTheme.colors.tertiaryContainer,
    ) {
        WingmarkText(
            text = message,
            style = WingmarkTheme.typography.bodySmall,
            color = WingmarkTheme.colors.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

const val OFFLINE_BANNER_DEFAULT_MESSAGE =
    "Нет сети — определение по голосу, карта и погода недоступны. Справочник и журнал работают."
