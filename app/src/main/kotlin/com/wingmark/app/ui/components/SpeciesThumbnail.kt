package com.wingmark.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.SpeciesPhotoSidecar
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
    onCreditChange: ((SpeciesPhoto?) -> Unit)? = null,
    placeholderSize: Dp = 28.dp,
) {
    val diskCache = rememberOptionalSpeciesIllustrationDiskCache()
    val scope = rememberCoroutineScope()
    val resolved = rememberResolvedSpeciesThumbnail(speciesId, scientificName, diskCache)
    val localFile = resolved.localFile
    val remotePhoto = resolved.remotePhoto
    val resolvingRemote = resolved.resolvingRemote
    // Показываем кадр только вместе с автором и открытой лицензией.
    val model = localFile ?: remotePhoto?.url
    val credit = resolved.credit
    LaunchedEffect(credit) {
        onCreditChange?.invoke(credit)
    }
    val clipShape =
        when (shape) {
            SpeciesThumbnailShape.Circle -> RoundedCornerShape(16.dp)
            SpeciesThumbnailShape.RoundedRect -> RoundedCornerShape(0.dp)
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
                SpeciesThumbnailPlaceholder(modifier = Modifier.size(placeholderSize))
            }
            else -> {
                SubcomposeAsyncImage(
                    model =
                        ImageRequest
                            .Builder(context)
                            .data(model)
                            .size(widthPx, heightPx)
                            .memoryCacheKey("species-thumb-$speciesId-v${SpeciesPhotoSidecar.SELECTION_VERSION}")
                            .diskCacheKey("species-thumb-$speciesId-v${SpeciesPhotoSidecar.SELECTION_VERSION}")
                            .crossfade(false)
                            .listener(
                                onSuccess = { _, result ->
                                    val cache = diskCache
                                    val photo = credit
                                    if (model is File || cache == null || photo == null) {
                                        return@listener
                                    }
                                    scope.launch {
                                        val alreadySaved =
                                            withContext(Dispatchers.IO) {
                                                cache.hasLocalImage(speciesId)
                                            }
                                        if (alreadySaved) return@launch
                                        val bitmap =
                                            withContext(Dispatchers.Default) {
                                                result.drawable.toBitmap()
                                            }
                                        cache.persistFromBitmap(
                                            speciesId = speciesId,
                                            bitmap = bitmap,
                                            photo = photo,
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
                            SpeciesThumbnailPlaceholder(modifier = Modifier.size(placeholderSize))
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
    onCreditChange: ((SpeciesPhoto?) -> Unit)? = null,
    placeholderSize: Dp = 28.dp,
) {
    SpeciesThumbnail(
        speciesId = species.id,
        thumbnailAsset = species.thumbnailAsset,
        scientificName = species.scientificName,
        modifier = modifier,
        size = size,
        shape = shape,
        contentScale = contentScale,
        onCreditChange = onCreditChange,
        placeholderSize = placeholderSize,
    )
}

internal data class ResolvedSpeciesThumbnail(
    val localFile: File?,
    val remotePhoto: SpeciesPhoto?,
    val resolvingRemote: Boolean,
    val credit: SpeciesPhoto?,
)

@Composable
internal fun rememberResolvedSpeciesThumbnail(
    speciesId: String,
    scientificName: String?,
    diskCache: SpeciesIllustrationDiskCache? = rememberOptionalSpeciesIllustrationDiskCache(),
): ResolvedSpeciesThumbnail {
    val localCredit =
        remember(speciesId) {
            diskCache?.readCredit(speciesId)
        }
    val localFile =
        remember(speciesId, localCredit) {
            diskCache?.localImageFile(speciesId)?.takeIf {
                it.isFile && localCredit?.isBirdPhoto() == true
            }
        }
    val cachedRemote = scientificName?.let { diskCache?.peekRemotePhoto(it) }?.takeIf { it.isBirdPhoto() }
    var remotePhoto by remember(speciesId, scientificName) {
        mutableStateOf(cachedRemote)
    }
    var resolvingRemote by remember(speciesId, scientificName) {
        mutableStateOf(localFile == null && cachedRemote == null)
    }
    LaunchedEffect(speciesId, scientificName) {
        if (localFile != null) {
            resolvingRemote = false
            return@LaunchedEffect
        }
        val name = scientificName?.trim().orEmpty()
        if (name.isEmpty() || diskCache == null) {
            resolvingRemote = false
            return@LaunchedEffect
        }
        if (remotePhoto == null) {
            resolvingRemote = true
            remotePhoto = diskCache.resolveRemotePhoto(name, speciesId)
        }
        resolvingRemote = false
    }
    return ResolvedSpeciesThumbnail(
        localFile = localFile,
        remotePhoto = remotePhoto,
        resolvingRemote = resolvingRemote,
        credit = localCredit?.takeIf { it.isBirdPhoto() } ?: remotePhoto?.takeIf { it.isBirdPhoto() },
    )
}

@Composable
fun SpeciesPhotoAttribution(
    credit: SpeciesPhoto?,
    modifier: Modifier = Modifier,
) {
    val author = credit?.author?.trim().orEmpty()
    val license = credit?.license?.trim().orEmpty()
    if (author.isBlank() && license.isBlank()) return
    Column(modifier = modifier) {
        if (author.isNotBlank()) {
            WingmarkText(
                text = author,
                style = WingmarkTheme.typography.labelSmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
        if (license.isNotBlank()) {
            WingmarkText(
                text = license,
                style = WingmarkTheme.typography.labelSmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun rememberOptionalSpeciesImageResolver(): SpeciesImageResolver? {
    val context = LocalContext.current.applicationContext
    return remember {
        runCatching {
            EntryPointAccessors.fromApplication(
                context,
                SpeciesImageResolverEntryPoint::class.java,
            ).speciesImageResolver()
        }.getOrNull()
    }
}

@Composable
internal fun rememberOptionalSpeciesIllustrationDiskCache(): SpeciesIllustrationDiskCache? {
    val context = LocalContext.current.applicationContext
    return remember {
        runCatching {
            EntryPointAccessors.fromApplication(
                context,
                SpeciesImageResolverEntryPoint::class.java,
            ).speciesIllustrationDiskCache()
        }.getOrNull()
    }
}

@Composable
private fun SpeciesThumbnailPlaceholder(modifier: Modifier = Modifier) {
    WingmarkLogoSilhouette(
        modifier = modifier,
        tint = WingmarkTheme.colors.onPrimaryContainer,
    )
}
