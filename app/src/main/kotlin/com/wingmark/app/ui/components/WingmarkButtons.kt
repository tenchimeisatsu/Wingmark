package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkDimens

@Composable
fun WingmarkPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillMaxWidth: Boolean = true,
    loading: Boolean = false,
    containerColor: Color = WingmarkTheme.colors.tertiary,
    contentColor: Color = WingmarkTheme.colors.onTertiary,
) {
    WingmarkActionButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled && !loading,
        visuallyEnabled = enabled || loading,
        fillMaxWidth = fillMaxWidth,
        containerColor = containerColor,
        contentColor = contentColor,
        borderColor = null,
    ) {
        Row(
            modifier = if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                WingmarkLoadingIndicator(
                    modifier = Modifier.size(20.dp),
                    size = 20.dp,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            WingmarkText(
                text = text,
                style = WingmarkTheme.typography.titleMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun WingmarkSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillMaxWidth: Boolean = true,
) {
    WingmarkActionButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        fillMaxWidth = fillMaxWidth,
        containerColor = WingmarkTheme.colors.surface,
        contentColor = WingmarkTheme.colors.primary,
        borderColor = WingmarkTheme.colors.outlineVariant,
    ) {
        WingmarkText(
            text = text,
            style = WingmarkTheme.typography.titleMedium,
            color = if (enabled) WingmarkTheme.colors.primary else WingmarkTheme.colors.primary.copy(alpha = 0.38f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun WingmarkTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillMaxWidth: Boolean = true,
) {
    WingmarkActionButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        fillMaxWidth = fillMaxWidth,
        containerColor = WingmarkTheme.colors.primaryContainer,
        contentColor = WingmarkTheme.colors.onPrimaryContainer,
        borderColor = null,
    ) {
        WingmarkText(
            text = text,
            style = WingmarkTheme.typography.titleMedium,
            color =
                if (enabled) {
                    WingmarkTheme.colors.onPrimaryContainer
                } else {
                    WingmarkTheme.colors.onPrimaryContainer.copy(alpha = 0.38f)
                },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun WingmarkDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillMaxWidth: Boolean = true,
) {
    WingmarkActionButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        fillMaxWidth = fillMaxWidth,
        containerColor = WingmarkTheme.colors.error,
        contentColor = WingmarkTheme.colors.onError,
        borderColor = null,
    ) {
        WingmarkText(
            text = text,
            style = WingmarkTheme.typography.titleMedium,
            color =
                if (enabled) {
                    WingmarkTheme.colors.onError
                } else {
                    WingmarkTheme.colors.onError.copy(alpha = 0.38f)
                },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun WingmarkTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = WingmarkTheme.colors.primary,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier =
            modifier.padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        WingmarkText(
            text = text,
            style =
                WingmarkTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
            color = if (enabled) color else color.copy(alpha = 0.38f),
            textAlign = TextAlign.Center,
            modifier =
                Modifier.clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
        )
    }
}

@Composable
private fun WingmarkActionButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    visuallyEnabled: Boolean = enabled,
    fillMaxWidth: Boolean = true,
    borderColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val widthModifier = if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier
    WingmarkSurface(
        modifier =
            modifier
                .then(widthModifier)
                .heightIn(min = WingmarkDimens.primaryButtonHeight),
        onClick = onClick,
        enabled = enabled,
        shape = WingmarkTheme.shapes.extraLarge,
        color = if (visuallyEnabled) containerColor else containerColor.copy(alpha = 0.38f),
        borderColor = borderColor,
    ) {
        Box(
            modifier =
                Modifier
                    .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
                    .padding(
                        horizontal = 20.dp,
                        vertical = 14.dp,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
