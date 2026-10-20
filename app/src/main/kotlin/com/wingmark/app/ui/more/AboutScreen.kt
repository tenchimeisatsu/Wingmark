package com.wingmark.app.ui.more
import com.wingmark.app.ui.theme.WingmarkTheme

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkDivider
import com.wingmark.app.ui.components.WingmarkListRow
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.theme.WingmarkDimens
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wingmark.app.BuildConfig
import com.wingmark.app.ui.components.WingmarkMark

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val openUrl: (String) -> Unit = { url ->
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "О приложении",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
        ) {
            Column(modifier = Modifier.padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 20.dp)) {
                WingmarkMark(size = 72.dp)
                WingmarkText(
                    text = "Wingmark",
                    style = WingmarkTheme.typography.displaySmall,
                    color = WingmarkTheme.colors.onSurface,
                    modifier = Modifier.padding(top = 16.dp),
                )
                WingmarkText(
                    text = "Версия ${BuildConfig.VERSION_NAME}",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                WingmarkText(
                    text =
                        "Справочник птиц России и личный журнал встреч. " +
                            "После загрузки справочника поиск и журнал работают без интернета. " +
                            "Определение по голосу и карта — только онлайн.",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            WingmarkDivider()
            WingmarkText(
                text = "Сервисы и лицензии",
                style = WingmarkTheme.typography.titleSmall,
                color = WingmarkTheme.colors.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            AboutLinkRow(
                title = "BirdNET",
                subtitle = "Распознавание пения по записи с микрофона. Проект BirdNET-Analyzer.",
                onClick = { openUrl("https://github.com/kahst/BirdNET-Analyzer") },
            )
            AboutLinkRow(
                title = "Yandex MapKit",
                subtitle = "Карта точек наблюдений. Условия использования API карт.",
                onClick = { openUrl("https://yandex.ru/legal/maps_api/") },
            )
            AboutLinkRow(
                title = "MapKit — продукт",
                subtitle = "Документация и лицензия MapKit.",
                onClick = { openUrl("https://yandex.com/maps-api/products/mapkit") },
            )
            AboutLinkRow(
                title = "Open-Meteo",
                subtitle = "Погода к вашим встречам, когда есть интернет.",
                onClick = { openUrl("https://open-meteo.com/") },
            )
            WingmarkDivider(modifier = Modifier.padding(top = 8.dp))
            WingmarkText(
                text =
                    "На карте отображается копирайт Яндекса. " +
                        "Запись пения отправляется на сервер только для распознавания и не хранится там как ваши данные.",
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun AboutLinkRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkListRow(
        modifier = modifier,
        headline = title,
        supporting = subtitle,
        supportingStyle = WingmarkTheme.typography.bodySmall,
        onClick = onClick,
    )
}
