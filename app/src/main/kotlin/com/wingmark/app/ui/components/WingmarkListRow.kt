package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun WingmarkListRow(
    headline: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    meta: String? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    headlineStyle: TextStyle = WingmarkTheme.typography.titleMedium,
    supportingStyle: TextStyle = WingmarkTheme.typography.bodyMedium,
    supportingColor: Color = WingmarkTheme.colors.onSurfaceVariant,
    metaColor: Color = WingmarkTheme.colors.primary,
) {
    val accessibilityLabel =
        buildString {
            append(headline)
            if (meta != null) append(". $meta")
            if (supporting != null) append(". $supporting")
        }
    val rowModifier =
        modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics {
                            role = Role.Button
                            contentDescription = accessibilityLabel
                        }
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading?.invoke()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            WingmarkText(
                text = headline,
                style = headlineStyle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta != null) {
                WingmarkText(
                    text = meta,
                    style = WingmarkTheme.typography.labelLarge,
                    color = metaColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                supportingContent != null -> supportingContent()
                supporting != null -> {
                    WingmarkText(
                        text = supporting,
                        style = supportingStyle,
                        color = supportingColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        trailing?.invoke()
    }
}
