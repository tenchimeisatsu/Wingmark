package com.wingmark.app.ui.sighting

import androidx.lifecycle.SavedStateHandle
import com.wingmark.app.domain.usecase.GetSightingUseCase
import com.wingmark.app.domain.usecase.GetSpeciesUseCase
import com.wingmark.app.domain.usecase.SaveSightingUseCase
import com.wingmark.app.location.DeviceLocationReader
import com.wingmark.app.location.GeoCoordinates
import com.wingmark.app.location.PlaceNameResolver
import com.wingmark.app.testing.FakeSightingPhotoRepository
import com.wingmark.app.testing.FakeSightingRepository
import com.wingmark.app.testing.FakeSpeciesRepository
import com.wingmark.app.testing.MainDispatcherRule
import com.wingmark.app.testing.sampleSpecies
import com.wingmark.core.model.IdSource
import com.wingmark.core.model.Sighting
import com.wingmark.core.model.SightingPhoto
import com.wingmark.core.model.SyncStatus
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SaveSightingViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun prepareSetsSpeciesAndDefaultObservedTime() {
        val viewModel = createViewModel()

        viewModel.prepare("sp1", "Синица", "Parus major")

        val state = viewModel.uiState.value
        assertEquals("sp1", state.speciesId)
        assertEquals("Синица", state.commonNameRu)
        assertTrue(state.observedAtEpochMillis > 0L)
        assertTrue(state.canSave)
    }

    @Test
    fun prepareFromSoundIdSetsBirdnetMetadata() {
        val viewModel = createViewModel()

        viewModel.prepare(
            speciesId = "sp1",
            commonNameRu = "Синица",
            scientificName = "Parus major",
            audioFilePath = "/data/audio/clip.wav",
            idConfidence = 0.87f,
            idSource = IdSource.BIRDNET,
        )

        val state = viewModel.uiState.value
        assertEquals("/data/audio/clip.wav", state.preservedAudioFilePath)
        assertEquals(0.87f, state.preservedIdConfidence)
        assertEquals(IdSource.BIRDNET, state.preservedIdSource)
    }

    @Test
    fun saveInsertsManualSightingAndCallsSuccess() =
        runTest {
            val repository = FakeSightingRepository()
            val viewModel = createViewModel(repository = repository)
            viewModel.prepare("sp1", "Синица", "Parus major")
            viewModel.onNoteChange("  у парка  ")
            viewModel.fetchLocation()
            advanceUntilIdle()

            var success = false
            viewModel.save { success = true }
            advanceUntilIdle()

            assertTrue(success)
            assertEquals(1, repository.saved.size)
            val saved = repository.saved.single()
            assertEquals("sp1", saved.speciesId)
            assertEquals("у парка", saved.note)
            assertEquals(IdSource.MANUAL, saved.idSource)
            assertEquals(SyncStatus.LOCAL, saved.syncStatus)
            assertFalse(viewModel.uiState.value.isSaving)
        }

    @Test
    fun saveFromSoundIdPersistsAudioAndBirdnetFields() =
        runTest {
            val repository = FakeSightingRepository()
            val viewModel = createViewModel(repository = repository)
            viewModel.prepare(
                speciesId = "sp1",
                commonNameRu = "Синица",
                scientificName = "Parus major",
                audioFilePath = "/data/audio/clip.wav",
                idConfidence = 0.42f,
                idSource = IdSource.BIRDNET,
            )

            viewModel.save { }
            advanceUntilIdle()

            val saved = repository.saved.single()
            assertEquals("/data/audio/clip.wav", saved.audioFilePath)
            assertEquals(0.42f, saved.idConfidence)
            assertEquals(IdSource.BIRDNET, saved.idSource)
        }

    @Test
    fun fetchLocationUpdatesCoordinatesWhenReaderReturnsFix() =
        runTest {
            val viewModel =
                createViewModel(
                    locationReader =
                        DeviceLocationReader {
                            GeoCoordinates(latitude = 59.93, longitude = 30.31)
                        },
                )
            viewModel.prepare("sp1", "Синица", "Parus major")

            viewModel.fetchLocation()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.location is SightingLocationUi.Coordinates)
            assertEquals(59.93, state.latitude, 0.0001)
            assertEquals(30.31, state.longitude, 0.0001)
            assertEquals("Санкт-Петербург", state.placeLabel)
        }

    @Test
    fun savePersistsResolvedPlaceLabel() =
        runTest {
            val repository = FakeSightingRepository()
            val viewModel =
                createViewModel(
                    repository = repository,
                    locationReader =
                        DeviceLocationReader {
                            GeoCoordinates(latitude = 55.75, longitude = 37.62)
                        },
                )
            viewModel.prepare("sp1", "Синица", "Parus major")
            viewModel.fetchLocation()
            advanceUntilIdle()
            viewModel.save { }
            advanceUntilIdle()

            assertEquals("Москва", repository.saved.single().placeLabel)
        }

    @Test
    fun mapPickerOpensEvenIfLocationReaderFails() =
        runTest {
            val viewModel =
                createViewModel(
                    locationReader = DeviceLocationReader { error("нет доступа") },
                )
            viewModel.prepare("sp1", "Синица", "Parus major")

            viewModel.setMapPickerVisible(true)

            assertTrue(viewModel.uiState.value.showMapPicker)
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.showMapPicker)
        }

    @Test
    fun mapPickerOpensImmediatelyWithoutWaitingForLocation() =
        runTest {
            val viewModel = createViewModel()
            viewModel.prepare("sp1", "Синица", "Parus major")

            viewModel.setMapPickerVisible(true)

            assertTrue(viewModel.uiState.value.showMapPicker)
        }

    @Test
    fun mapPickerLocationDoesNotChangeSightingUntilPointApplied() =
        runTest {
            val viewModel =
                createViewModel(
                    locationReader =
                        DeviceLocationReader {
                            GeoCoordinates(latitude = 59.93, longitude = 30.31)
                        },
                )
            viewModel.prepare("sp1", "Синица", "Parus major")
            viewModel.applyMapPoint(55.75, 37.62)
            advanceUntilIdle()

            var locatedLat = 0.0
            var locatedLon = 0.0
            viewModel.readLocationForMapPicker(
                onLocated = { lat, lon ->
                    locatedLat = lat
                    locatedLon = lon
                },
                onUnavailable = { error("место должно определиться") },
            )
            advanceUntilIdle()

            assertEquals(59.93, locatedLat, 0.0001)
            assertEquals(30.31, locatedLon, 0.0001)
            assertEquals(55.75, viewModel.uiState.value.latitude, 0.0001)
            assertEquals(37.62, viewModel.uiState.value.longitude, 0.0001)
            assertEquals("Москва", viewModel.uiState.value.placeLabel)

            viewModel.applyMapPoint(locatedLat, locatedLon)
            advanceUntilIdle()

            assertEquals(59.93, viewModel.uiState.value.latitude, 0.0001)
            assertEquals(30.31, viewModel.uiState.value.longitude, 0.0001)
            assertEquals("Санкт-Петербург", viewModel.uiState.value.placeLabel)
        }

    @Test
    fun applyMapPointStoresCoordinatesAndClosesPicker() =
        runTest {
            val viewModel = createViewModel()
            viewModel.prepare("sp1", "Синица", "Parus major")
            viewModel.setMapPickerVisible(true)
            advanceUntilIdle()

            viewModel.applyMapPoint(55.75, 37.62)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.showMapPicker)
            assertEquals(55.75, state.latitude, 0.0001)
            assertEquals(37.62, state.longitude, 0.0001)
            assertEquals("Москва", state.placeLabel)
        }

    @Test
    fun loadForEditPopulatesStateFromExistingSighting() =
        runTest {
            val repository = FakeSightingRepository()
            val speciesRepo = FakeSpeciesRepository()
            speciesRepo.put(sampleSpecies(id = "sp1", commonNameRu = "Дятел"))
            val existing =
                Sighting(
                    id = "sg-edit",
                    speciesId = "sp1",
                    observedAtEpoch = 1234L,
                    latitude = 1.0,
                    longitude = 2.0,
                    placeLabel = "лес",
                    note = "стук",
                    idSource = IdSource.MANUAL,
                    syncStatus = SyncStatus.LOCAL,
                )
            repository.save(existing)

            val viewModel =
                createViewModel(repository = repository, speciesRepository = speciesRepo)
            viewModel.loadForEdit("sg-edit")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("sg-edit", state.editingSightingId)
            assertEquals("Дятел", state.commonNameRu)
            assertEquals("стук", state.note)
            assertEquals(1234L, state.observedAtEpochMillis)
            assertTrue(state.ownPhotos.isEmpty())
        }

    @Test
    fun loadForEditKeepsExistingPhotos() =
        runTest {
            val repository = FakeSightingRepository()
            val photos = FakeSightingPhotoRepository()
            val savedPhoto =
                SightingPhoto(
                    id = "photo-saved",
                    sightingId = "sg-edit",
                    filePath = "sighting-photos/sg-edit/photo-saved.jpg",
                    sortOrder = 0,
                    createdAtEpoch = 1L,
                )
            photos.persistDraftPhotos(listOf(savedPhoto))
            repository.save(
                Sighting(
                    id = "sg-edit",
                    speciesId = "sp1",
                    observedAtEpoch = 1234L,
                    latitude = 1.0,
                    longitude = 2.0,
                    placeLabel = "лес",
                    note = "стук",
                    idSource = IdSource.MANUAL,
                    syncStatus = SyncStatus.LOCAL,
                ),
            )

            val viewModel = createViewModel(repository = repository, photoRepository = photos)
            viewModel.loadForEdit("sg-edit")
            advanceUntilIdle()

            assertEquals(listOf(savedPhoto), viewModel.uiState.value.ownPhotos)
            assertEquals(listOf(savedPhoto), photos.persisted)
        }

    @Test
    fun editAddsAndDeletesSavedPhotosWithoutLosingSighting() =
        runTest {
            val repository = FakeSightingRepository()
            val photos = FakeSightingPhotoRepository()
            val savedPhoto =
                SightingPhoto(
                    id = "photo-saved",
                    sightingId = "sg-edit",
                    filePath = "sighting-photos/sg-edit/photo-saved.jpg",
                    sortOrder = 0,
                    createdAtEpoch = 1L,
                )
            photos.persistDraftPhotos(listOf(savedPhoto))
            repository.save(
                Sighting(
                    id = "sg-edit",
                    speciesId = "sp1",
                    observedAtEpoch = 1234L,
                    latitude = 1.0,
                    longitude = 2.0,
                    placeLabel = "лес",
                    note = "стук",
                    idSource = IdSource.MANUAL,
                    syncStatus = SyncStatus.LOCAL,
                ),
            )

            val viewModel = createViewModel(repository = repository, photoRepository = photos)
            viewModel.loadForEdit("sg-edit")
            advanceUntilIdle()

            viewModel.createCameraCaptureFile()
            viewModel.onCameraCaptureResult(true)
            advanceUntilIdle()

            assertEquals(2, viewModel.uiState.value.ownPhotos.size)
            assertEquals(2, photos.persisted.size)
            assertTrue(photos.persisted.any { it.id == "photo-saved" })

            viewModel.deletePhoto("photo-saved")
            advanceUntilIdle()

            assertEquals(1, viewModel.uiState.value.ownPhotos.size)
            assertEquals(1, photos.persisted.size)
            assertTrue(photos.persisted.none { it.id == "photo-saved" })

            viewModel.onNoteChange("новый стук")
            viewModel.save { }
            advanceUntilIdle()

            assertEquals("sg-edit", repository.saved.last().id)
            assertEquals("новый стук", repository.saved.last().note)
            assertEquals(1, photos.persisted.size)
            assertEquals("sg-edit", photos.persisted.single().sightingId)
        }

    @Test
    fun leavingEditDoesNotDiscardSavedPhotos() =
        runTest {
            val repository = FakeSightingRepository()
            val photos = FakeSightingPhotoRepository()
            val savedPhoto =
                SightingPhoto(
                    id = "photo-saved",
                    sightingId = "sg-edit",
                    filePath = "sighting-photos/sg-edit/photo-saved.jpg",
                    sortOrder = 0,
                    createdAtEpoch = 1L,
                )
            photos.persistDraftPhotos(listOf(savedPhoto))
            repository.save(
                Sighting(
                    id = "sg-edit",
                    speciesId = "sp1",
                    observedAtEpoch = 1234L,
                    latitude = 1.0,
                    longitude = 2.0,
                    placeLabel = "лес",
                    note = "стук",
                    idSource = IdSource.MANUAL,
                    syncStatus = SyncStatus.LOCAL,
                ),
            )

            val viewModel = createViewModel(repository = repository, photoRepository = photos)
            viewModel.loadForEdit("sg-edit")
            advanceUntilIdle()

            var left = false
            viewModel.discardUnsavedDraft { left = true }
            advanceUntilIdle()

            assertTrue(left)
            assertTrue(photos.discardedSightingIds.isEmpty())
            assertEquals(listOf(savedPhoto), photos.persisted)
            assertEquals("sg-edit", repository.saved.single().id)
        }

    @Test
    fun savePersistsDraftPhotosWithStableSightingId() =
        runTest {
            val repository = FakeSightingRepository()
            val photos = FakeSightingPhotoRepository()
            val viewModel = createViewModel(repository = repository, photoRepository = photos)
            viewModel.prepare("sp1", "Синица", "Parus major")
            val draftId = viewModel.uiState.value.draftSightingId
            val capture = viewModel.createCameraCaptureFile()
            viewModel.onCameraCaptureResult(true)
            advanceUntilIdle()

            viewModel.save { }
            advanceUntilIdle()

            assertEquals(draftId, repository.saved.single().id)
            assertEquals(1, photos.persisted.size)
            assertEquals(draftId, photos.persisted.single().sightingId)
            assertTrue(!capture.exists() || capture.length() == 0L)
        }

    @Test
    fun discardUnsavedDraftDeletesPhotosAndDoesNotSaveSighting() =
        runTest {
            val repository = FakeSightingRepository()
            val photos = FakeSightingPhotoRepository()
            val viewModel = createViewModel(repository = repository, photoRepository = photos)
            viewModel.prepare("sp1", "Синица", "Parus major")
            val draftId = viewModel.uiState.value.draftSightingId
            viewModel.createCameraCaptureFile()
            viewModel.onCameraCaptureResult(true)
            advanceUntilIdle()
            assertEquals(1, viewModel.uiState.value.ownPhotos.size)

            var left = false
            viewModel.discardUnsavedDraft { left = true }
            advanceUntilIdle()

            assertTrue(left)
            assertTrue(repository.saved.isEmpty())
            assertEquals(listOf(draftId), photos.discardedSightingIds)
            assertTrue(photos.persisted.isEmpty())
        }

    @Test
    fun discardUnsavedDraftLeavesSavedSightingPhotos() =
        runTest {
            val repository = FakeSightingRepository()
            val photos = FakeSightingPhotoRepository()
            val savedPhoto =
                SightingPhoto(
                    id = "photo-saved",
                    sightingId = "sg-saved",
                    filePath = "sighting-photos/sg-saved/photo-saved.jpg",
                    sortOrder = 0,
                    createdAtEpoch = 1L,
                )
            photos.persistDraftPhotos(listOf(savedPhoto))
            repository.save(
                Sighting(
                    id = "sg-saved",
                    speciesId = "sp1",
                    observedAtEpoch = 1L,
                    latitude = 0.0,
                    longitude = 0.0,
                    placeLabel = "",
                    note = "",
                    idSource = IdSource.MANUAL,
                    syncStatus = SyncStatus.LOCAL,
                ),
            )

            val viewModel = createViewModel(repository = repository, photoRepository = photos)
            viewModel.prepare("sp1", "Синица", "Parus major")
            val draftId = viewModel.uiState.value.draftSightingId
            viewModel.createCameraCaptureFile()
            viewModel.onCameraCaptureResult(true)
            advanceUntilIdle()
            assertEquals(1, viewModel.uiState.value.ownPhotos.size)

            var left = false
            viewModel.discardUnsavedDraft { left = true }
            advanceUntilIdle()

            assertTrue(left)
            assertEquals(listOf(draftId), photos.discardedSightingIds)
            assertEquals(listOf(savedPhoto), photos.persisted)
            assertEquals("sg-saved", repository.saved.single().id)
        }

    @Test
    fun deleteDraftPhotoRemovesItWithoutSavingSighting() =
        runTest {
            val repository = FakeSightingRepository()
            val photos = FakeSightingPhotoRepository()
            val viewModel = createViewModel(repository = repository, photoRepository = photos)
            viewModel.prepare("sp1", "Синица", "Parus major")
            viewModel.createCameraCaptureFile()
            viewModel.onCameraCaptureResult(true)
            advanceUntilIdle()
            val photoId = viewModel.uiState.value.ownPhotos.single().id

            viewModel.deletePhoto(photoId)
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.ownPhotos.isEmpty())
            assertTrue(repository.saved.isEmpty())
            assertTrue(photos.persisted.isEmpty())
        }

    private fun createViewModel(
        repository: FakeSightingRepository = FakeSightingRepository(),
        speciesRepository: FakeSpeciesRepository = FakeSpeciesRepository(),
        photoRepository: FakeSightingPhotoRepository = FakeSightingPhotoRepository(),
        locationReader: DeviceLocationReader = DeviceLocationReader { null },
        placeNameResolver: PlaceNameResolver =
            object : PlaceNameResolver {
                override suspend fun resolve(
                    latitude: Double,
                    longitude: Double,
                ): String = if (latitude > 59.0) "Санкт-Петербург" else "Москва"
            },
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): SaveSightingViewModel =
        SaveSightingViewModel(
            saveSightingUseCase = SaveSightingUseCase(repository),
            getSightingUseCase = GetSightingUseCase(repository),
            getSpeciesUseCase = GetSpeciesUseCase(speciesRepository),
            deviceLocationReader = locationReader,
            placeNameResolver = placeNameResolver,
            photoRepository = photoRepository,
            savedStateHandle = savedStateHandle,
        )
}
