package com.wingmark.core.birdnet

import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultBirdIdEngineTest {
    private val catalogIndex =
        CatalogSpeciesIndex.from(
            FakeSoundIdClient.FAKE_PREDICTIONS.mapNotNull { prediction ->
                prediction.catalogSpeciesId?.let { id ->
                    CatalogSpeciesEntry(id = id, scientificName = prediction.scientificName)
                }
            },
        )

    private val catalogIndexSource =
        CatalogSpeciesIndexSource { catalogIndex }

    private val labelMapper = SpeciesLabelMapper()

    @Test
    fun identify_whenOffline_returnsUnavailableOffline() =
        runTest {
            val engine =
                DefaultBirdIdEngine(
                    soundIdClient = FakeSoundIdClient(simulatedLatencyMs = 0),
                    networkStatus = NetworkStatusProvider { false },
                    labelMapper = labelMapper,
                    catalogIndexSource = catalogIndexSource,
                )
            val file = File.createTempFile("wingmark-offline", ".wav").apply { deleteOnExit() }

            val result = engine.identify(file)

            assertEquals(BirdIdResult.UnavailableOffline, result)
        }

    @Test
    fun identify_whenOnline_delegatesToClient() =
        runTest {
            val engine =
                DefaultBirdIdEngine(
                    soundIdClient = FakeSoundIdClient(simulatedLatencyMs = 0),
                    networkStatus = NetworkStatusProvider { true },
                    labelMapper = labelMapper,
                    catalogIndexSource = catalogIndexSource,
                )
            val file = File.createTempFile("wingmark-online", ".wav").apply { deleteOnExit() }

            val result = engine.identify(file)

            assertTrue(result is BirdIdResult.Success)
            assertEquals(
                FakeSoundIdClient.FAKE_PREDICTIONS,
                (result as BirdIdResult.Success).predictions,
            )
        }
}
