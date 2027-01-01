package com.wingmark.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme

@Composable
fun WingmarkTabScreen(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val networkOnline = rememberNetworkOnline()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WingmarkTheme.colors.surfaceContainerLow)
                .statusBarsPadding(),
    ) {
        if (!networkOnline) {
            OfflineBanner(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = WingmarkTheme.screenHorizontal,
                            end = WingmarkTheme.screenHorizontal,
                            top = 4.dp,
                            bottom = 8.dp,
                        ),
            )
        }
        WingmarkReadableBox(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

@Composable
fun WingmarkListCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    WingmarkSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    horizontal = WingmarkTheme.screenHorizontal,
                    vertical = WingmarkDimens.listCardSpacing,
                ),
        onClick = onClick,
        shape = WingmarkTheme.shapes.large,
        color = WingmarkTheme.colors.surface,
    ) {
        Column(content = content)
    }
}

@Composable
fun WingmarkListGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    WingmarkSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = WingmarkTheme.screenHorizontal),
        shape = WingmarkTheme.shapes.large,
        color = WingmarkTheme.colors.surface,
    ) {
        Column(content = content)
    }
}

@Composable
fun WingmarkGroupedListItem(
    index: Int,
    lastIndex: Int,
    modifier: Modifier = Modifier,
    showDivider: Boolean = index < lastIndex,
    content: @Composable () -> Unit,
) {
    val radius = 24.dp
    val shape =
        when {
            lastIndex <= 0 -> WingmarkTheme.shapes.large
            index == 0 -> RoundedCornerShape(topStart = radius, topEnd = radius)
            index == lastIndex -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
            else -> RectangleShape
        }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = WingmarkTheme.screenHorizontal)
                .clip(shape)
                .background(WingmarkTheme.colors.surface),
    ) {
        content()
        if (showDivider) {
            WingmarkInsetDivider()
        }
    }
}
