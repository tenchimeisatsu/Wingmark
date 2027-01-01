package com.wingmark.app.ui.more
import com.wingmark.app.ui.theme.WingmarkTheme

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.components.WingmarkInsetDivider
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkListRow
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wingmark.app.BuildConfig
import com.wingmark.app.ui.components.WingmarkIcon
import com.wingmark.app.ui.components.WingmarkIcons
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
                        "Журнал хранится только на этом телефоне. Сеть нужна для карты, фотографий, справки, погоды, определения по пению и проверки обновлений.",
                    style = WingmarkTheme.typography.bodyMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            WingmarkListGroup {
                AboutLinkRow(
                    title = "Конфиденциальность",
                    subtitle = "Что хранится на телефоне и что уходит в сеть.",
                    onClick = onOpenPrivacy,
                )
            }
            WingmarkText(
                text = "Сервисы и лицензии",
                style = WingmarkTheme.typography.titleSmall,
                color = WingmarkTheme.colors.primary,
                modifier = Modifier.padding(horizontal = WingmarkTheme.screenHorizontal, vertical = 12.dp),
            )
            WingmarkListGroup {
                AboutLinkRow(
                    title = "WildEcho",
                    subtitle = "Подсказка по записи пения. Нужна сеть.",
                    onClick = { openUrl("https://wildecho.arunrajiah.com/") },
                )
                WingmarkInsetDivider(startIndent = 16.dp)
                AboutLinkRow(
                    title = "OpenStreetMap",
                    subtitle = "Карта встреч. © OpenStreetMap contributors, ODbL",
                    onClick = { openUrl("https://www.openstreetmap.org/copyright") },
                )
                WingmarkInsetDivider(startIndent = 16.dp)
                AboutLinkRow(
                    title = "Nominatim",
                    subtitle = "Название места по координатам. Данные © OpenStreetMap contributors, ODbL.",
                    onClick = { openUrl("https://nominatim.org/") },
                )
                WingmarkInsetDivider(startIndent = 16.dp)
                AboutLinkRow(
                    title = "Open-Meteo",
                    subtitle = "Погода для ваших встреч. Данные Open-Meteo, CC BY 4.0.",
                    onClick = { openUrl("https://open-meteo.com/") },
                )
                WingmarkInsetDivider(startIndent = 16.dp)
                AboutLinkRow(
                    title = "Wikipedia / Wikimedia",
                    subtitle = "Фотографии видов, краткая справка и авторы снимков.",
                    onClick = { openUrl("https://www.wikipedia.org/") },
                )
                WingmarkInsetDivider(startIndent = 16.dp)
                AboutLinkRow(
                    title = "iNaturalist",
                    subtitle = "Открытые фотографии видов с указанием автора и лицензии.",
                    onClick = { openUrl("https://www.inaturalist.org/") },
                )
            }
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
        trailing = {
            WingmarkIcon(
                imageVector = WingmarkIcons.Chevron,
                contentDescription = null,
                tint = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        },
    )
}
