package com.wingmark.app.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.wingmark.app.ui.components.ConfigureFullscreenPhotoWindow
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkLoadingIndicator
import com.wingmark.app.ui.components.WingmarkModalSheet
import com.wingmark.app.ui.components.WingmarkSecondaryButton
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkTheme
import com.wingmark.core.model.SightingPhoto
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SightingOwnPhotosCard(
    photos: List<SightingPhoto>,
    adding: Boolean,
    onAdd: (() -> Unit)? = null,
    onOpenPhoto: (index: Int) -> Unit,
    onDeletePhoto: ((photoId: String) -> Unit)? = null,
    framed: Boolean = true,
) {
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            WingmarkText(
                text = "Мои фото",
                style = WingmarkTheme.typography.labelLarge,
                color = WingmarkTheme.colors.primary,
            )
            FlowRow(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                photos.forEachIndexed { index, photo ->
                    OwnPhotoThumb(
                        path = photo.filePath,
                        onClick = { onOpenPhoto(index) },
                        onDelete = onDeletePhoto?.let { delete -> { delete(photo.id) } },
                    )
                }
                if (onAdd != null) {
                    AddPhotoTile(
                        enabled = !adding,
                        onClick = onAdd,
                    )
                }
            }
            if (adding) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WingmarkLoadingIndicator(size = 18.dp)
                    WingmarkText(
                        text = "Сохраняем фото…",
                        style = WingmarkTheme.typography.bodySmall,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                    )
                }
            }
            WingmarkText(
                text = "Сжатые копии хранятся только на этом телефоне",
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
    if (framed) {
        WingmarkListGroup(modifier = Modifier.padding(bottom = 10.dp), content = { body() })
    } else {
        WingmarkSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = WingmarkTheme.shapes.large,
            color = WingmarkTheme.colors.surface,
        ) {
            body()
        }
    }
}

@Composable
fun SightingOwnPhotosGallery(
    photos: List<SightingPhoto>,
    onOpenPhoto: (index: Int) -> Unit,
) {
    if (photos.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { photos.size })
    WingmarkListGroup(modifier = Modifier.padding(bottom = 10.dp)) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            WingmarkText(
                text = "Мои фото",
                style = WingmarkTheme.typography.labelLarge,
                color = WingmarkTheme.colors.primary,
            )
            Box(
                modifier =
                    Modifier
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(WingmarkTheme.colors.primaryContainer),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = photos.size > 1,
                ) { page ->
                    OwnPhotoGalleryPage(
                        path = photos[page].filePath,
                        onClick = { onOpenPhoto(page) },
                    )
                }
                if (photos.size > 1) {
                    WingmarkText(
                        text = "${pagerState.currentPage + 1} / ${photos.size}",
                        style = WingmarkTheme.typography.labelMedium,
                        color = Color.White,
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF292929).copy(alpha = 0.72f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            WingmarkText(
                text = "Сжатые копии хранятся только на этом телефоне",
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun OwnPhotoGalleryPage(
    path: String,
    onClick: () -> Unit,
) {
    val exists = File(path).isFile
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clickable(enabled = exists, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (exists) {
            val context = LocalContext.current
            SubcomposeAsyncImage(
                model =
                    ImageRequest.Builder(context)
                        .data(File(path))
                        .crossfade(true)
                        .build(),
                contentDescription = "Моё фото",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        WingmarkLoadingIndicator(size = 18.dp)
                    }
                },
            )
        } else {
            WingmarkText(
                text = "Нет файла",
                style = WingmarkTheme.typography.labelSmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OwnPhotoThumb(
    path: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val exists = File(path).isFile
    Box(
        modifier =
            Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WingmarkTheme.colors.primaryContainer)
                .clickable(enabled = exists, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (exists) {
            val context = LocalContext.current
            SubcomposeAsyncImage(
                model =
                    ImageRequest.Builder(context)
                        .data(File(path))
                        .crossfade(true)
                        .build(),
                contentDescription = "Моё фото",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        WingmarkLoadingIndicator(size = 18.dp)
                    }
                },
            )
        } else {
            WingmarkText(
                text = "Нет файла",
                style = WingmarkTheme.typography.labelSmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
        if (onDelete != null) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF292929))
                        .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                WingmarkIcon(
                    imageVector = WingmarkIcons.Close,
                    contentDescription = "Удалить фото",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun AddPhotoTile(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(WingmarkTheme.colors.primaryContainer)
                .clickable(enabled = enabled, onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier =
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(WingmarkTheme.colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            WingmarkIcon(
                imageVector = WingmarkIcons.Add,
                contentDescription = "Добавить фото",
                tint = WingmarkTheme.colors.onPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
        WingmarkText(
            text = "Ещё",
            style = WingmarkTheme.typography.labelMedium,
            color = WingmarkTheme.colors.primary,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
fun SightingAddPhotosSheet(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
) {
    WingmarkModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 8.dp),
        ) {
            WingmarkText(
                text = "Добавить фото",
                style = WingmarkTheme.typography.headlineSmall,
            )
            WingmarkText(
                text = "К этой встрече. Фото справочника не меняются.",
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            AddPhotoActionRow(
                icon = WingmarkIcons.Camera,
                title = "Сделать фото",
                subtitle = "Камера телефона",
                onClick = onTakePhoto,
            )
            AddPhotoActionRow(
                icon = WingmarkIcons.Gallery,
                title = "Выбрать из галереи",
                subtitle = "Можно несколько снимков сразу",
                onClick = onPickGallery,
                modifier = Modifier.padding(top = 8.dp),
            )
            WingmarkText(
                text =
                    "Приложение сохранит сжатые копии у себя. " +
                        "Исходники в галерее останутся как были. Сеть для этого не нужна.",
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.primary,
                modifier =
                    Modifier
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(WingmarkTheme.colors.primaryContainer)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .fillMaxWidth(),
            )
            WingmarkSecondaryButton(
                text = "Отмена",
                onClick = onDismiss,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun AddPhotoActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(WingmarkTheme.colors.surfaceContainerLow)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(WingmarkTheme.colors.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            WingmarkIcon(
                imageVector = icon,
                contentDescription = null,
                tint = WingmarkTheme.colors.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            WingmarkText(
                text = title,
                style = WingmarkTheme.typography.titleMedium,
            )
            WingmarkText(
                text = subtitle,
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SightingOwnPhotoFullscreen(
    photos: List<SightingPhoto>,
    initialPage: Int,
    speciesName: String,
    observedAtLabel: String,
    deleting: Boolean = false,
    onDelete: ((photoId: String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    if (photos.isEmpty()) return
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = true,
                decorFitsSystemWindows = false,
            ),
    ) {
        ConfigureFullscreenPhotoWindow()
        val startPage = initialPage.coerceIn(0, photos.lastIndex)
        val pagerState = rememberPagerState(initialPage = startPage, pageCount = { photos.size })
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .safeDrawingPadding(),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = photos.size > 1,
            ) { page ->
                val path = photos[page].filePath
                val context = LocalContext.current
                SubcomposeAsyncImage(
                    model =
                        ImageRequest.Builder(context)
                            .data(File(path))
                            .crossfade(true)
                            .build(),
                    contentDescription = "Моё фото",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
            WingmarkText(
                text = "${pagerState.currentPage + 1} / ${photos.size}",
                style = WingmarkTheme.typography.titleMedium,
                color = Color.White,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 20.dp),
            )
            val current = photos[pagerState.currentPage.coerceIn(0, photos.lastIndex)]
            if (onDelete != null) {
                FullscreenOverlayIconButton(
                    onClick = { if (!deleting) onDelete(current.id) },
                    icon = WingmarkIcons.Delete,
                    contentDescription = "Удалить фото",
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                )
            }
            FullscreenOverlayIconButton(
                onClick = onDismiss,
                icon = WingmarkIcons.Close,
                contentDescription = "Закрыть",
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
            )
            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
            ) {
                WingmarkText(
                    text = "Моё фото",
                    style = WingmarkTheme.typography.titleLarge,
                    color = Color.White,
                )
                WingmarkText(
                    text = "$speciesName · $observedAtLabel",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(top = 4.dp),
                )
                WingmarkText(
                    text = "Своё фото этой встречи · хранится на телефоне",
                    style = WingmarkTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun FullscreenOverlayIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier = modifier.size(44.dp),
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xFF292929),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            WingmarkIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
