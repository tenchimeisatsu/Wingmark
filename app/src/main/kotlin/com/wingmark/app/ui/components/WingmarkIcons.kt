package com.wingmark.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Единый набор Material Icons для навигации, действий и признаков. */
object WingmarkIcons {
    val Field: ImageVector = Icons.Filled.Search
    val FieldSelected: ImageVector = Icons.Filled.Search
    val Catalog: ImageVector = Icons.AutoMirrored.Filled.MenuBook
    val CatalogSelected: ImageVector = Icons.AutoMirrored.Filled.MenuBook
    val Journal: ImageVector = Icons.Filled.History
    val JournalSelected: ImageVector = Icons.Filled.History
    val More: ImageVector = Icons.Filled.MoreHoriz
    val MoreSelected: ImageVector = Icons.Filled.MoreHoriz
    val Find: ImageVector = Field
    val Search: ImageVector = Icons.Outlined.Search
    val Mic: ImageVector = Icons.Outlined.Mic
    val Tune: ImageVector = Icons.Outlined.Tune
    val Map: ImageVector = Icons.Outlined.Map
    val Settings: ImageVector = Icons.Outlined.Settings
    val Backup: ImageVector = Icons.Outlined.FileUpload
    val Download: ImageVector = Icons.Outlined.FileDownload
    val Info: ImageVector = Icons.Outlined.Info
    val Update: ImageVector = Icons.Outlined.SystemUpdateAlt
    val Back: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack
    val Chevron: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight
    val ChevronLeft: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft
    val Play: ImageVector = Icons.Outlined.PlayArrow
    val Stop: ImageVector = Icons.Outlined.Stop
    val StopFilled: ImageVector = Icons.Filled.Stop
    val Bird: ImageVector by lazy { birdSilhouette() }
    val Check: ImageVector = Icons.Outlined.Check
    val Close: ImageVector = Icons.Outlined.Close
    val Add: ImageVector = Icons.Outlined.Add
    val Delete: ImageVector = Icons.Outlined.Delete
    val Camera: ImageVector = Icons.Outlined.PhotoCamera
    val Gallery: ImageVector = Icons.Outlined.PhotoLibrary
    val Calendar: ImageVector = Icons.Outlined.CalendarMonth
    val Clock: ImageVector = Icons.Outlined.Schedule
    val MyLocation: ImageVector = Icons.Outlined.Place
    val Forest: ImageVector = Icons.Outlined.Forest
    val Wetland: ImageVector = Icons.Outlined.WaterDrop
    val Water: ImageVector = Icons.Outlined.Water
    val FieldHabitat: ImageVector = Icons.Outlined.Grass
    val Urban: ImageVector = Icons.Outlined.LocationCity
    val Mountain: ImageVector = Icons.Outlined.Landscape
    val Tundra: ImageVector = Icons.Outlined.AcUnit
    val Coast: ImageVector = Icons.Outlined.BeachAccess
    val SeasonAny: ImageVector = Icons.Outlined.Tune
    val SeasonBreeding: ImageVector = Icons.Outlined.WbSunny
    val SeasonWinter: ImageVector = Icons.Outlined.AcUnit
    val SeasonMigration: ImageVector = Icons.Outlined.Landscape
}

private fun birdSilhouette(): ImageVector =
    ImageVector.Builder(
        name = "BirdSilhouette",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(4.2f, 13.6f)
            curveTo(4.2f, 10.4f, 6.8f, 8.2f, 10.2f, 8.6f)
            curveTo(11.6f, 8.8f, 12.8f, 7.8f, 14.2f, 6.2f)
            curveTo(14.8f, 7.6f, 14.4f, 8.8f, 13.6f, 9.6f)
            lineTo(20.4f, 10.6f)
            lineTo(13.6f, 11.6f)
            curveTo(14.6f, 13.2f, 14.2f, 15.2f, 12.4f, 16.6f)
            curveTo(10.4f, 18.2f, 7.6f, 17.8f, 6.2f, 16.2f)
            lineTo(3.2f, 18.4f)
            lineTo(5.2f, 15.2f)
            curveTo(4.6f, 14.8f, 4.2f, 14.2f, 4.2f, 13.6f)
            close()
            moveTo(11.4f, 10.6f)
            curveTo(11.4f, 10.1f, 11.8f, 9.7f, 12.3f, 9.7f)
            curveTo(12.8f, 9.7f, 13.2f, 10.1f, 13.2f, 10.6f)
            curveTo(13.2f, 11.1f, 12.8f, 11.5f, 12.3f, 11.5f)
            curveTo(11.8f, 11.5f, 11.4f, 11.1f, 11.4f, 10.6f)
            close()
        }
    }.build()
