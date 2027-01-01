package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun WingmarkDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Отмена",
    onDismiss: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    confirmDestructive: Boolean = false,
    stackedActions: Boolean = false,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        WingmarkSurface(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
            shape = WingmarkTheme.shapes.extraLarge,
            color = WingmarkTheme.colors.surface,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WingmarkText(
                    text = title,
                    style = WingmarkTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = WingmarkTheme.colors.onSurface,
                )
                WingmarkText(
                    text = text,
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                )
                val dismissClick = { (onDismiss ?: onDismissRequest).invoke() }
                if (stackedActions) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WingmarkDialogConfirmButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            destructive = confirmDestructive,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        WingmarkSecondaryButton(
                            text = dismissLabel,
                            onClick = dismissClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WingmarkSecondaryButton(
                            text = dismissLabel,
                            onClick = dismissClick,
                            modifier = Modifier.weight(1f),
                        )
                        WingmarkDialogConfirmButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            destructive = confirmDestructive,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WingmarkDialogConfirmButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    destructive: Boolean,
    modifier: Modifier = Modifier,
) {
    if (destructive) {
        WingmarkDangerButton(
            text = text,
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
        )
    } else {
        WingmarkPrimaryButton(
            text = text,
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
        )
    }
}

@Composable
fun WingmarkInfoDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    confirmLabel: String = "OK",
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        WingmarkSurface(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
            shape = WingmarkTheme.shapes.extraLarge,
            color = WingmarkTheme.colors.surface,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WingmarkText(
                    text = title,
                    style = WingmarkTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                WingmarkText(
                    text = text,
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                )
                WingmarkPrimaryButton(
                    text = confirmLabel,
                    onClick = onDismissRequest,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}
