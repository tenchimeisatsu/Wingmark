package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.roundToInt

@Composable
fun WingmarkModalSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset.coerceAtLeast(0f),
        animationSpec = tween(180),
        label = "sheetDrag",
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest,
                    ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier =
                    modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, animatedOffset.roundToInt()) }
                        .padding(bottom = sheetBottomInset())
                        .imePadding()
                        .clip(
                            RoundedCornerShape(
                                topStart = 28.dp,
                                topEnd = 28.dp,
                            ),
                        )
                        .background(WingmarkTheme.colors.surface)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragOffset > 180f) {
                                        onDismissRequest()
                                    }
                                    dragOffset = 0f
                                },
                                onVerticalDrag = { _, delta ->
                                    dragOffset += delta
                                },
                            )
                        }
                        .padding(bottom = 16.dp),
            ) {
                WingmarkSheetDragHandle(
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                )
                content()
            }
        }
    }
}

/**
 * В диалоге шторки системные insets часто приходят нулём. Берём большее из
 * Compose navigationBars и полосы жестов окна активности, плюс 16.dp зазора.
 */
@Composable
private fun sheetBottomInset(): Dp {
    val composeInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val view = LocalView.current
    val density = LocalDensity.current
    val activityInsetPx =
        remember(view) {
            val decor = view.context.findActivity()?.window?.decorView ?: view.rootView
            val insets = ViewCompat.getRootWindowInsets(decor) ?: return@remember 0
            val bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            val gestures =
                insets.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures()).bottom
            maxOf(bars, gestures)
        }
    val activityInset = with(density) { activityInsetPx.toDp() }
    return maxOf(composeInset, activityInset) + 16.dp
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun WingmarkSheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .clip(WingmarkTheme.shapes.extraLarge)
                    .background(WingmarkTheme.colors.outlineVariant.copy(alpha = 0.65f))
                    .padding(horizontal = 20.dp, vertical = 2.dp),
        )
    }
}
