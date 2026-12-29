package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.CircleShape
import com.wingmark.app.ui.components.WingmarkIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.wingmark.app.catalog.SpeciesPhoto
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
    var photoCredit by remember(speciesId, scientificName) {
        mutableStateOf<SpeciesPhoto?>(null)
    }
    val creditLabel = photoCredit?.attributionLine?.takeIf { it.isNotBlank() }
    WingmarkListRow(
        modifier = modifier,
        headline = commonNameRu,
        supporting =
            listOfNotNull(
                scientificName.takeIf { it.isNotBlank() },
                creditLabel,
            ).joinToString(". ").ifBlank { null },
        supportingContent = {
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
            SpeciesPhotoAttribution(credit = photoCredit)
        },
        meta = metaLine,
        onClick = onClick,
        leading = {
            if (speciesId != null) {
                SpeciesThumbnail(
                    speciesId = speciesId,
                    thumbnailAsset = thumbnailAsset,
                    scientificName = scientificName,
                    onCreditChange = { photoCredit = it },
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
                        WingmarkIcon(
                            imageVector = WingmarkIcons.Bird,
                            contentDescription = null,
                            tint = WingmarkTheme.colors.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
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
