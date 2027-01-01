package com.wingmark.app.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UpdateApkVerifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun verify(apk: File) {
            if (!apk.isFile || apk.length() <= 0L) {
                throw AppUpdateException.UntrustedApk
            }
            val packageManager = context.packageManager
            val archiveInfo =
                packageManager.getPackageArchiveInfo(apk.absolutePath, signingFlags())
                    ?: throw AppUpdateException.UntrustedApk
            if (archiveInfo.packageName != context.packageName) {
                throw AppUpdateException.UntrustedApk
            }
            val installed =
                packageManager.getPackageInfo(context.packageName, signingFlags())
            val archiveCerts = signingCertDigests(archiveInfo)
            val installedCerts = signingCertDigests(installed)
            if (archiveCerts.isEmpty() || installedCerts.isEmpty()) {
                throw AppUpdateException.UntrustedApk
            }
            if (archiveCerts.intersect(installedCerts).isEmpty()) {
                throw AppUpdateException.UntrustedApk
            }
        }

        private fun signingFlags(): Int =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }

        private fun signingCertDigests(info: android.content.pm.PackageInfo): Set<String> {
            val signatures =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val signingInfo = info.signingInfo ?: return emptySet()
                    if (signingInfo.hasMultipleSigners()) {
                        signingInfo.apkContentsSigners
                    } else {
                        signingInfo.signingCertificateHistory
                    }
                } else {
                    @Suppress("DEPRECATION")
                    info.signatures
                } ?: return emptySet()
            val digest = MessageDigest.getInstance("SHA-256")
            return signatures.map { signature ->
                digest.reset()
                digest.digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
            }.toSet()
        }
    }
