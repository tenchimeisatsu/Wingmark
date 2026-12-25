package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun WingmarkLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    strokeWidth: Dp = 4.dp,
) {
    WingmarkCircularProgress(
        progress = null,
        modifier = modifier.size(size),
        strokeWidth = strokeWidth,
    )
}

@Composable
fun WingmarkCircularProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 4.dp,
) {
    val trackColor = WingmarkTheme.colors.surfaceContainerHighest
    val activeColor = WingmarkTheme.colors.primary
    val infinite = rememberInfiniteTransition(label = "wingmarkSpin")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "wingmarkSpinAngle",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "wingmarkSpinPulse",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progress?.coerceIn(0f, 1f) ?: 0.25f,
        label = "wingmarkCircularProgress",
    )

    Canvas(modifier = modifier) {
        val stroke = strokeWidth.toPx()
        val diameter = size.minDimension - stroke
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        val arcSize = Size(diameter, diameter)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        if (progress == null) {
            rotate(rotation) {
                drawArc(
                    color = activeColor.copy(alpha = pulse),
                    startAngle = -90f,
                    sweepAngle = 280f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        } else {
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun WingmarkLinearProgress(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val value by animateFloatAsState(
        targetValue = progress().coerceIn(0f, 1f),
        label = "wingmarkLinearProgress",
    )
    val infinite = rememberInfiniteTransition(label = "wingmarkBar")
    val shimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "wingmarkBarShimmer",
    )
    val trackColor = WingmarkTheme.colors.surfaceContainerHighest
    val activeColor = WingmarkTheme.colors.primary

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height),
    ) {
        val radius = size.height / 2f
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(radius, radius),
            size = size,
        )
        val filled = size.width * value
        if (filled > 0f) {
            drawRoundRect(
                color = activeColor,
                cornerRadius = CornerRadius(radius, radius),
                size = Size(filled, size.height),
            )
            val shineWidth = size.width * 0.18f
            val shineX = (filled + shineWidth) * shimmer - shineWidth
            drawRoundRect(
                color = activeColor.copy(alpha = 0.35f),
                topLeft = Offset(shineX.coerceIn(0f, filled), 0f),
                size = Size(shineWidth.coerceAtMost(filled), size.height),
                cornerRadius = CornerRadius(radius, radius),
            )
        }
    }
}

@Composable
fun WingmarkIndeterminateProgress(
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
) {
    val infinite = rememberInfiniteTransition(label = "wingmarkIndeterminate")
    val shift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "wingmarkIndeterminateShift",
    )
    val trackColor = WingmarkTheme.colors.surfaceContainerHighest
    val activeColor = WingmarkTheme.colors.primary
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height),
    ) {
        val radius = size.height / 2f
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(radius, radius),
            size = size,
        )
        val barWidth = size.width * 0.35f
        val x = (size.width + barWidth) * shift - barWidth
        drawRoundRect(
            color = activeColor,
            topLeft = Offset(x, 0f),
            size = Size(barWidth, size.height),
            cornerRadius = CornerRadius(radius, radius),
        )
    }
}

@Composable
fun WingmarkLoadingBlock(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WingmarkLoadingIndicator()
            WingmarkLoadingDots(modifier = Modifier.padding(top = 10.dp))
            WingmarkText(
                text = message,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
fun WingmarkLoadingDots(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "wingmarkDots")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "wingmarkDotsPhase",
    )
    val activeColor = WingmarkTheme.colors.primary
    val idleColor = WingmarkTheme.colors.primary.copy(alpha = 0.35f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val active = ((phase.toInt() % 3) == index)
            Canvas(modifier = Modifier.size(if (active) 8.dp else 6.dp)) {
                drawCircle(color = if (active) activeColor else idleColor)
            }
        }
    }
}
