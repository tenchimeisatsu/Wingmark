package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    useBrandMark: Boolean = false,
    useBrandSilhouette: Boolean = false,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            useBrandSilhouette -> {
                WingmarkSurface(
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    color = WingmarkTheme.colors.primaryContainer,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        WingmarkLogoSilhouette(
                            modifier = Modifier.size(40.dp),
                            tint = WingmarkTheme.colors.onPrimaryContainer,
                        )
                    }
                }
            }
            useBrandMark -> WingmarkMark(size = 72.dp)
            icon != null -> {
                WingmarkSurface(
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    color = WingmarkTheme.colors.surfaceContainerHigh,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        WingmarkIcon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = WingmarkTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
        }
        WingmarkText(
            text = title,
            style = WingmarkTheme.typography.headlineSmall,
            color = WingmarkTheme.colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = if (icon != null || useBrandMark || useBrandSilhouette) 20.dp else 0.dp),
        )
        WingmarkText(
            text = message,
            style = WingmarkTheme.typography.bodyLarge,
            color = WingmarkTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
        )
        if (primaryActionLabel != null && onPrimaryAction != null) {
            WingmarkPrimaryButton(
                text = primaryActionLabel,
                onClick = onPrimaryAction,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            WingmarkSecondaryButton(
                text = secondaryActionLabel,
                onClick = onSecondaryAction,
                modifier =
                    Modifier
                        .padding(horizontal = 8.dp)
                        .padding(top = if (primaryActionLabel != null) 10.dp else 0.dp),
            )
        }
    }
}
