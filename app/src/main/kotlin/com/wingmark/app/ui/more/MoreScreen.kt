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
import com.wingmark.core.backup.WingmarkBackupArtifacts

@Composable
fun MoreScreen(
    onNavigateToCatalog: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToExport: () -> Unit,
    onNavigateToImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkTabScreen(modifier = modifier) {
        WingmarkScreenHeader(
            title = "Ещё",
            subtitle = "Пакет фото, резервная копия и оформление",
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                WingmarkListGroup {
                    MoreMenuRow(
                        title = "Пакет справочника",
                        subtitle = "Скачать или обновить фото видов",
                        icon = WingmarkIcons.Catalog,
                        onClick = onNavigateToCatalog,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "Настройки",
                        subtitle = "Цветовая тема и яркость",
                        icon = WingmarkIcons.Settings,
                        onClick = onNavigateToSettings,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "Экспорт",
                        subtitle = "Сохранить журнал в ${WingmarkBackupArtifacts.FILE_EXTENSION}",
                        icon = WingmarkIcons.Backup,
                        onClick = onNavigateToExport,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "Импорт",
                        subtitle = "Вернуть журнал из ${WingmarkBackupArtifacts.FILE_EXTENSION}",
                        icon = WingmarkIcons.Download,
                        onClick = onNavigateToImport,
                    )
                    WingmarkInsetDivider(startIndent = WingmarkDimens.listRowDividerIndent)
                    MoreMenuRow(
                        title = "О приложении",
                        subtitle = "Версия и используемые сервисы",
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
