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
                        "Личный дневник птиц России. Справочник, поиск и журнал работают без сети. " +
                            "Карта OpenStreetMap, погода и определение по голосу нуждаются в интернете. " +
                            "Аккаунта и облака нет: копия журнала — файл .wingmark.zip.",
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
                title = "WildEcho",
                subtitle = "Бесплатное распознавание записи без ключа. Модель Perch 2.0, нужен интернет.",
                onClick = { openUrl("https://wildecho.arunrajiah.com/") },
            )
            AboutLinkRow(
                title = "OpenStreetMap",
                subtitle = "Карта точек наблюдений. Тайлы © участники OpenStreetMap.",
                onClick = { openUrl("https://www.openstreetmap.org/copyright") },
            )
            AboutLinkRow(
                title = "Nominatim",
                subtitle = "Название места по координатам, когда есть интернет.",
                onClick = { openUrl("https://nominatim.org/") },
            )
            AboutLinkRow(
                title = "Open-Meteo",
                subtitle = "Погода к вашим встречам, когда есть интернет.",
                onClick = { openUrl("https://open-meteo.com/") },
            )
            AboutLinkRow(
                title = "Wikipedia / Wikimedia",
                subtitle = "Фото видов, краткая справка и авторы снимков.",
                onClick = { openUrl("https://www.wikipedia.org/") },
            )
            AboutLinkRow(
                title = "iNaturalist",
                subtitle = "Открытые фото видов с указанием автора и лицензии.",
                onClick = { openUrl("https://www.inaturalist.org/") },
            )
            WingmarkDivider(modifier = Modifier.padding(top = 8.dp))
            WingmarkText(
                text =
                    "Запись пения уходит на сервер WildEcho только для распознавания. " +
                        "Результат — подсказка, вид лучше сверить по справочнику. " +
                        "Без сети определение по голосу недоступно: остаются поиск и подбор по признакам.",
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
