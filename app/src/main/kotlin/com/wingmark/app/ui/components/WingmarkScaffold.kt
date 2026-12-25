package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.theme.WingmarkDimens

@Composable
fun WingmarkSecondaryScaffold(
    title: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val networkOnline = rememberNetworkOnline()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(WingmarkTheme.colors.surfaceContainerLow),
    ) {
        WingmarkTopAppBar(
            title = title,
            onNavigateBack = onNavigateBack,
            actions = actions,
        )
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
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
        ) {
            content(PaddingValues(0.dp))
        }
    }
}

@Composable
fun WingmarkAppScaffold(
    showBottomBar: Boolean,
    bottomBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val navigationBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomClearance =
        if (showBottomBar) {
            navigationBottom +
                WingmarkDimens.bottomBarHeight +
                WingmarkDimens.bottomBarOuter +
                20.dp
        } else {
            0.dp
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(WingmarkTheme.colors.surfaceContainerLow),
    ) {
        content(
            Modifier
                .fillMaxSize()
                .padding(bottom = bottomClearance),
        )
        if (showBottomBar) {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                bottomBar()
            }
        }
    }
}
