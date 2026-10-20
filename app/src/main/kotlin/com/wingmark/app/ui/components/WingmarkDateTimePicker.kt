package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

@Composable
fun WingmarkDatePickerDialog(
    initialEpochMillis: Long,
    onDismissRequest: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val initialDate = Instant.ofEpochMilli(initialEpochMillis).atZone(zone).toLocalDate()
    var visibleMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var selectedDate by remember { mutableStateOf(initialDate) }

    WingmarkPickerDialogShell(
        title = "Дата",
        onDismissRequest = onDismissRequest,
        onConfirm = {
            val millis =
                selectedDate
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
            onConfirm(millis)
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            WingmarkIconButton(
                onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = "Предыдущий месяц",
            )
            WingmarkText(
                text =
                    "${
                        visibleMonth.month.getDisplayName(
                            JavaTextStyle.FULL_STANDALONE,
                            Locale("ru"),
                        )
                    } ${visibleMonth.year}",
                style = WingmarkTheme.typography.titleMedium,
            )
            WingmarkIconButton(
                onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = "Следующий месяц",
            )
        }
        val days = remember(visibleMonth, selectedDate) { buildCalendarDays(visibleMonth) }
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")) { label ->
                WingmarkText(
                    text = label,
                    style = WingmarkTheme.typography.labelMedium,
                    color = WingmarkTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            items(days) { day ->
                if (day == null) {
                    BoxPlaceholder()
                } else {
                    val selected = day == selectedDate
                    WingmarkSurface(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { selectedDate = day },
                        shape = WingmarkTheme.shapes.large,
                        color =
                            if (selected) {
                                WingmarkTheme.colors.primaryContainer
                            } else {
                                WingmarkTheme.colors.surfaceContainerHigh
                            },
                        borderColor =
                            if (selected) {
                                WingmarkTheme.colors.primary.copy(alpha = 0.35f)
                            } else {
                                null
                            },
                    ) {
                        WingmarkText(
                            text = day.dayOfMonth.toString(),
                            style = WingmarkTheme.typography.labelLarge,
                            color =
                                if (selected) {
                                    WingmarkTheme.colors.onPrimaryContainer
                                } else {
                                    WingmarkTheme.colors.onSurface
                                },
                            textAlign = TextAlign.Center,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WingmarkTimePickerDialog(
    initialEpochMillis: Long,
    onDismissRequest: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val initialTime = Instant.ofEpochMilli(initialEpochMillis).atZone(zone).toLocalTime()
    var hour by remember { mutableIntStateOf(initialTime.hour) }
    var minute by remember { mutableIntStateOf(initialTime.minute) }

    WingmarkPickerDialogShell(
        title = "Время",
        onDismissRequest = onDismissRequest,
        onConfirm = { onConfirm(hour, minute) },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TimeSpinnerColumn(
                label = "Часы",
                value = hour,
                range = 0..23,
                onValueChange = { hour = it },
            )
            WingmarkText(
                text = ":",
                style = WingmarkTheme.typography.displaySmall,
                modifier = Modifier.padding(bottom = 24.dp),
            )
            TimeSpinnerColumn(
                label = "Минуты",
                value = minute,
                range = 0..59,
                onValueChange = { minute = it },
            )
        }
    }
}

@Composable
private fun TimeSpinnerColumn(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        WingmarkText(
            text = label,
            style = WingmarkTheme.typography.labelMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        WingmarkIconButton(
            onClick = { onValueChange(if (value >= range.last) range.first else value + 1) },
            icon = Icons.Outlined.KeyboardArrowUp,
            contentDescription = "Увеличить",
        )
        WingmarkText(
            text = "%02d".format(value),
            style =
                WingmarkTheme.typography.displaySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                ),
        )
        WingmarkIconButton(
            onClick = { onValueChange(if (value <= range.first) range.last else value - 1) },
            icon = Icons.Outlined.KeyboardArrowDown,
            contentDescription = "Уменьшить",
        )
    }
}

@Composable
private fun WingmarkPickerDialogShell(
    title: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        WingmarkSurface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            shape = WingmarkTheme.shapes.extraLarge,
            color = WingmarkTheme.colors.surface,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                WingmarkText(
                    text = title,
                    style = WingmarkTheme.typography.titleLarge,
                )
                content()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WingmarkSecondaryButton(
                        text = "Отмена",
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f),
                        fillMaxWidth = false,
                    )
                    WingmarkPrimaryButton(
                        text = "OK",
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        fillMaxWidth = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxPlaceholder() {
    WingmarkSurface(
        modifier = Modifier.fillMaxWidth(),
        color = WingmarkTheme.colors.surface,
    ) {}
}

private fun buildCalendarDays(month: YearMonth): List<LocalDate?> {
    val first = month.atDay(1)
    val leading = (first.dayOfWeek.value + 6) % 7
    val daysInMonth = month.lengthOfMonth()
    val cells = mutableListOf<LocalDate?>()
    repeat(leading) { cells.add(null) }
    for (day in 1..daysInMonth) {
        cells.add(month.atDay(day))
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells
}
