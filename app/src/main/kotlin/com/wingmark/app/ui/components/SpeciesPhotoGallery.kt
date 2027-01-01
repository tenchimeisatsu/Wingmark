package com.wingmark.app.ui.components

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.wingmark.app.catalog.SpeciesPhoto
import com.wingmark.app.catalog.familyLabelRu
import com.wingmark.app.catalog.galleryForDisplay
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.model.Species
import kotlinx.coroutines.launch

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
        SpeciesPhotoFullscreen(
            species = species,
            photos = photos,
            initialPage = openIndex,
            onDismiss = { fullscreenIndex = null },
        )
    }
}

@Composable
fun SpeciesIdentifierPhotos(
    species: Species,
    photos: List<SpeciesPhoto>,
    loading: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val photos = photos.galleryForDisplay()
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val heroHeight = (screenHeight * 0.42f).coerceIn(260.dp, 380.dp)
    var fullscreenIndex by remember { mutableStateOf<Int?>(null) }
    val pagerState = rememberPagerState(pageCount = { photos.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()
    var fallbackCredit by remember(species.id) { mutableStateOf<SpeciesPhoto?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(heroHeight),
        ) {
            when {
                photos.isNotEmpty() -> {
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
                }
                else -> {
                    SpeciesThumbnail(
                        species = species,
                        modifier = Modifier.fillMaxSize(),
                        shape = SpeciesThumbnailShape.RoundedRect,
                        contentScale = ContentScale.Crop,
                        onCreditChange = { fallbackCredit = it },
                        placeholderSize = 88.dp,
                        allowRemoteResolve = !loading,
                    )
                }
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.28f),
                                0.45f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
            )
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 12.dp, top = 8.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .clickable(onClick = onNavigateBack),
                contentAlignment = Alignment.Center,
            ) {
                WingmarkIcon(
                    imageVector = WingmarkIcons.Back,
                    contentDescription = "Назад",
                    tint = Color(0xFF1C211C),
                    modifier = Modifier.size(22.dp),
                )
            }
            val currentPhoto =
                photos.getOrNull(pagerState.currentPage.coerceAtLeast(0)) ?: fallbackCredit
            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                WingmarkText(
                    text = species.commonNameRu,
                    style = WingmarkTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                WingmarkText(
                    text = "${species.scientificName} · ${familyLabelRu(species.familyRu)}",
                    style =
                        WingmarkTheme.typography.bodyMedium.copy(
                            fontStyle = FontStyle.Italic,
                        ),
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(top = 4.dp),
                )
                val credit =
                    identifierCreditLine(
                        photo = currentPhoto,
                        index = if (photos.isEmpty()) 0 else pagerState.currentPage,
                        total = photos.size,
                    )
                if (credit.isNotBlank()) {
                    WingmarkText(
                        text = credit,
                        style = WingmarkTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
        if (photos.size > 1) {
            LazyRow(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                contentPadding = PaddingValues(horizontal = WingmarkTheme.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(photos, key = { _, photo -> photo.url }) { index, photo ->
                    val selected = pagerState.currentPage == index
                    GalleryImage(
                        url = photo.previewUrl(),
                        contentDescription = species.commonNameRu,
                        modifier =
                            Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = WingmarkTheme.colors.accent,
                                            shape = RoundedCornerShape(16.dp),
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                },
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
    }

    val openIndex = fullscreenIndex
    if (openIndex != null && photos.isNotEmpty()) {
        SpeciesPhotoFullscreen(
            species = species,
            photos = photos,
            initialPage = openIndex,
            onDismiss = { fullscreenIndex = null },
        )
    }
}

@Composable
private fun SpeciesPhotoFullscreen(
    species: Species,
    photos: List<SpeciesPhoto>,
    initialPage: Int,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                // Иначе DialogLayout 1.7.5 после layout снова ставит окно по screenHeightDp.
                usePlatformDefaultWidth = true,
                decorFitsSystemWindows = false,
            ),
    ) {
        ConfigureFullscreenPhotoWindow()
        val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { photos.size })
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = photos.size > 1,
            ) { page ->
                ZoomableGalleryImage(
                    url = photos[page].galleryUrl(),
                    contentDescription = species.commonNameRu,
                )
            }
            WingmarkText(
                text = "${pagerState.currentPage + 1} / ${photos.size}",
                style = WingmarkTheme.typography.titleMedium,
                color = Color.White,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 20.dp),
            )
            val fullscreenPhoto = photos[pagerState.currentPage.coerceIn(0, photos.lastIndex)]
            val fullscreenAuthor = fullscreenPhoto.author.trim()
            val fullscreenLicense = fullscreenPhoto.license.trim()
            val fullscreenSource = fullscreenPhoto.sourceName.trim()
            if (fullscreenAuthor.isNotBlank() || fullscreenLicense.isNotBlank()) {
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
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
            }
            WingmarkIconButton(
                onClick = onDismiss,
                icon = WingmarkIcons.Close,
                contentDescription = "Закрыть",
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp),
            )
        }
    }
}

@Composable
internal fun ConfigureFullscreenPhotoWindow() {
    val view = LocalView.current
    SideEffect {
        stretchFullscreenPhotoWindow(view)
    }
    DisposableEffect(view) {
        val root = view.parent as? View
        val listener =
            View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                stretchFullscreenPhotoWindow(view)
            }
        root?.addOnLayoutChangeListener(listener)
        onDispose {
            root?.removeOnLayoutChangeListener(listener)
        }
    }
}

private fun stretchFullscreenPhotoWindow(composeView: View) {
    val dialogRoot = composeView.parent as? View ?: return
    val window = (dialogRoot as? DialogWindowProvider)?.window ?: return
    val (widthPx, heightPx) = physicalDisplaySize(composeView)
    val alreadyFullscreen =
        window.attributes.width == widthPx &&
            window.attributes.height == heightPx &&
            dialogRoot.width == widthPx &&
            dialogRoot.height == heightPx &&
            composeView.width == widthPx &&
            composeView.height == heightPx
    if (alreadyFullscreen) return
    window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
    WindowCompat.setDecorFitsSystemWindows(window, false)
    window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
    window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
    window.statusBarColor = android.graphics.Color.TRANSPARENT
    window.navigationBarColor = android.graphics.Color.TRANSPARENT
    window.attributes =
        window.attributes.apply {
            this.width = widthPx
            this.height = heightPx
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                fitInsetsSides = 0
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    window.setLayout(widthPx, heightPx)
    dialogRoot.layoutParams =
        (dialogRoot.layoutParams ?: ViewGroup.LayoutParams(widthPx, heightPx)).apply {
            width = widthPx
            height = heightPx
        }
    composeView.layoutParams =
        (composeView.layoutParams ?: ViewGroup.LayoutParams(widthPx, heightPx)).apply {
            width = widthPx
            height = heightPx
        }
    WindowCompat.getInsetsController(window, composeView).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
}

private fun physicalDisplaySize(view: View): Pair<Int, Int> {
    val windowManager =
        view.context.getSystemService(android.content.Context.WINDOW_SERVICE) as WindowManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val bounds = windowManager.currentWindowMetrics.bounds
        bounds.width() to bounds.height()
    } else {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        metrics.widthPixels to metrics.heightPixels
    }
}

private fun identifierCreditLine(
    photo: SpeciesPhoto?,
    index: Int,
    total: Int,
): String {
    if (photo == null) return ""
    return buildString {
        if (photo.creditLine.isNotBlank()) append(photo.creditLine)
        if (total > 1) {
            if (isNotEmpty()) append(" · ")
            append("${index + 1} / $total")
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
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var panAccum = Offset.Zero
                        var panning = false
                        val touchSlop = viewConfiguration.touchSlop
                        do {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (pressedCount >= 2) {
                                scale = (scale * zoomChange).coerceIn(1f, 5f)
                                if (scale > 1f) {
                                    offsetX += panChange.x
                                    offsetY += panChange.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                                event.changes.forEach { change -> change.consume() }
                            } else if (scale > 1f) {
                                panAccum += panChange
                                if (!panning && panAccum.getDistance() > touchSlop) {
                                    panning = true
                                }
                                if (panning) {
                                    offsetX += panChange.x
                                    offsetY += panChange.y
                                    event.changes.forEach { change -> change.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
        contentScale = ContentScale.Fit,
        backgroundColor = Color.Black,
    )
}

@Composable
private fun GalleryImage(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    backgroundColor: Color = WingmarkTheme.colors.primaryContainer,
) {
    val context = LocalContext.current
    SubcomposeAsyncImage(
        model =
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .build(),
        contentDescription = contentDescription,
        modifier = modifier.background(backgroundColor),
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
