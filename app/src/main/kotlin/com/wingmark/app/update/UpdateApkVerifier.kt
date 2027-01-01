package com.wingmark.app.update

import android.content.Context
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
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
            val flags = UpdateApkSigning.flagsForSdk(Build.VERSION.SDK_INT)
            val archiveInfo =
                packageManager.getPackageArchiveInfo(apk.absolutePath, flags)
                    ?: throw AppUpdateException.UntrustedApk
            if (archiveInfo.packageName != context.packageName) {
                throw AppUpdateException.UntrustedApk
            }
            val installed =
                packageManager.getPackageInfo(context.packageName, flags)
            val archiveCerts =
                UpdateApkSigning.sha256Digests(
                    UpdateApkSigning.certificateBytes(Build.VERSION.SDK_INT, archiveInfo),
                )
            val installedCerts =
                UpdateApkSigning.sha256Digests(
                    UpdateApkSigning.certificateBytes(Build.VERSION.SDK_INT, installed),
                )
            if (!UpdateApkSigning.certificatesMatch(archiveCerts, installedCerts)) {
                throw AppUpdateException.UntrustedApk
            }
        }
    }
