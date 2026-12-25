package com.wingmark.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

/** Единый набор Material Icons для навигации, действий и признаков. */
object WingmarkIcons {
    val Field: ImageVector = Icons.Outlined.Terrain
    val FieldSelected: ImageVector = Icons.Filled.Terrain
    val Catalog: ImageVector = Icons.AutoMirrored.Outlined.MenuBook
    val CatalogSelected: ImageVector = Icons.AutoMirrored.Filled.MenuBook
    val Journal: ImageVector = Icons.Outlined.AutoStories
    val JournalSelected: ImageVector = Icons.Filled.AutoStories
    val More: ImageVector = Icons.Outlined.MoreHoriz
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
    val Back: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack
    val Chevron: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight
    val Play: ImageVector = Icons.Outlined.PlayArrow
    val Stop: ImageVector = Icons.Outlined.Stop
    val Bird: ImageVector = Icons.Outlined.Pets
    val Check: ImageVector = Icons.Outlined.Check
    val Forest: ImageVector = Icons.Outlined.Forest
    val Wetland: ImageVector = Icons.Outlined.WaterDrop
    val Water: ImageVector = Icons.Outlined.Water
    val FieldHabitat: ImageVector = Icons.Outlined.Grass
    val Urban: ImageVector = Icons.Outlined.LocationCity
    val Mountain: ImageVector = Icons.Outlined.Landscape
    val Tundra: ImageVector = Icons.Outlined.AcUnit
    val SeasonAny: ImageVector = Icons.Outlined.Tune
    val SeasonBreeding: ImageVector = Icons.Outlined.WbSunny
    val SeasonWinter: ImageVector = Icons.Outlined.AcUnit
    val SeasonMigration: ImageVector = Icons.Outlined.Landscape
}
