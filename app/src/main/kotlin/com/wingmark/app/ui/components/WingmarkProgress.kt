package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.wingmark.app.ui.components.WingmarkText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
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
    height: Dp = 6.dp,
) {
    val value by animateFloatAsState(
        targetValue = progress().coerceIn(0f, 1f),
        label = "wingmarkLinearProgress",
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
        drawRoundRect(
            color = activeColor,
            cornerRadius = CornerRadius(radius, radius),
            size = Size(size.width * value, size.height),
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
            WingmarkText(
                text = message,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}
