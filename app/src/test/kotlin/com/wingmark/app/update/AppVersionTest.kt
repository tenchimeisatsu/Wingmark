package com.wingmark.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {
    @Test
    fun newerPatchIsDetected() {
        assertTrue(AppVersion.isNewer("1.0.4", "1.0.3"))
        assertTrue(AppVersion.isNewer("v1.1.0", "1.0.9"))
        assertFalse(AppVersion.isNewer("1.0.3", "1.0.3"))
        assertFalse(AppVersion.isNewer("v1.0.2", "1.0.3"))
    }

    @Test
    fun compareTreatsMissingPartsAsZero() {
        assertEquals(0, AppVersion.compare("1.0", "1.0.0"))
        assertTrue(AppVersion.compare("1.0.1", "1.0") > 0)
    }

    @Test
    fun normalizeStripsPrefixAndSuffix() {
        assertEquals("1.0.3", AppVersion.normalize("v1.0.3"))
        assertEquals("1.0.3", AppVersion.normalize("1.0.3-debug"))
    }
}
