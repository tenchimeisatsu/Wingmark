package com.wingmark.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkTheme

@Composable
fun CatalogLoadStatus(
    stage: String,
    detail: String,
    progress: Float?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WingmarkLoadingIndicator(modifier = Modifier.size(22.dp), size = 22.dp, strokeWidth = 3.dp)
            WingmarkText(
                text = stage.ifBlank { "Загружаем справочник" },
                style = WingmarkTheme.typography.titleMedium,
            )
        }
        if (detail.isNotBlank()) {
            WingmarkText(
                text = detail,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
        if (progress != null) {
            WingmarkLinearProgress(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
            WingmarkText(
                text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        } else {
            WingmarkIndeterminateProgress(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}
