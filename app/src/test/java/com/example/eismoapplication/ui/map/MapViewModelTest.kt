package com.example.eismoapplication.ui.map

import com.example.eismoapplication.data.auth.AuthActionResult
import com.example.eismoapplication.data.auth.AuthRepository
import com.example.eismoapplication.data.auth.AuthState
import com.example.eismoapplication.data.repository.CachedStationsState
import com.example.eismoapplication.data.repository.RefreshResult
import com.example.eismoapplication.data.repository.StationRepository
import com.example.eismoapplication.domain.model.RoadStation
import com.example.eismoapplication.domain.model.RoadSurface
import com.example.eismoapplication.domain.model.RoadTypeFilter
import com.example.eismoapplication.domain.model.RoadWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `emits account created notice once and consumes flag`() = runTest {
        val authRepo = FakeAuthRepo(initialNotice = true)
        val stationRepo = FakeStationRepo(emptyList())
        val viewModel = MapViewModel(authRepo, stationRepo)

        val event = viewModel.events.first()
        advanceUntilIdle()

        assertEquals(MapEvent.ShowAccountCreated, event)
        assertFalse(authRepo.accountCreatedNotice.value)
    }

    @Test
    fun `updates filtered stations, clears filters, and preserves camera and selection`() = runTest {
        val s1 = sampleStation("1", "Vievis", "A1", "Sausa", emptyList())
        val s2 = sampleStation("2", "Baisogala", "144", "Šlapia", listOf(RoadWarning("BK", "Blogos")))
        val viewModel = MapViewModel(
            authRepository = FakeAuthRepo(initialNotice = false),
            stationRepository = FakeStationRepo(listOf(s1, s2))
        )
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.totalCount)
        assertEquals(2, viewModel.uiState.value.visibleCount)

        viewModel.onToggleWarningsOnly()
        viewModel.onRoadTypeChange(RoadTypeFilter.OTHER_ROADS)
        viewModel.onSurfaceSelectionChange(setOf(RoadSurface.WET))
        assertEquals(listOf("2"), viewModel.uiState.value.filteredStations.map { it.id })
        assertTrue(viewModel.uiState.value.filters.isAnyActive)

        viewModel.onSelectStation("2")
        assertEquals("2", viewModel.uiState.value.selectedStation?.id)

        viewModel.onCameraMoved(54.8, 24.1, 9.5, 10.0, 0.0)
        assertEquals(9.5, viewModel.uiState.value.cameraState.zoom, 0.001)

        viewModel.onClearFilters()
        assertFalse(viewModel.uiState.value.filters.isAnyActive)
        assertEquals(2, viewModel.uiState.value.visibleCount)

        viewModel.onDismissStation()
        assertNull(viewModel.uiState.value.selectedStation)
    }

    private fun sampleStation(
        id: String,
        name: String,
        roadNumber: String,
        surface: String,
        warnings: List<RoadWarning>
    ) = RoadStation(
        id = id,
        stationName = name,
        roadNumber = roadNumber,
        roadName = "Test Road",
        kilometer = 1.0,
        collectedAtMillis = 1_797_471_640_000L,
        airTemperatureC = 2.0,
        roadTemperatureC = 1.0,
        windSpeedAvgMs = 2.5,
        windSpeedMaxMs = 4.0,
        windDirectionRaw = "Pietų",
        precipitationTypeRaw = "Kritulių nėra",
        precipitationAmountMm = 0.0,
        visibilityM = 4000,
        roadSurfaceRaw = surface,
        gripCoefficient = 0.8,
        latitude = 55.0,
        longitude = 24.0,
        warnings = warnings
    )

    private class FakeAuthRepo(initialNotice: Boolean) : AuthRepository {
        override val authState: StateFlow<AuthState> =
            MutableStateFlow(AuthState.SignedIn("uid", "user@example.com"))
        private val _accountCreatedNotice = MutableStateFlow(initialNotice)
        override val accountCreatedNotice: StateFlow<Boolean> = _accountCreatedNotice
        override fun isSignedIn(): Boolean = true
        override fun consumeAccountCreatedNotice(): Boolean =
            _accountCreatedNotice.compareAndSet(true, false)
        override suspend fun signIn(email: String, password: String) = AuthActionResult.Success
        override suspend fun register(email: String, password: String) = AuthActionResult.Success
        override suspend fun sendPasswordReset(email: String) = AuthActionResult.Success
        override suspend fun signOut() = Unit
    }

    private class FakeStationRepo(stations: List<RoadStation>) : StationRepository {
        override val cachedStations: Flow<CachedStationsState> =
            MutableStateFlow(CachedStationsState(stations, 1_797_471_640_000L))
        override suspend fun refreshStations(): RefreshResult = RefreshResult.Success
        override suspend fun clearCache() = Unit
    }
}
