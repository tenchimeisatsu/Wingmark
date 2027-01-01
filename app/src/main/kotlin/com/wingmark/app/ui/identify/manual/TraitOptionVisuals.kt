package com.wingmark.app.ui.identify.manual

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.wingmark.app.domain.manual.SpeciesTraitKeys
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.theme.WingmarkTheme

private val LeadingSlotSize = 48.dp

fun traitShowsLeading(traitKey: String): Boolean =
    traitKey != SpeciesTraitKeys.SIZE && traitKey != SpeciesTraitKeys.BEAK_SHAPE

@Composable
fun TraitOptionLeading(
    traitKey: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    if (!traitShowsLeading(traitKey)) return
    Box(
        modifier = modifier.size(LeadingSlotSize),
        contentAlignment = Alignment.Center,
    ) {
        when (traitKey) {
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
        "multicolor" -> Color(0xFF8E24AA)
        else -> Color(0xFF9E9E9E)
    }

private fun iconForTraitValue(
    traitKey: String,
    value: String,
): ImageVector =
    when (traitKey) {
        SpeciesTraitKeys.HABITAT -> habitatIcon(value)
        SpeciesTraitKeys.SEASON_HINT -> seasonIcon(value)
        else -> WingmarkIcons.Tune
    }

private fun habitatIcon(value: String): ImageVector =
    when (value) {
        "forest" -> WingmarkIcons.Forest
        "wetland" -> WingmarkIcons.Wetland
        "water" -> WingmarkIcons.Water
        "field" -> WingmarkIcons.FieldHabitat
        "urban" -> WingmarkIcons.Urban
        "mountain" -> WingmarkIcons.Mountain
        "tundra" -> WingmarkIcons.Tundra
        "coast" -> WingmarkIcons.Coast
        else -> WingmarkIcons.Map
    }

private fun seasonIcon(value: String): ImageVector =
    when (value) {
        SpeciesTraitKeys.SEASON_ANY -> WingmarkIcons.SeasonAny
        "breeding" -> WingmarkIcons.SeasonBreeding
        "winter" -> WingmarkIcons.SeasonWinter
        "migration" -> WingmarkIcons.SeasonMigration
        else -> WingmarkIcons.Journal
    }
