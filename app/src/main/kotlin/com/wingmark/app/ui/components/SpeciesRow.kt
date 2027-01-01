package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import com.wingmark.app.ui.components.WingmarkIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.core.model.Species

@Composable
fun SpeciesRow(
    species: Species,
    modifier: Modifier = Modifier,
    metaLine: String? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    SpeciesRow(
        speciesId = species.id,
        thumbnailAsset = species.thumbnailAsset,
        commonNameRu = species.commonNameRu,
        scientificName = species.scientificName,
        metaLine = metaLine,
        showChevron = showChevron,
        modifier = modifier,
        onClick = onClick,
    )
}

@Composable
fun SpeciesRow(
    commonNameRu: String,
    scientificName: String,
    modifier: Modifier = Modifier,
    speciesId: String? = null,
    thumbnailAsset: String? = null,
    metaLine: String? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    WingmarkListRow(
        modifier = modifier,
        headline = commonNameRu,
        supporting =
            listOfNotNull(
                scientificName.takeIf { it.isNotBlank() },
                metaLine,
            ).joinToString(". ").ifBlank { null },
        supportingContent = {
            Column {
                if (scientificName.isNotBlank()) {
                    WingmarkText(
                        text = scientificName,
                        style =
                            WingmarkTheme.typography.bodyMedium.copy(
                                fontStyle = FontStyle.Italic,
                            ),
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                if (metaLine != null) {
                    WingmarkText(
                        text = metaLine,
                        style = WingmarkTheme.typography.labelLarge,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        },
        onClick = onClick,
        leading = {
            if (speciesId != null) {
                SpeciesThumbnail(
                    speciesId = speciesId,
                    thumbnailAsset = thumbnailAsset,
                    scientificName = scientificName,
                )
            } else {
                WingmarkSurface(
                    modifier = Modifier.size(WingmarkDimens.iconAvatarSize),
                    shape = CircleShape,
                    color = WingmarkTheme.colors.primaryContainer,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        WingmarkLogoSilhouette(
                            modifier = Modifier.size(28.dp),
                            tint = WingmarkTheme.colors.onPrimaryContainer,
                        )
                    }
                }
            }
        },
        trailing =
            if (showChevron && onClick != null) {
                {
                    WingmarkIcon(
                        imageVector = WingmarkIcons.Chevron,
                        contentDescription = null,
                        tint = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else {
                null
            },
    )
}
