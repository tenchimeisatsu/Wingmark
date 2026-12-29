package com.wingmark.app.catalog

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenPhotoLicenseTest {
    @Test
    fun allowsOpenLicensesWithAuthor() {
        assertTrue(OpenPhotoLicense.isAllowed("CC BY 4.0", "Иван"))
        assertTrue(OpenPhotoLicense.isAllowed("cc-by-sa", "Автор"))
        assertTrue(OpenPhotoLicense.isAllowed("CC0", "Wikimedia"))
        assertTrue(OpenPhotoLicense.isAllowed("Public domain", "Unknown photographer"))
    }

    @Test
    fun rejectsClosedOrIncompleteCredits() {
        assertFalse(OpenPhotoLicense.isAllowed("CC BY-NC 4.0", "Иван"))
        assertFalse(OpenPhotoLicense.isAllowed("CC BY-ND 4.0", "Иван"))
        assertFalse(OpenPhotoLicense.isAllowed("", "Иван"))
        assertFalse(OpenPhotoLicense.isAllowed("CC BY 4.0", ""))
        assertFalse(OpenPhotoLicense.isAllowed("All rights reserved", "Иван"))
    }
}
