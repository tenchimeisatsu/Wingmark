package com.wingmark.app.ui.field

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkIdentifyHero
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkDimens
import com.wingmark.app.ui.theme.WingmarkTheme

@Composable
fun FieldScreen(
    onNavigateToSoundRecord: () -> Unit,
    onNavigateToManualWizard: () -> Unit,
    onNavigateToCatalog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val soundIdOnline = rememberNetworkOnline()
    WingmarkTabScreen(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = WingmarkDimens.listGroupBottom),
        ) {
            item {
                WingmarkScreenHeader(
                    title = "Определить",
                    subtitle = "Определите птицу по пению или признакам",
                )
            }
            item {
                WingmarkIdentifyHero(
                    onRecordSound = {
                        if (soundIdOnline) {
                            onNavigateToSoundRecord()
                        } else {
                            onNavigateToManualWizard()
                        }
                    },
                    onManualWizard = onNavigateToManualWizard,
                    soundIdOnline = soundIdOnline,
                )
            }
            item {
                WingmarkSurface(
                    onClick = onNavigateToCatalog,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = WingmarkTheme.screenHorizontal,
                                end = WingmarkTheme.screenHorizontal,
                                top = 10.dp,
                            ),
                    shape = WingmarkTheme.shapes.extraLarge,
                    color = WingmarkTheme.colors.surface,
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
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
                                    imageVector = WingmarkIcons.Catalog,
                                    contentDescription = null,
                                    tint = WingmarkTheme.colors.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        WingmarkText(
                            text = "Открыть справочник",
                            style = WingmarkTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}
