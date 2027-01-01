package com.wingmark.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.LocalWingmarkWaveform
import com.wingmark.app.ui.theme.WingmarkTheme

private val IdentifyTraitLabels = listOf("Размер", "Окраска", "Место", "Клюв")

private val CatalogPreviewBirds =
    listOf(
        CatalogPreviewBird("gretit1", "Parus major"),
        CatalogPreviewBird("eurnut2", "Sitta europaea"),
        CatalogPreviewBird("eurrob1", "Erithacus rubecula"),
    )

private data class CatalogPreviewBird(
    val speciesId: String,
    val scientificName: String,
)

private val DecorativeWaveform =
    listOf(
        0.28f, 0.42f, 0.58f, 0.46f, 0.72f, 0.88f, 0.64f, 0.96f,
        0.78f, 1.00f, 0.70f, 0.92f, 0.54f, 0.80f, 0.62f, 0.44f,
        0.36f, 0.50f, 0.32f, 0.24f,
    )

@Composable
fun WingmarkIdentifyHero(
    onRecordSound: () -> Unit,
    onManualWizard: () -> Unit,
    onOpenCatalog: () -> Unit,
    modifier: Modifier = Modifier,
    soundIdOnline: Boolean = true,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = WingmarkTheme.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IdentifySoundCard(
            onRecordSound = onRecordSound,
            soundIdOnline = soundIdOnline,
        )
        IdentifyTraitsCard(onManualWizard = onManualWizard)
        IdentifyCatalogCard(onOpenCatalog = onOpenCatalog)
    }
}

@Composable
private fun IdentifySoundCard(
    onRecordSound: () -> Unit,
    soundIdOnline: Boolean,
) {
    val subtitle =
        if (soundIdOnline) {
            "Запись от 3 секунд, лучше 5–15.\nНаправьте микрофон к птице."
        } else {
            "Сейчас определение по пению недоступно.\nПодберите вид по признакам ниже."
        }
    val networkHint = if (soundIdOnline) "Нужна сеть" else "Нет сети"
    WingmarkSurface(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Определить по пению. $subtitle $networkHint"
                },
        onClick = if (soundIdOnline) onRecordSound else null,
        shape = WingmarkTheme.shapes.extraLarge,
        color = WingmarkTheme.colors.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IdentifyDecorativeWaveform(
                active = soundIdOnline,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                        .clip(RoundedCornerShape(28.dp)),
            )
            WingmarkIcon(
                imageVector = WingmarkIcons.Mic,
                contentDescription = null,
                tint = WingmarkTheme.colors.primary,
                modifier =
                    Modifier
                        .padding(top = 12.dp)
                        .size(22.dp),
            )
            WingmarkText(
                text = "Определить по пению",
                style = WingmarkTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            WingmarkText(
                text = subtitle,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp),
            )
            WingmarkText(
                text = networkHint,
                style = WingmarkTheme.typography.bodyMedium,
                color = WingmarkTheme.colors.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (soundIdOnline) {
                WingmarkPrimaryButton(
                    text = "Записать пение",
                    onClick = onRecordSound,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun IdentifyDecorativeWaveform(
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    val stripBackground = LocalWingmarkWaveform.current
    val barColor = WingmarkTheme.colors.primary
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = stripBackground, size = size)
            val barCount = DecorativeWaveform.size
            val gap = 6.dp.toPx()
            val barWidth = 7.dp.toPx()
            val totalWidth = barCount * barWidth + (barCount - 1) * gap
            val startX = ((size.width - totalWidth) / 2f).coerceAtLeast(0f)
            val maxBarHeight = size.height * 0.62f
            DecorativeWaveform.forEachIndexed { index, level ->
                val barHeight = maxBarHeight * level
                val x = startX + index * (barWidth + gap)
                val y = (size.height - barHeight) / 2f
                drawRoundRect(
                    color = barColor.copy(alpha = if (active) 1f else 0.38f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }
    }
}

@Composable
private fun IdentifyTraitsCard(onManualWizard: () -> Unit) {
    WingmarkSurface(
        onClick = onManualWizard,
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Подбор по признакам. Без сети, шаг за шагом"
                },
        shape = WingmarkTheme.shapes.extraLarge,
        color = WingmarkTheme.colors.surface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    WingmarkText(
                        text = "Подбор по признакам",
                        style = WingmarkTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    WingmarkText(
                        text = "Без сети, шаг за шагом",
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                IdentifyChevronBadge()
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                IdentifyTraitLabels.forEach { label ->
                    WingmarkText(
                        text = label,
                        style = WingmarkTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = WingmarkTheme.colors.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun IdentifyCatalogCard(onOpenCatalog: () -> Unit) {
    WingmarkSurface(
        onClick = onOpenCatalog,
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "Справочник. По названию"
                },
        shape = WingmarkTheme.shapes.extraLarge,
        color = WingmarkTheme.colors.surface,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CatalogPreviewBirds.forEach { bird ->
                    SpeciesThumbnail(
                        speciesId = bird.speciesId,
                        thumbnailAsset = null,
                        scientificName = bird.scientificName,
                        size = 52.dp,
                        shape = SpeciesThumbnailShape.Circle,
                        placeholderSize = 22.dp,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                WingmarkText(
                    text = "Справочник",
                    style = WingmarkTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                WingmarkText(
                    text = "По названию",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            IdentifyChevronBadge()
        }
    }
}

@Composable
private fun IdentifyChevronBadge() {
    WingmarkSurface(
        modifier = Modifier.size(36.dp),
        shape = CircleShape,
        color = WingmarkTheme.colors.primaryContainer,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            WingmarkIcon(
                imageVector = WingmarkIcons.Chevron,
                contentDescription = null,
                tint = WingmarkTheme.colors.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
