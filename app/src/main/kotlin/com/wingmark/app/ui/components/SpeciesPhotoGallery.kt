package com.wingmark.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.model.Species

@Composable
fun SpeciesPhotoGallery(
    species: Species,
    photos: List<SpeciesPhoto>,
    loading: Boolean,
    modifier: Modifier = Modifier,
) {
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val galleryHeight = (screenHeight * 0.48f).coerceIn(280.dp, 460.dp)
    var fullscreenIndex by remember { mutableStateOf<Int?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        when {
            photos.isNotEmpty() -> {
                val pagerState = rememberPagerState(pageCount = { photos.size })
                HorizontalPager(
                    state = pagerState,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(galleryHeight),
                ) { page ->
                    GalleryImage(
                        url = photos[page].url,
                        contentDescription = species.commonNameRu,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .clickable { fullscreenIndex = page },
                    )
                }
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
            loading -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(galleryHeight)
                            .background(WingmarkTheme.colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    WingmarkLoadingIndicator()
                }
            }
            else -> {
                SpeciesThumbnail(
                    species = species,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(galleryHeight),
                    shape = SpeciesThumbnailShape.RoundedRect,
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }

    val openIndex = fullscreenIndex
    if (openIndex != null && photos.isNotEmpty()) {
        Dialog(
            onDismissRequest = { fullscreenIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            val pagerState = rememberPagerState(initialPage = openIndex, pageCount = { photos.size })
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(WingmarkTheme.colors.background)
                        .clickable { fullscreenIndex = null },
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    GalleryImage(
                        url = photos[page].url,
                        contentDescription = species.commonNameRu,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
    }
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
                WingmarkIcon(
                    imageVector = WingmarkIcons.Bird,
                    contentDescription = null,
                    tint = WingmarkTheme.colors.onPrimaryContainer,
                )
            }
        },
    )
}
