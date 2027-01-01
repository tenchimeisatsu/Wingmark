package com.wingmark.app.ui.more

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkSecondaryScaffold
import com.wingmark.app.ui.components.WingmarkText
import com.wingmark.app.ui.theme.WingmarkTheme

@Composable
fun PrivacyScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkSecondaryScaffold(
        modifier = modifier,
        title = "Конфиденциальность",
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
        ) {
            WingmarkListGroup {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    PrivacyParagraph(
                        "Журнал, свои фото встреч, записи пения и настройки хранятся на этом телефоне. Аккаунта нет. Сервера Wingmark нет.",
                    )
                    PrivacyParagraph(
                        "Если есть сеть, запись пения уходит на сервис WildEcho только для подсказки вида. Координаты встречи могут уйти в Nominatim, чтобы получить название места, и в Open-Meteo, чтобы получить погоду.",
                    )
                    PrivacyParagraph(
                        "Карта загружает тайлы OpenStreetMap. Справка и фотографии видов запрашиваются у Wikipedia, Wikimedia и iNaturalist. Эти сервисы могут видеть IP-адрес устройства.",
                    )
                    PrivacyParagraph(
                        "Проверка обновлений обращается к опубликованным релизам Wingmark на GitHub. GitHub может видеть IP-адрес устройства. Файл обновления скачивается только по вашей команде, установка начинается после системного подтверждения.",
                    )
                    PrivacyParagraph(
                        "Системное облачное копирование журнала выключено. Чтобы перенести записи, сохраните файл .wingmark.zip в разделе «Ещё».",
                    )
                    PrivacyParagraph(
                        "Камера нужна только чтобы сделать своё фото встречи. Галерея открывается системным выбором, без доступа ко всем снимкам.",
                    )
                    PrivacyParagraph(
                        "Удалить данные можно, удалив встречу или само приложение.",
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyParagraph(text: String) {
    WingmarkText(
        text = text,
        style = WingmarkTheme.typography.bodyMedium,
        color = WingmarkTheme.colors.onSurface,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}
