package com.wingmark.core.birdnet

import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FakeSoundIdClientTest {
    @Test
    fun analyze_returnsFiveFixedPredictionsFromCatalog() =
        runTest {
            val temp = File.createTempFile("wingmark-fake", ".wav")
            temp.deleteOnExit()
            val client = FakeSoundIdClient(simulatedLatencyMs = 0)

            val result = client.analyze(temp, geoHint = null)

            assertEquals(
                FakeSoundIdClient.FAKE_PREDICTIONS,
                (result as SoundIdAnalyzeResult.Success).predictions,
            )
        }
}
