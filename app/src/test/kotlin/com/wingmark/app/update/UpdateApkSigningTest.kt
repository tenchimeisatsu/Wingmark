package com.wingmark.app.update

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateApkSigningTest {
    @Test
    fun flagsIncludeGetSignaturesOnSupportedSdk() {
        @Suppress("DEPRECATION")
        val signatures = PackageManager.GET_SIGNATURES
        assertEquals(signatures, UpdateApkSigning.flagsForSdk(26))
        assertEquals(signatures, UpdateApkSigning.flagsForSdk(27))
        val pieAndNewer = UpdateApkSigning.flagsForSdk(28)
        assertTrue(pieAndNewer and signatures != 0)
        assertTrue(pieAndNewer and PackageManager.GET_SIGNING_CERTIFICATES != 0)
        assertEquals(pieAndNewer, UpdateApkSigning.flagsForSdk(29))
        assertEquals(pieAndNewer, UpdateApkSigning.flagsForSdk(33))
        assertEquals(pieAndNewer, UpdateApkSigning.flagsForSdk(35))
    }

    @Test
    fun archiveFallsBackToSignaturesWhenSigningInfoEmpty() {
        val archiveCert = byteArrayOf(1, 2, 3)
        val bytes =
            UpdateApkSigning.certificateBytes(
                sdkInt = 28,
                signingInfoPresent = false,
                hasMultipleSigners = false,
                apkContentsSigners = null,
                signingCertificateHistory = null,
                signatures = listOf(archiveCert),
            )
        assertEquals(listOf(archiveCert), bytes)
    }

    @Test
    fun archiveUsesSigningInfoWhenPresent() {
        val history = byteArrayOf(9, 9, 9)
        val legacy = byteArrayOf(1, 1, 1)
        val bytes =
            UpdateApkSigning.certificateBytes(
                sdkInt = 33,
                signingInfoPresent = true,
                hasMultipleSigners = false,
                apkContentsSigners = listOf(byteArrayOf(2, 2, 2)),
                signingCertificateHistory = listOf(history),
                signatures = listOf(legacy),
            )
        assertEquals(listOf(history), bytes)
    }

    @Test
    fun emptyCertificatesAreRejected() {
        val empty =
            UpdateApkSigning.certificateBytes(
                sdkInt = 29,
                signingInfoPresent = true,
                hasMultipleSigners = false,
                apkContentsSigners = emptyList(),
                signingCertificateHistory = emptyList(),
                signatures = emptyList(),
            )
        assertTrue(empty.isEmpty())
        assertFalse(
            UpdateApkSigning.certificatesMatch(
                UpdateApkSigning.sha256Digests(empty),
                UpdateApkSigning.sha256Digests(listOf(byteArrayOf(1))),
            ),
        )
        assertFalse(
            UpdateApkSigning.certificatesMatch(
                emptySet(),
                emptySet(),
            ),
        )
    }

    @Test
    fun matchingInstalledCertificateIsAccepted() {
        val cert = byteArrayOf(4, 5, 6)
        val archive = UpdateApkSigning.sha256Digests(listOf(cert))
        val installed = UpdateApkSigning.sha256Digests(listOf(cert))
        assertTrue(UpdateApkSigning.certificatesMatch(archive, installed))
        assertFalse(
            UpdateApkSigning.certificatesMatch(
                archive,
                UpdateApkSigning.sha256Digests(listOf(byteArrayOf(7, 8, 9))),
            ),
        )
    }
}
