package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkDimens

@Composable
fun WingmarkSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    WingmarkText(
        text = text,
        style = WingmarkTheme.typography.labelLarge,
        color = WingmarkTheme.colors.primary,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = WingmarkTheme.screenHorizontal,
                    end = WingmarkTheme.screenHorizontal,
                    top = 4.dp,
                    bottom = 10.dp,
                ),
    )
}
