package com.wingmark.app.ui.more
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import com.wingmark.app.ui.components.WingmarkIcons
import com.wingmark.app.ui.components.WingmarkIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.wingmark.app.ui.components.WingmarkInsetDivider
import com.wingmark.app.ui.components.WingmarkListGroup
import com.wingmark.app.ui.components.WingmarkListRow
import com.wingmark.app.ui.components.WingmarkScreenHeader
import com.wingmark.app.ui.components.WingmarkSurface
import com.wingmark.app.ui.components.WingmarkTabScreen
import com.wingmark.app.ui.theme.WingmarkDimens

@Composable
fun MoreScreen(
    onNavigateToCatalog: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToExport: () -> Unit,
    onNavigateToImport: () -> Unit,
    onNavigateToUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkTabScreen(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                WingmarkScreenHeader(
                    title = "Ещё",
                    subtitle = "Фотографии, копия журнала и оформление",
                )
            }
            item {
                WingmarkListGroup {
                    MoreMenuRow(
                        title = "Фото справочника",
                        subtitle = "Чтобы узнавать птиц без сети",
                        icon = WingmarkIcons.Catalog,
                        onClick = onNavigateToCatalog,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "Настройки",
                        subtitle = "Цветовая схема и светлая или тёмная тема",
                        icon = WingmarkIcons.Settings,
                        onClick = onNavigateToSettings,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "Сохранить копию",
                        subtitle = "Сохранить журнал и перенести его на другой телефон",
                        icon = WingmarkIcons.Backup,
                        onClick = onNavigateToExport,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "Вернуть журнал",
                        subtitle = "Загрузить встречи из сохранённой копии",
                        icon = WingmarkIcons.Download,
                        onClick = onNavigateToImport,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "Обновление",
                        subtitle = "Проверить новую версию и установить её",
                        icon = WingmarkIcons.Update,
                        onClick = onNavigateToUpdate,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "О приложении",
                        subtitle = "Версия и источники",
                        icon = WingmarkIcons.Info,
                        onClick = onNavigateToAbout,
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkListRow(
        modifier = modifier,
        headline = title,
        supporting = subtitle,
        onClick = onClick,
        trailing = {
            WingmarkIcon(
                imageVector = WingmarkIcons.Chevron,
                contentDescription = null,
                tint = WingmarkTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        },
        leading = {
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
                        imageVector = icon,
                        contentDescription = null,
                        tint = WingmarkTheme.colors.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
    )
}
