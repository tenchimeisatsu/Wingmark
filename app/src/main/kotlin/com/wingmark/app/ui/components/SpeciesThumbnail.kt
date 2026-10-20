package com.wingmark.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.SubcomposeAsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.wingmark.app.catalog.SpeciesIllustrationDiskCache
import com.wingmark.app.catalog.SpeciesImageResolver
import com.wingmark.app.di.SpeciesImageResolverEntryPoint
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.model.Species
import dagger.hilt.android.EntryPointAccessors
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SpeciesThumbnailShape {
    Circle,
    RoundedRect,
}

@Composable
fun SpeciesThumbnail(
    speciesId: String,
    thumbnailAsset: String?,
    modifier: Modifier = Modifier,
    size: Dp = WingmarkDimens.iconAvatarSize,
    shape: SpeciesThumbnailShape = SpeciesThumbnailShape.Circle,
    contentScale: ContentScale = ContentScale.Crop,
    scientificName: String? = null,
) {
    val resolver = rememberSpeciesImageResolver()
    val diskCache = rememberSpeciesIllustrationDiskCache()
    val scope = rememberCoroutineScope()
    val syncModel =
        remember(speciesId, thumbnailAsset, scientificName) {
            resolver.imageModel(
                speciesId = speciesId,
                thumbnailAsset = thumbnailAsset,
            )
        }
    var remoteModel by remember(speciesId, thumbnailAsset, scientificName) {
        mutableStateOf<Any?>(null)
    }
    var resolvingRemote by remember(speciesId, thumbnailAsset, scientificName) {
        mutableStateOf(false)
    }
    LaunchedEffect(speciesId, thumbnailAsset, scientificName, syncModel) {
        remoteModel = null
        if (syncModel != null) {
            resolvingRemote = false
            return@LaunchedEffect
        }
        val name = scientificName?.trim().orEmpty()
        if (name.isEmpty()) {
            resolvingRemote = false
            return@LaunchedEffect
        }
        resolvingRemote = true
        remoteModel = diskCache.resolveRemoteDisplayUrl(name)
        resolvingRemote = false
    }
    val model = syncModel ?: remoteModel
    val clipShape =
        when (shape) {
            SpeciesThumbnailShape.Circle -> CircleShape
            SpeciesThumbnailShape.RoundedRect -> RoundedCornerShape(12.dp)
        }
    val boundsModifier =
        if (modifier == Modifier) {
            Modifier.size(size)
        } else {
            modifier
        }
    val context = LocalContext.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier =
            boundsModifier
                .clip(clipShape)
                .background(WingmarkTheme.colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        val widthPx = with(density) { maxWidth.roundToPx().coerceAtLeast(1) }
        val heightPx = with(density) { maxHeight.roundToPx().coerceAtLeast(1) }
        when {
            model == null && resolvingRemote -> {
                WingmarkLoadingIndicator(modifier = Modifier.size(20.dp))
            }
            model == null -> {
                SpeciesThumbnailPlaceholder(modifier = Modifier.size(24.dp))
            }
            else -> {
            SubcomposeAsyncImage(
                model =
                    ImageRequest
                        .Builder(context)
                        .data(model)
                        .size(widthPx, heightPx)
                        .crossfade(true)
                        .listener(
                            onSuccess = { _, result ->
                                if (model is File || diskCache.hasLocalImage(speciesId)) {
                                    return@listener
                                }
                                scope.launch {
                                    val bitmap =
                                        withContext(Dispatchers.Default) {
                                            result.drawable.toBitmap()
                                        }
                                    diskCache.persistFromBitmap(
                                        speciesId = speciesId,
                                        bitmap = bitmap,
                                    )
                                }
                            },
                        )
                        .build(),
                imageLoader = context.imageLoader,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                loading = {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        WingmarkLoadingIndicator(modifier = Modifier.size(20.dp))
                    }
                },
                error = {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        SpeciesThumbnailPlaceholder(modifier = Modifier.size(24.dp))
                    }
                },
            )
            }
        }
    }
}

@Composable
fun SpeciesThumbnail(
    species: Species,
    modifier: Modifier = Modifier,
    size: Dp = WingmarkDimens.iconAvatarSize,
    shape: SpeciesThumbnailShape = SpeciesThumbnailShape.Circle,
    contentScale: ContentScale = ContentScale.Crop,
) {
    SpeciesThumbnail(
        speciesId = species.id,
        thumbnailAsset = species.thumbnailAsset,
        scientificName = species.scientificName,
        modifier = modifier,
        size = size,
        shape = shape,
        contentScale = contentScale,
    )
}

@Composable
private fun rememberSpeciesImageResolver(): SpeciesImageResolver {
    val context = LocalContext.current.applicationContext
    return remember {
        EntryPointAccessors.fromApplication(
            context,
            SpeciesImageResolverEntryPoint::class.java,
        ).speciesImageResolver()
    }
}

@Composable
private fun rememberSpeciesIllustrationDiskCache(): SpeciesIllustrationDiskCache {
    val context = LocalContext.current.applicationContext
    return remember {
        EntryPointAccessors.fromApplication(
            context,
            SpeciesImageResolverEntryPoint::class.java,
        ).speciesIllustrationDiskCache()
    }
}

@Composable
private fun SpeciesThumbnailPlaceholder(modifier: Modifier = Modifier) {
    WingmarkIcon(
        imageVector = Icons.Outlined.Eco,
        contentDescription = null,
        tint = WingmarkTheme.colors.onPrimaryContainer,
        modifier = modifier,
    )
}
