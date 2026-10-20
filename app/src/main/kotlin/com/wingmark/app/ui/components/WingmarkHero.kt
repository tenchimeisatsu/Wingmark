package com.wingmark.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme

@Composable
fun WingmarkIdentifyHero(
    onRecordSound: () -> Unit,
    onManualWizard: () -> Unit,
    modifier: Modifier = Modifier,
    soundIdOnline: Boolean = true,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = WingmarkTheme.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val recordSubtitle =
            if (soundIdOnline) {
                "Определение по голосу · 3–10 секунд"
            } else {
                "Нужен интернет · без сети доступен подбор ниже"
            }
        WingmarkSurface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "Запись пения. $recordSubtitle"
                    },
            onClick = onRecordSound,
            shape = WingmarkTheme.shapes.extraLarge,
            color = if (soundIdOnline) Color.Transparent else WingmarkTheme.colors.surface,
            borderColor = if (soundIdOnline) null else WingmarkTheme.colors.outlineVariant,
        ) {
            if (soundIdOnline) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors =
                                        listOf(
                                            WingmarkTheme.colors.primary,
                                            WingmarkTheme.colors.tertiary,
                                        ),
                                ),
                            )
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                ) {
                    IdentifyHeroRecordRow(
                        iconTint = Color.White,
                        iconCircleColor = Color.White.copy(alpha = 0.2f),
                        titleColor = Color.White,
                        subtitleColor = Color.White.copy(alpha = 0.88f),
                        subtitle = recordSubtitle,
                    )
                }
            } else {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    WingmarkSurface(
                        modifier = Modifier.size(WingmarkDimens.iconAvatarSize),
                        shape = CircleShape,
                        color = WingmarkTheme.colors.surfaceContainerHigh,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            WingmarkIcon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = null,
                                tint = WingmarkTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        WingmarkText(
                            text = "Запись пения",
                            style = WingmarkTheme.typography.titleMedium,
                        )
                        WingmarkText(
                            text = recordSubtitle,
                            style = WingmarkTheme.typography.bodyMedium,
                            color = WingmarkTheme.colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
        WingmarkSurface(
            onClick = onManualWizard,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription =
                            "Подбор по описанию. Размер, окраска и место встречи"
                    },
            shape = WingmarkTheme.shapes.extraLarge,
            color = WingmarkTheme.colors.surface,
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WingmarkSurface(
                    modifier = Modifier.size(WingmarkDimens.iconAvatarSize),
                    shape = CircleShape,
                    color = WingmarkTheme.colors.secondaryContainer,
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        WingmarkIcon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = WingmarkTheme.colors.onSecondaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    WingmarkText(
                        text = "Подбор по описанию",
                        style = WingmarkTheme.typography.titleMedium,
                    )
                    WingmarkText(
                        text = "Размер, окраска и место встречи",
                        style = WingmarkTheme.typography.bodyMedium,
                        color = WingmarkTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun IdentifyHeroRecordRow(
    iconTint: Color,
    iconCircleColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        WingmarkSurface(
            modifier = Modifier.size(WingmarkDimens.iconAvatarSize),
            shape = CircleShape,
            color = iconCircleColor,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                WingmarkIcon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            WingmarkText(
                text = "Запись пения",
                style = WingmarkTheme.typography.titleLarge,
                color = titleColor,
            )
            WingmarkText(
                text = subtitle,
                style = WingmarkTheme.typography.bodyMedium,
                color = subtitleColor,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
