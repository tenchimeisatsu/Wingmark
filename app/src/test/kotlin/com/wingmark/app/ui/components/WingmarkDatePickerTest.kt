package com.wingmark.app.ui.components

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WingmarkDatePickerTest {
    @Test
    fun dateInMonthKeepsDayWhenPossible() {
        val result = dateInMonth(LocalDate.of(2026, 1, 15), YearMonth.of(2024, 3))
        assertEquals(LocalDate.of(2024, 3, 15), result)
    }

    @Test
    fun dateInMonthClampsToLastDay() {
        val result = dateInMonth(LocalDate.of(2026, 1, 31), YearMonth.of(2026, 2))
        assertEquals(LocalDate.of(2026, 2, 28), result)
    }

    @Test
    fun datePickerYearsIncludeAnchorAndCurrentNewestFirst() {
        val years = datePickerYears(anchorYear = 2026, currentYear = 2026)
        assertEquals(2026, years.first())
        assertEquals(1900, years.last())
        assertTrue(years.contains(2026))
    }

    @Test
    fun datePickerYearsExpandForOlderAnchor() {
        val years = datePickerYears(anchorYear = 1890, currentYear = 2026)
        assertEquals(2026, years.first())
        assertEquals(1890, years.last())
    }
}
