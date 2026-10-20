package com.wingmark.app.ui.identify.manual

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.Grass
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wingmark.app.R
import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.theme.WingmarkTheme

private val LeadingSlotSize = 32.dp

@Composable
fun TraitOptionLeading(
    traitKey: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(LeadingSlotSize),
        contentAlignment = Alignment.Center,
    ) {
        when (traitKey) {
            SpeciesTraitKeys.SIZE -> BirdSizeIndicator(value)
            SpeciesTraitKeys.PRIMARY_COLOR, SpeciesTraitKeys.LEG_COLOR ->
                PlumageColorSwatch(value)
            else ->
                TraitOptionIcon(
                    imageVector = iconForTraitValue(traitKey, value),
                    contentDescription = null,
                )
        }
    }
}

@Composable
private fun TraitOptionIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    WingmarkIcon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier.size(26.dp),
        tint = WingmarkTheme.colors.primary,
    )
}

@Composable
private fun BirdSizeIndicator(
    value: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(LeadingSlotSize),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(birdSizeIconRes(value)),
            contentDescription = null,
            modifier = Modifier.size(birdSizeIconDp(value)),
            tint = WingmarkTheme.colors.primary,
        )
    }
}

private fun birdSizeIconRes(value: String): Int =
    when (value) {
        "tiny" -> R.drawable.ic_size_ref_tiny
        "sparrow" -> R.drawable.ic_size_ref_sparrow
        "thrush" -> R.drawable.ic_size_ref_thrush
        "crow" -> R.drawable.ic_size_ref_crow
        "goose" -> R.drawable.ic_size_ref_goose
        "eagle" -> R.drawable.ic_size_ref_eagle
        else -> R.drawable.ic_size_ref_thrush
    }

private fun birdSizeIconDp(value: String): Dp =
    when (value) {
        "tiny" -> 20.dp
        "sparrow" -> 22.dp
        "thrush" -> 24.dp
        "crow" -> 26.dp
        "goose" -> 28.dp
        "eagle" -> 30.dp
        else -> 24.dp
    }

@Composable
private fun PlumageColorSwatch(
    value: String,
    modifier: Modifier = Modifier,
) {
    if (value == "multicolor") {
        Box(
            modifier =
                modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFE53935),
                                Color(0xFFFB8C00),
                                Color(0xFFFDD835),
                                Color(0xFF43A047),
                                Color(0xFF1E88E5),
                                Color(0xFF8E24AA),
                                Color(0xFFE53935),
                            ),
                        ),
                    )
                    .border(1.dp, WingmarkTheme.colors.outlineVariant, CircleShape),
        )
        return
    }

    val fill = plumageColor(value)
    val needsBorder = value == "white" || value == "yellow"
    Box(
        modifier =
            modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(fill)
                .then(
                    if (needsBorder) {
                        Modifier.border(1.dp, WingmarkTheme.colors.outlineVariant, CircleShape)
                    } else {
                        Modifier
                    },
                ),
    )
}

private fun plumageColor(value: String): Color =
    when (value) {
        "black", "dark" -> Color(0xFF212121)
        "white" -> Color(0xFFF5F5F5)
        "brown" -> Color(0xFF6D4C2F)
        "gray" -> Color(0xFF9E9E9E)
        "green" -> Color(0xFF388E3C)
        "blue" -> Color(0xFF1976D2)
        "red" -> Color(0xFFC62828)
        "yellow" -> Color(0xFFFBC02D)
        "orange" -> Color(0xFFEF6C00)
        "pink" -> Color(0xFFF48FB1)
        else -> Color(0xFF9E9E9E)
    }

private fun iconForTraitValue(
    traitKey: String,
    value: String,
): ImageVector =
    when (traitKey) {
        SpeciesTraitKeys.HABITAT -> habitatIcon(value)
        SpeciesTraitKeys.BEAK_SHAPE -> beakIcon(value)
        SpeciesTraitKeys.SEASON_HINT -> seasonIcon(value)
        else -> Icons.Outlined.MoreHoriz
    }

private fun habitatIcon(value: String): ImageVector =
    when (value) {
        "forest" -> Icons.Outlined.Forest
        "wetland" -> Icons.Outlined.WaterDrop
        "water" -> Icons.Outlined.Water
        "field" -> Icons.Outlined.Grass
        "urban" -> Icons.Outlined.LocationCity
        "mountain" -> Icons.Outlined.Terrain
        "tundra" -> Icons.Outlined.AcUnit
        else -> Icons.Outlined.Landscape
    }

private fun beakIcon(value: String): ImageVector =
    when (value) {
        "thin" -> Icons.Outlined.HorizontalRule
        "medium" -> Icons.Outlined.MoreHoriz
        "hooked" -> Icons.AutoMirrored.Outlined.CallMade
        "flat" -> Icons.Outlined.ViewAgenda
        "crossbill" -> Icons.Outlined.Close
        else -> Icons.Outlined.HorizontalRule
    }

private fun seasonIcon(value: String): ImageVector =
    when (value) {
        SpeciesTraitKeys.SEASON_ANY -> Icons.Outlined.AllInclusive
        "breeding" -> Icons.Outlined.Home
        "winter" -> Icons.Outlined.AcUnit
        "migration" -> Icons.Outlined.FlightTakeoff
        else -> Icons.Outlined.AllInclusive
    }
