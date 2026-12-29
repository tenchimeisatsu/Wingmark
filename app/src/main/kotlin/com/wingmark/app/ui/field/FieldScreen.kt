package com.wingmark.app.ui.field

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.components.EmptyState
import com.wingmark.app.ui.components.SpeciesRow
import com.wingmark.app.ui.components.WingmarkIdentifyHero
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkSectionLabel
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.components.WingmarkTextButton
import com.wingmark.app.ui.theme.WingmarkDimens
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val fieldDateFormatter =
    DateTimeFormatter
        .ofPattern("d MMM, HH:mm", Locale("ru"))
        .withZone(ZoneId.systemDefault())

@Composable
fun FieldScreen(
    onNavigateToSoundRecord: () -> Unit,
    onNavigateToManualWizard: () -> Unit,
    onNavigateToCatalog: () -> Unit,
    onSightingClick: (sightingId: String) -> Unit,
    onSpeciesClick: (speciesId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FieldViewModel = hiltViewModel(),
) {
    val recent by viewModel.recentSightings.collectAsStateWithLifecycle()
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
                WingmarkTextButton(
                    text = "Открыть справочник",
                    onClick = onNavigateToCatalog,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                )
            }
            item {
                WingmarkSectionLabel(
                    text = "Последние встречи",
                    modifier = Modifier.padding(top = WingmarkDimens.sectionSpacing),
                )
            }
            if (recent.isEmpty()) {
                item {
                    EmptyState(
                        title = "Пока нет встреч",
                        message = "Откройте вид в справочнике и нажмите «Записать встречу».",
                        icon = WingmarkIcons.Journal,
                        primaryActionLabel = "Открыть справочник",
                        onPrimaryAction = onNavigateToCatalog,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                items(recent, key = { it.sighting.id }) { item ->
                    val species = item.species
                    SpeciesRow(
                        speciesId = item.sighting.speciesId,
                        thumbnailAsset = species?.thumbnailAsset,
                        commonNameRu = species?.commonNameRu ?: "Вид",
                        scientificName = species?.scientificName.orEmpty(),
                        metaLine = fieldDateFormatter.format(Instant.ofEpochMilli(item.sighting.observedAtEpoch)),
                        onClick = { onSightingClick(item.sighting.id) },
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}
