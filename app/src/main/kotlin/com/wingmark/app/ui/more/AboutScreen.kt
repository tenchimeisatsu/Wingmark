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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wingmark.app.BuildConfig
import com.wingmark.app.ui.components.WingmarkMark

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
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
                        "Журнал хранится только на этом телефоне. Сеть нужна для карты, фотографий, справки, погоды и определения по пению.",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            WingmarkDivider()
            AboutLinkRow(
                title = "Конфиденциальность",
                subtitle = "Что хранится на телефоне и что уходит в сеть.",
                onClick = onOpenPrivacy,
            )
            WingmarkDivider()
            WingmarkText(
                text = "Сервисы и лицензии",
                style = WingmarkTheme.typography.titleSmall,
                color = WingmarkTheme.colors.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
            AboutLinkRow(
                title = "WildEcho",
                subtitle = "Подсказка по записи пения. Нужна сеть.",
                onClick = { openUrl("https://wildecho.arunrajiah.com/") },
            )
            AboutLinkRow(
                title = "OpenStreetMap",
                subtitle = "Карта встреч. © OpenStreetMap contributors, ODbL",
                onClick = { openUrl("https://www.openstreetmap.org/copyright") },
            )
            AboutLinkRow(
                title = "Nominatim",
                subtitle = "Название места по координатам. Данные © OpenStreetMap contributors, ODbL.",
                onClick = { openUrl("https://nominatim.org/") },
            )
            AboutLinkRow(
                title = "Open-Meteo",
                subtitle = "Погода для ваших встреч. Данные Open-Meteo, CC BY 4.0.",
                onClick = { openUrl("https://open-meteo.com/") },
            )
            AboutLinkRow(
                title = "Wikipedia / Wikimedia",
                subtitle = "Фотографии видов, краткая справка и авторы снимков.",
                onClick = { openUrl("https://www.wikipedia.org/") },
            )
            AboutLinkRow(
                title = "iNaturalist",
                subtitle = "Открытые фотографии видов с указанием автора и лицензии.",
                onClick = { openUrl("https://www.inaturalist.org/") },
            )
            WingmarkDivider(modifier = Modifier.padding(top = 8.dp))
            WingmarkText(
                text =
                    "Запись пения отправляется на сервер WildEcho только для распознавания. " +
                        "Результат — подсказка: вид лучше сверить по фотографиям. " +
                        "Без сети определить птицу по пению нельзя. Остаются поиск и подбор по признакам.",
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
