package com.wingmark.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimePickerInputTest {
    @Test
    fun sanitizeKeepsTwoDigits() {
        assertEquals("23", sanitizeTimeDigits("2a3b9"))
        assertEquals("07", sanitizeTimeDigits("07"))
        assertEquals("", sanitizeTimeDigits("ab"))
    }

    @Test
    fun parseHourAcceptsZeroToTwentyThree() {
        assertEquals(0, parseTimePart("0", 0..23))
        assertEquals(9, parseTimePart("09", 0..23))
        assertEquals(23, parseTimePart("23", 0..23))
        assertNull(parseTimePart("24", 0..23))
        assertNull(parseTimePart("", 0..23))
    }

    @Test
    fun parseMinuteAcceptsZeroToFiftyNine() {
        assertEquals(0, parseTimePart("0", 0..59))
        assertEquals(59, parseTimePart("59", 0..59))
        assertNull(parseTimePart("60", 0..59))
        assertNull(parseTimePart("", 0..59))
    }
}
