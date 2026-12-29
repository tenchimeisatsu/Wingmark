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

class HttpSoundIdClientTest {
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
    fun analyze_success_parsesPredictions() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        """
                        {
                          "predictions": [
                            {
                              "label": "Erithacus rubecula_European Robin",
                              "scientific_name": "Erithacus rubecula",
                              "confidence": 0.55
                            }
                          ]
                        }
                        """.trimIndent(),
                    ),
            )
            val client =
                HttpSoundIdClient(
                    okHttpClient = HttpSoundIdClient.defaultOkHttpClient(),
                    baseUrl = server.url("/").toString().trimEnd('/'),
                    maxAttempts = 1,
                )
            val audio = tempWav()

            val result = client.analyze(audio, GeoHint(latitude = 55.75, longitude = 37.62, weekOfYear = 20))

            assertTrue(result is SoundIdAnalyzeResult.Success)
            val predictions = (result as SoundIdAnalyzeResult.Success).predictions
            assertEquals("Erithacus rubecula", predictions.single().scientificName)
            val request = server.takeRequest()
            assertTrue(request.path!!.endsWith("/v1/analyze"))
            assertEquals("POST", request.method)
        }

    @Test
    fun analyze_serviceUnavailable_retriesThenFails() =
        runTest {
            repeat(2) {
                server.enqueue(MockResponse().setResponseCode(503))
            }
            val client =
                HttpSoundIdClient(
                    okHttpClient = HttpSoundIdClient.defaultOkHttpClient(),
                    baseUrl = server.url("/").toString().trimEnd('/'),
                    maxAttempts = 2,
                    retryDelayMs = 0,
                )
            val audio = tempWav()

            val result = client.analyze(audio, null)

            assertTrue(result is SoundIdAnalyzeResult.Failure)
            assertEquals(
                SoundIdAnalyzeResult.Failure.Kind.ServiceUnavailable,
                (result as SoundIdAnalyzeResult.Failure).kind,
            )
            assertEquals(2, server.requestCount)
        }

    @Test
    fun analyze_payloadTooLarge_returnsDedicatedFailure() =
        runTest {
            server.enqueue(MockResponse().setResponseCode(413))
            val client =
                HttpSoundIdClient(
                    okHttpClient = HttpSoundIdClient.defaultOkHttpClient(),
                    baseUrl = server.url("/").toString().trimEnd('/'),
                    maxAttempts = 1,
                )

            val result = client.analyze(tempWav(), null)

            assertTrue(result is SoundIdAnalyzeResult.Failure)
            assertEquals(
                SoundIdAnalyzeResult.Failure.Kind.PayloadTooLarge,
                (result as SoundIdAnalyzeResult.Failure).kind,
            )
        }

    private fun tempWav(): File =
        File.createTempFile("wingmark-test", ".wav").apply {
            writeBytes(byteArrayOf(0x52, 0x49, 0x46, 0x46))
            deleteOnExit()
        }
}
