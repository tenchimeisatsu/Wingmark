package com.wingmark.core.birdnet

import java.io.File
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WildEchoSoundIdClientTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun analyze_success_parsesBirdPredictions() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        """
                        {
                          "predictions": [
                            {
                              "common_name": "European Robin",
                              "scientific_name": "Erithacus rubecula",
                              "taxonomic_group": "bird",
                              "confidence": 0.55
                            }
                          ]
                        }
                        """.trimIndent(),
                    ),
            )
            val temp = File.createTempFile("wingmark-wildecho", ".wav")
            temp.deleteOnExit()
            temp.writeBytes(ByteArray(16) { 1 })
            val client =
                WildEchoSoundIdClient(
                    okHttpClient = WildEchoSoundIdClient.defaultOkHttpClient(),
                    identifyUrl = server.url("/v1/identify").toString(),
                    maxAttempts = 1,
                )

            val result = client.analyze(temp)
            assertTrue(result is SoundIdAnalyzeResult.Success)
            val prediction = (result as SoundIdAnalyzeResult.Success).predictions.single()
            assertEquals("Erithacus rubecula", prediction.scientificName)

            val recorded = server.takeRequest()
            assertEquals("POST", recorded.method)
            assertTrue(recorded.body.readUtf8().contains("name=\"file\""))
        }
}
