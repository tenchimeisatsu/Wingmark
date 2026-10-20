package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkDimens

data class WingmarkBottomBarDestination(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

@Composable
fun WingmarkBottomBar(
    destinations: List<WingmarkBottomBarDestination>,
    selectedRoute: String?,
    onDestinationSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = WingmarkDimens.bottomBarHorizontal,
                    end = WingmarkDimens.bottomBarHorizontal,
                    top = 6.dp,
                    bottom = WingmarkDimens.bottomBarOuter,
                ),
        shape = WingmarkTheme.shapes.extraLarge,
        color = WingmarkTheme.colors.surface,
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = WingmarkDimens.bottomBarHeight)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                val selected = destination.route == selectedRoute
                WingmarkBottomBarItem(
                    destination = destination,
                    selected = selected,
                    onClick = { onDestinationSelected(destination.route) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun WingmarkBottomBarItem(
    destination: WingmarkBottomBarDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillColor by animateColorAsState(
        targetValue =
            if (selected) {
                WingmarkTheme.colors.primaryContainer
            } else {
                WingmarkTheme.colors.surface
            },
        label = "bottomBarPill",
    )
    val iconTint by animateColorAsState(
        targetValue =
            if (selected) {
                WingmarkTheme.colors.primary
            } else {
                WingmarkTheme.colors.onSurfaceVariant
            },
        label = "bottomBarIcon",
    )
    val labelTint by animateColorAsState(
        targetValue =
            if (selected) {
                WingmarkTheme.colors.primary
            } else {
                WingmarkTheme.colors.onSurfaceVariant
            },
        label = "bottomBarLabel",
    )
    val compact = WingmarkTheme.compactWidth

    Box(
        modifier =
            modifier
                .padding(horizontal = 2.dp)
                .clip(WingmarkTheme.shapes.extraLarge)
                .background(pillColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = onClick,
                )
                .semantics {
                    role = Role.Tab
                }
                .padding(vertical = 6.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier.size(WingmarkDimens.bottomBarIconSlot),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier =
                            Modifier
                                .matchParentSize()
                                .clip(CircleShape)
                                .background(WingmarkTheme.colors.primary.copy(alpha = 0.12f)),
                    )
                }
                WingmarkIcon(
                    imageVector = if (selected) destination.selectedIcon else destination.icon,
                    contentDescription = destination.title,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
            WingmarkText(
                text = destination.title,
                style =
                    if (compact) {
                        WingmarkTheme.typography.labelSmall
                    } else {
                        WingmarkTheme.typography.labelMedium
                    },
                color = labelTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
