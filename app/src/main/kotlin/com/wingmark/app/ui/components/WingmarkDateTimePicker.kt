package com.wingmark.app.ui.components
import com.wingmark.app.ui.theme.WingmarkTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.wingmark.app.ui.components.WingmarkIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private enum class DatePickerPane {
    Calendar,
    Month,
    Year,
}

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
    var pane by remember { mutableStateOf(DatePickerPane.Calendar) }
    val years =
        remember(initialDate.year) {
            datePickerYears(initialDate.year, LocalDate.now().year)
        }

    fun showMonth(month: YearMonth) {
        visibleMonth = month
        selectedDate = dateInMonth(selectedDate, month)
        pane = DatePickerPane.Calendar
    }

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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MonthYearChip(
                text = ruMonthName(visibleMonth.month),
                selected = pane == DatePickerPane.Month,
                contentDescription = "Выбрать месяц",
                onClick = {
                    pane =
                        if (pane == DatePickerPane.Month) {
                            DatePickerPane.Calendar
                        } else {
                            DatePickerPane.Month
                        }
                },
                modifier = Modifier.weight(1.4f),
            )
            MonthYearChip(
                text = visibleMonth.year.toString(),
                selected = pane == DatePickerPane.Year,
                contentDescription = "Выбрать год",
                onClick = {
                    pane =
                        if (pane == DatePickerPane.Year) {
                            DatePickerPane.Calendar
                        } else {
                            DatePickerPane.Year
                        }
                },
                modifier = Modifier.weight(1f),
            )
        }
        when (pane) {
            DatePickerPane.Calendar -> {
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
            DatePickerPane.Month -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(Month.entries) { month ->
                        val selected = month == visibleMonth.month
                        WingmarkSurface(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showMonth(visibleMonth.withMonth(month.value)) },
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
                                text = ruMonthName(month),
                                style = WingmarkTheme.typography.labelLarge,
                                color =
                                    if (selected) {
                                        WingmarkTheme.colors.onPrimaryContainer
                                    } else {
                                        WingmarkTheme.colors.onSurface
                                    },
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
            DatePickerPane.Year -> {
                val listState = rememberLazyListState()
                val selectedIndex = years.indexOf(visibleMonth.year).coerceAtLeast(0)
                LaunchedEffect(selectedIndex) {
                    listState.scrollToItem(selectedIndex)
                }
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(years) { year ->
                        val selected = year == visibleMonth.year
                        WingmarkSurface(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showMonth(visibleMonth.withYear(year)) },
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
                                text = year.toString(),
                                style = WingmarkTheme.typography.titleMedium,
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
                                        .padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthYearChip(
    text: String,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    WingmarkSurface(
        modifier =
            modifier.semantics {
                this.contentDescription = contentDescription
            },
        onClick = onClick,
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
            text = text,
            style = WingmarkTheme.typography.titleMedium,
            color =
                if (selected) {
                    WingmarkTheme.colors.onPrimaryContainer
                } else {
                    WingmarkTheme.colors.onSurface
                },
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
        )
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
    var hourText by remember { mutableStateOf(formatTimePart(initialTime.hour)) }
    var minuteText by remember { mutableStateOf(formatTimePart(initialTime.minute)) }
    val parsedHour = parseTimePart(hourText, 0..23)
    val parsedMinute = parseTimePart(minuteText, 0..59)
    val canConfirm = parsedHour != null && parsedMinute != null
    val minuteFocusRequester = remember { FocusRequester() }

    WingmarkPickerDialogShell(
        title = "Время",
        onDismissRequest = onDismissRequest,
        confirmEnabled = canConfirm,
        onConfirm = {
            if (parsedHour != null && parsedMinute != null) {
                onConfirm(parsedHour, parsedMinute)
            }
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TimeSpinnerColumn(
                label = "Часы",
                text = hourText,
                value = hour,
                range = 0..23,
                imeAction = ImeAction.Next,
                onImeAction = { minuteFocusRequester.requestFocus() },
                onTextChange = { incoming ->
                    val sanitized = sanitizeTimeDigits(incoming)
                    hourText = sanitized
                    parseTimePart(sanitized, 0..23)?.let { hour = it }
                },
                onValueChange = { next ->
                    hour = next
                    hourText = formatTimePart(next)
                },
            )
            WingmarkText(
                text = ":",
                style = WingmarkTheme.typography.displaySmall,
                modifier = Modifier.padding(bottom = 24.dp),
            )
            TimeSpinnerColumn(
                label = "Минуты",
                text = minuteText,
                value = minute,
                range = 0..59,
                imeAction = ImeAction.Done,
                focusRequester = minuteFocusRequester,
                onImeAction = {
                    val confirmedHour = parsedHour
                    val confirmedMinute = parsedMinute
                    if (confirmedHour != null && confirmedMinute != null) {
                        onConfirm(confirmedHour, confirmedMinute)
                    }
                },
                onTextChange = { incoming ->
                    val sanitized = sanitizeTimeDigits(incoming)
                    minuteText = sanitized
                    parseTimePart(sanitized, 0..59)?.let { minute = it }
                },
                onValueChange = { next ->
                    minute = next
                    minuteText = formatTimePart(next)
                },
            )
        }
        if (!canConfirm) {
            WingmarkText(
                text = "Часы — от 0 до 23, минуты — от 0 до 59",
                style = WingmarkTheme.typography.bodySmall,
                color = WingmarkTheme.colors.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TimeSpinnerColumn(
    label: String,
    text: String,
    value: Int,
    range: IntRange,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    onTextChange: (String) -> Unit,
    onValueChange: (Int) -> Unit,
    focusRequester: FocusRequester? = null,
) {
    val parsed = parseTimePart(text, range)
    val isError = parsed == null
    val spinnerValue = parsed ?: value
    var fieldValue by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    LaunchedEffect(text) {
        if (fieldValue.text != text) {
            fieldValue = TextFieldValue(text, TextRange(text.length))
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        WingmarkText(
            text = label,
            style = WingmarkTheme.typography.labelMedium,
            color = WingmarkTheme.colors.onSurfaceVariant,
        )
        WingmarkIconButton(
            onClick = {
                onValueChange(if (spinnerValue >= range.last) range.first else spinnerValue + 1)
            },
            icon = WingmarkIcons.Chevron,
            contentDescription = "Увеличить",
        )
        BasicTextField(
            value = fieldValue,
            onValueChange = { incoming ->
                val sanitized = sanitizeTimeDigits(incoming.text)
                fieldValue =
                    incoming.copy(
                        text = sanitized,
                        selection =
                            TextRange(
                                incoming.selection.start.coerceAtMost(sanitized.length),
                                incoming.selection.end.coerceAtMost(sanitized.length),
                            ),
                    )
                onTextChange(sanitized)
            },
            singleLine = true,
            textStyle =
                WingmarkTheme.typography.displaySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color =
                        if (isError) {
                            WingmarkTheme.colors.error
                        } else {
                            WingmarkTheme.colors.onSurface
                        },
                    textAlign = TextAlign.Center,
                ),
            cursorBrush = SolidColor(WingmarkTheme.colors.primary),
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = imeAction,
                ),
            keyboardActions =
                KeyboardActions(
                    onNext = { onImeAction() },
                    onDone = { onImeAction() },
                ),
            modifier =
                Modifier
                    .width(72.dp)
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            fieldValue =
                                fieldValue.copy(
                                    selection = TextRange(0, fieldValue.text.length),
                                )
                        }
                    }
                    .semantics { contentDescription = label },
        )
        WingmarkIconButton(
            onClick = {
                onValueChange(if (spinnerValue <= range.first) range.last else spinnerValue - 1)
            },
            icon = WingmarkIcons.ChevronLeft,
            contentDescription = "Уменьшить",
        )
    }
}

@Composable
private fun WingmarkPickerDialogShell(
    title: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        WingmarkSurface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .imePadding()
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
                        text = "Готово",
                        onClick = onConfirm,
                        enabled = confirmEnabled,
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

private fun ruMonthName(month: Month): String {
    val raw = month.getDisplayName(JavaTextStyle.FULL_STANDALONE, Locale("ru"))
    return raw.replaceFirstChar { char ->
        if (char.isLowerCase()) {
            char.titlecase(Locale("ru"))
        } else {
            char.toString()
        }
    }
}

internal fun dateInMonth(
    date: LocalDate,
    month: YearMonth,
): LocalDate {
    val day = date.dayOfMonth.coerceAtMost(month.lengthOfMonth())
    return month.atDay(day)
}

internal fun datePickerYears(
    anchorYear: Int,
    currentYear: Int,
): List<Int> {
    val start = minOf(1900, anchorYear)
    val end = maxOf(currentYear, anchorYear)
    return (end downTo start).toList()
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
