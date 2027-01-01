package com.wingmark.app.update

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * Чтение сертификатов APK. На части API `getPackageArchiveInfo` заполняет
 * `signatures` только при [PackageManager.GET_SIGNATURES], даже если запрошен
 * [PackageManager.GET_SIGNING_CERTIFICATES].
 */
internal object UpdateApkSigning {
    fun flagsForSdk(sdkInt: Int): Int {
        @Suppress("DEPRECATION")
        val signatures = PackageManager.GET_SIGNATURES
        return if (sdkInt >= Build.VERSION_CODES.P) {
            signatures or PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            signatures
        }
    }

    fun certificateBytes(
        sdkInt: Int,
        info: PackageInfo,
    ): List<ByteArray> {
        if (sdkInt >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            if (signingInfo != null) {
                val fromSigningInfo =
                    if (signingInfo.hasMultipleSigners()) {
                        signingInfo.apkContentsSigners
                    } else {
                        signingInfo.signingCertificateHistory
                    }
                val bytes = signatureBytes(fromSigningInfo)
                if (bytes.isNotEmpty()) {
                    return bytes
                }
            }
        }
        @Suppress("DEPRECATION")
        return signatureBytes(info.signatures)
    }

    fun certificateBytes(
        sdkInt: Int,
        signingInfoPresent: Boolean,
        hasMultipleSigners: Boolean,
        apkContentsSigners: List<ByteArray>?,
        signingCertificateHistory: List<ByteArray>?,
        signatures: List<ByteArray>?,
    ): List<ByteArray> {
        if (sdkInt >= API_P && signingInfoPresent) {
            val fromSigningInfo =
                if (hasMultipleSigners) {
                    apkContentsSigners
                } else {
                    signingCertificateHistory
                }
            if (!fromSigningInfo.isNullOrEmpty()) {
                return fromSigningInfo
            }
        }
        return signatures.orEmpty()
    }

    fun sha256Digests(certificates: List<ByteArray>): Set<String> {
        if (certificates.isEmpty()) return emptySet()
        val digest = MessageDigest.getInstance("SHA-256")
        return certificates.map { certificate ->
            digest.reset()
            digest.digest(certificate).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    fun certificatesMatch(
        archive: Set<String>,
        installed: Set<String>,
    ): Boolean = archive.isNotEmpty() && installed.isNotEmpty() && archive.intersect(installed).isNotEmpty()

    private fun signatureBytes(signatures: Array<android.content.pm.Signature>?): List<ByteArray> =
        signatures
            ?.mapNotNull { signature -> signature.toByteArray()?.takeIf { it.isNotEmpty() } }
            .orEmpty()

    private const val API_P = 28
}
