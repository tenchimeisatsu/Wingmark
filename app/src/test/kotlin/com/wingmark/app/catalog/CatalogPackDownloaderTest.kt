package com.wingmark.app.catalog

import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File

class CatalogPackDownloaderTest {
    private val downloader = CatalogPackDownloader(okHttpClient = okhttp3.OkHttpClient())

    @Test
    fun verifySha256_acceptsMatchingDigest() {
        val file = File.createTempFile("catalog", ".bin")
        try {
            file.writeBytes(byteArrayOf(1, 2, 3))
            val expected = "039058c6f2c0cb492c533b0a4d14ef77cc0f78abccced5287d84a1a2011cfb81"
            downloader.verifySha256(file, expected)
        } finally {
            file.delete()
        }
    }

    @Test
    fun verifySha256_rejectsMismatch() {
        val file = File.createTempFile("catalog", ".bin")
        try {
            file.writeBytes(byteArrayOf(9))
            assertThrows(CatalogPackException.Sha256Mismatch::class.java) {
                downloader.verifySha256(file, "00".repeat(32))
            }
        } finally {
            file.delete()
        }
    }
}
