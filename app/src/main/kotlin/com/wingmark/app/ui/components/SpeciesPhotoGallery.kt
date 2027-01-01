package com.wingmark.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.galleryForDisplay
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.model.Species

@Composable
fun SpeciesPhotoGallery(
    species: Species,
    photos: List<SpeciesPhoto>,
    loading: Boolean,
    modifier: Modifier = Modifier,
    heroOverlay: Boolean = false,
) {
    val photos = photos.galleryForDisplay()
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val galleryHeight =
        if (heroOverlay) {
            (screenHeight * 0.46f).coerceIn(280.dp, 420.dp)
        } else if (wide) {
            (screenHeight * 0.42f).coerceIn(260.dp, 380.dp)
        } else {
            (screenHeight * 0.40f).coerceIn(220.dp, 360.dp)
        }
    var fullscreenIndex by remember { mutableStateOf<Int?>(null) }
    var heroCredit by remember(species.id) { mutableStateOf<SpeciesPhoto?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            photos.isNotEmpty() -> {
                val pagerState = rememberPagerState(pageCount = { photos.size })
                Box(
                    modifier =
                        Modifier
                            .widthIn(
                                max =
                                    if (heroOverlay || !wide) {
                                        androidx.compose.ui.unit.Dp.Unspecified
                                    } else {
                                        720.dp
                                    },
                            )
                            .fillMaxWidth()
                            .height(galleryHeight),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        GalleryImage(
                            url = photos[page].galleryUrl(),
                            contentDescription = species.commonNameRu,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .clickable { fullscreenIndex = page },
                            contentScale = ContentScale.Crop,
                        )
                    }
                    if (heroOverlay) {
                        val current = photos[pagerState.currentPage.coerceIn(0, photos.lastIndex)]
                        SightingHeroCaption(
                            species = species,
                            creditLine = current.creditLine,
                            pageLabel =
                                if (photos.size > 1) {
                                    "${pagerState.currentPage + 1} / ${photos.size}"
                                } else {
                                    null
                                },
                            modifier = Modifier.align(Alignment.BottomStart),
                        )
                    }
                }
                if (!heroOverlay) {
                    val current = photos[pagerState.currentPage.coerceIn(0, photos.lastIndex)]
                    val caption =
                        buildString {
                            if (photos.size > 1) {
                                append("${pagerState.currentPage + 1} / ${photos.size}")
                            }
                            if (current.creditLine.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(current.creditLine)
                            }
                        }
                    if (caption.isNotBlank()) {
                        WingmarkText(
                            text = caption,
                            style = WingmarkTheme.typography.bodySmall,
                            color = WingmarkTheme.colors.onSurfaceVariant,
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 8.dp,
                                ),
                        )
                    }
                }
            }
            loading -> {
                Box(
                    modifier =
                        Modifier
                            .widthIn(
                                max =
                                    if (heroOverlay || !wide) {
                                        androidx.compose.ui.unit.Dp.Unspecified
                                    } else {
                                        720.dp
                                    },
                            )
                            .fillMaxWidth()
                            .height(galleryHeight),
                ) {
                    SpeciesThumbnail(
                        species = species,
                        modifier = Modifier.fillMaxSize(),
                        shape = SpeciesThumbnailShape.RoundedRect,
                        contentScale = ContentScale.Crop,
                        placeholderSize = 88.dp,
                        allowRemoteResolve = false,
                    )
                    if (heroOverlay) {
                        SightingHeroCaption(
                            species = species,
                            creditLine = "",
                            modifier = Modifier.align(Alignment.BottomStart),
                        )
                    }
                }
            }
            else -> {
                Column(
                    modifier =
                        Modifier
                            .widthIn(
                                max =
                                    if (heroOverlay || !wide) {
                                        androidx.compose.ui.unit.Dp.Unspecified
                                    } else {
                                        720.dp
                                    },
                            )
                            .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(galleryHeight),
                    ) {
                        SpeciesThumbnail(
                            species = species,
                            modifier = Modifier.fillMaxSize(),
                            shape = SpeciesThumbnailShape.RoundedRect,
                            contentScale = ContentScale.Crop,
                            onCreditChange = { heroCredit = it },
                            placeholderSize = 88.dp,
                        )
                        if (heroOverlay) {
                            SightingHeroCaption(
                                species = species,
                                creditLine = heroCredit?.creditLine.orEmpty(),
                                modifier = Modifier.align(Alignment.BottomStart),
                            )
                        }
                    }
                    if (!heroOverlay) {
                        SpeciesPhotoAttribution(
                            credit = heroCredit,
                            modifier =
                                Modifier.padding(
                                    horizontal = WingmarkTheme.screenHorizontal,
                                    vertical = 8.dp,
                                ),
                        )
                    }
                }
            }
        }
    }

    val openIndex = fullscreenIndex
    if (openIndex != null && photos.isNotEmpty()) {
        Dialog(
            onDismissRequest = { fullscreenIndex = null },
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
        ) {
            val pagerState = rememberPagerState(initialPage = openIndex, pageCount = { photos.size })
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black)
                        .safeDrawingPadding(),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    ZoomableGalleryImage(
                        url = photos[page].galleryUrl(),
                        contentDescription = species.commonNameRu,
                    )
                }
                WingmarkText(
                    text = "${pagerState.currentPage + 1} / ${photos.size}",
                    style = WingmarkTheme.typography.titleMedium,
                    color = androidx.compose.ui.graphics.Color.White,
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 20.dp),
                )
                val fullscreenPhoto = photos[pagerState.currentPage.coerceIn(0, photos.lastIndex)]
                val fullscreenAuthor = fullscreenPhoto.author.trim()
                val fullscreenLicense = fullscreenPhoto.license.trim()
                val fullscreenSource = fullscreenPhoto.sourceName.trim()
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    WingmarkText(
                        text = species.commonNameRu,
                        style = WingmarkTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    if (fullscreenAuthor.isNotBlank()) {
                        WingmarkText(
                            text = fullscreenAuthor,
                            style = WingmarkTheme.typography.bodySmall,
                            color = Color.White,
                        )
                    }
                    if (fullscreenLicense.isNotBlank()) {
                        WingmarkText(
                            text = fullscreenLicense,
                            style = WingmarkTheme.typography.bodySmall,
                            color = Color.White,
                        )
                    }
                    if (fullscreenSource.isNotBlank()) {
                        WingmarkText(
                            text = fullscreenSource,
                            style = WingmarkTheme.typography.bodySmall,
                            color = Color.White,
                        )
                    }
                }
                com.wingmark.app.ui.components.WingmarkIconButton(
                    onClick = { fullscreenIndex = null },
                    icon = WingmarkIcons.Close,
                    contentDescription = "Закрыть",
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun SightingHeroCaption(
    species: Species,
    creditLine: String,
    modifier: Modifier = Modifier,
    pageLabel: String? = null,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f),
                            ),
                    ),
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        WingmarkText(
            text = species.commonNameRu,
            style = WingmarkTheme.typography.headlineSmall,
            color = Color.White,
        )
        if (species.scientificName.isNotBlank()) {
            WingmarkText(
                text = species.scientificName,
                style =
                    WingmarkTheme.typography.bodyMedium.copy(
                        fontStyle = FontStyle.Italic,
                    ),
                color = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        val credit =
            listOfNotNull(
                creditLine.takeIf { it.isNotBlank() },
                pageLabel,
            ).joinToString(" · ")
        if (credit.isNotBlank()) {
            WingmarkText(
                text = credit,
                style = WingmarkTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.86f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ZoomableGalleryImage(
    url: String,
    contentDescription: String,
) {
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    val transformState =
        rememberTransformableState { zoomChange, panChange, _ ->
            scale = (scale * zoomChange).coerceIn(1f, 5f)
            if (scale > 1f) {
                offsetX += panChange.x
                offsetY += panChange.y
            } else {
                offsetX = 0f
                offsetY = 0f
            }
        }
    GalleryImage(
        url = url,
        contentDescription = contentDescription,
        modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                }
                .transformable(transformState),
        contentScale = ContentScale.Fit,
    )
}

@Composable
private fun GalleryImage(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model =
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .build(),
        contentDescription = contentDescription,
        modifier = modifier.background(WingmarkTheme.colors.primaryContainer),
        contentScale = contentScale,
        loading = {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WingmarkLoadingIndicator()
            }
        },
        error = {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                WingmarkLogoSilhouette(
                    modifier = Modifier.size(88.dp),
                    tint = WingmarkTheme.colors.onPrimaryContainer,
                )
            }
        },
    )
}
