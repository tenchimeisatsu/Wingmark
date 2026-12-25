package com.wingmark.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Единый набор контурных иконок 24dp для навигации, действий и пустых состояний. */
object WingmarkIcons {
    val Find: ImageVector by lazy { strokeIcon("Find") {
        moveTo(10.2f, 10.2f)
        arcTo(5.2f, 5.2f, 0f, true, true, 10.19f, 10.2f)
        moveTo(14.2f, 14.2f)
        lineTo(19.2f, 19.2f)
    } }
    val Journal: ImageVector by lazy { strokeIcon("Journal") {
        moveTo(7f, 4.5f); lineTo(16.5f, 4.5f); lineTo(16.5f, 19.5f); lineTo(7f, 19.5f); close()
        moveTo(9.2f, 8.2f); lineTo(14.3f, 8.2f)
        moveTo(9.2f, 11.4f); lineTo(14.3f, 11.4f)
        moveTo(9.2f, 14.6f); lineTo(12.6f, 14.6f)
    } }
    val More: ImageVector by lazy { strokeIcon("More") {
        moveTo(6.5f, 12f); arcTo(1.2f, 1.2f, 0f, true, true, 6.49f, 12f)
        moveTo(12f, 12f); arcTo(1.2f, 1.2f, 0f, true, true, 11.99f, 12f)
        moveTo(17.5f, 12f); arcTo(1.2f, 1.2f, 0f, true, true, 17.49f, 12f)
    } }
    val Mic: ImageVector by lazy { strokeIcon("Mic") {
        moveTo(12f, 4.5f); lineTo(12f, 12.2f)
        moveTo(8.6f, 10.6f); arcTo(3.4f, 3.4f, 0f, false, false, 15.4f, 10.6f)
        moveTo(12f, 14.2f); lineTo(12f, 18.8f)
        moveTo(9f, 18.8f); lineTo(15f, 18.8f)
        moveTo(9.4f, 4.5f); lineTo(14.6f, 4.5f); lineTo(14.6f, 10.4f); lineTo(9.4f, 10.4f); close()
    } }
    val Tune: ImageVector by lazy { strokeIcon("Tune") {
        moveTo(5f, 8f); lineTo(19f, 8f)
        moveTo(5f, 16f); lineTo(19f, 16f)
        moveTo(9f, 6.2f); lineTo(9f, 9.8f)
        moveTo(15f, 14.2f); lineTo(15f, 17.8f)
    } }
    val Search: ImageVector get() = Find
    val Map: ImageVector by lazy { strokeIcon("Map") {
        moveTo(4.5f, 7f); lineTo(9.5f, 5f); lineTo(14.5f, 7f); lineTo(19.5f, 5f)
        lineTo(19.5f, 17f); lineTo(14.5f, 19f); lineTo(9.5f, 17f); lineTo(4.5f, 19f); close()
        moveTo(9.5f, 5f); lineTo(9.5f, 17f)
        moveTo(14.5f, 7f); lineTo(14.5f, 19f)
    } }
    val Settings: ImageVector by lazy { strokeIcon("Settings") {
        moveTo(12f, 8.4f); arcTo(3.6f, 3.6f, 0f, true, true, 11.99f, 8.4f)
        moveTo(12f, 3.8f); lineTo(12f, 6f)
        moveTo(12f, 18f); lineTo(12f, 20.2f)
        moveTo(3.8f, 12f); lineTo(6f, 12f)
        moveTo(18f, 12f); lineTo(20.2f, 12f)
        moveTo(6.2f, 6.2f); lineTo(7.7f, 7.7f)
        moveTo(16.3f, 16.3f); lineTo(17.8f, 17.8f)
        moveTo(17.8f, 6.2f); lineTo(16.3f, 7.7f)
        moveTo(7.7f, 16.3f); lineTo(6.2f, 17.8f)
    } }
    val Backup: ImageVector by lazy { strokeIcon("Backup") {
        moveTo(12f, 5f); lineTo(12f, 14f)
        moveTo(8.5f, 10.5f); lineTo(12f, 14f); lineTo(15.5f, 10.5f)
        moveTo(5.5f, 18.5f); lineTo(18.5f, 18.5f)
    } }
    val Download: ImageVector by lazy { strokeIcon("Download") {
        moveTo(12f, 5f); lineTo(12f, 14.5f)
        moveTo(8.2f, 11f); lineTo(12f, 14.8f); lineTo(15.8f, 11f)
        moveTo(6f, 18.5f); lineTo(18f, 18.5f)
    } }
    val Info: ImageVector by lazy { strokeIcon("Info") {
        moveTo(12f, 4.5f); arcTo(7.5f, 7.5f, 0f, true, true, 11.99f, 4.5f)
        moveTo(12f, 10.6f); lineTo(12f, 16.2f)
        moveTo(12f, 7.8f); lineTo(12.01f, 7.8f)
    } }
    val Back: ImageVector by lazy { strokeIcon("Back") {
        moveTo(14.5f, 5.5f); lineTo(8.5f, 12f); lineTo(14.5f, 18.5f)
    } }
    val Chevron: ImageVector by lazy { strokeIcon("Chevron") {
        moveTo(9.5f, 5.5f); lineTo(15.5f, 12f); lineTo(9.5f, 18.5f)
    } }
    val Play: ImageVector by lazy { strokeIcon("Play") {
        moveTo(8.5f, 6.5f); lineTo(17.5f, 12f); lineTo(8.5f, 17.5f); close()
    } }
    val Stop: ImageVector by lazy { strokeIcon("Stop") {
        moveTo(8f, 8f); lineTo(16f, 8f); lineTo(16f, 16f); lineTo(8f, 16f); close()
    } }
    val Bird: ImageVector by lazy { strokeIcon("Bird") {
        moveTo(5f, 13.5f); curveTo(8f, 8.5f, 13f, 7.5f, 16.5f, 10f)
        curveTo(15f, 12.2f, 13.2f, 14.6f, 12.2f, 17.2f)
        curveTo(9.4f, 16.2f, 6.8f, 15f, 5f, 13.5f)
        moveTo(16.5f, 10f); curveTo(18.6f, 8.2f, 20.4f, 8.4f, 21.2f, 9.6f)
        moveTo(11.2f, 11.2f); arcTo(1.1f, 1.1f, 0f, true, true, 11.19f, 11.2f)
    } }
    val Check: ImageVector by lazy { strokeIcon("Check") {
        moveTo(5.5f, 12.2f); lineTo(10f, 16.5f); lineTo(18.5f, 7.5f)
    } }
}

private fun strokeIcon(
    name: String,
    block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()
