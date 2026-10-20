package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkDimens

@Composable
fun WingmarkScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    WingmarkText(
        text = title,
        style = WingmarkTheme.typography.displaySmall,
        color = WingmarkTheme.colors.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = WingmarkTheme.screenHorizontal,
                    end = WingmarkTheme.screenHorizontal,
                    top = 12.dp,
                    bottom = WingmarkDimens.screenTitleBottom,
                ),
    )
    if (subtitle != null) {
        WingmarkText(
            text = subtitle,
            style = WingmarkTheme.typography.bodyMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = WingmarkTheme.screenHorizontal,
                        end = WingmarkTheme.screenHorizontal,
                        bottom = WingmarkDimens.sectionSpacing,
                    ),
        )
    }
}
