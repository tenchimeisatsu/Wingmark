package com.wingmark.app.ui.field

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wingmark.app.network.rememberNetworkOnline
import com.wingmark.app.ui.components.WingmarkIdentifyHero
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.theme.WingmarkDimens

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
                    subtitle = "Три способа узнать птицу в поле",
                )
            }
            item {
                WingmarkIdentifyHero(
                    onRecordSound = onNavigateToSoundRecord,
                    onManualWizard = onNavigateToManualWizard,
                    onOpenCatalog = onNavigateToCatalog,
                    soundIdOnline = soundIdOnline,
                )
            }
        }
    }
}
