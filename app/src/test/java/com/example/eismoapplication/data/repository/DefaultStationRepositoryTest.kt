package com.example.eismoapplication.data.repository

import com.example.eismoapplication.data.auth.AuthActionResult
import com.example.eismoapplication.data.auth.AuthRepository
import com.example.eismoapplication.data.auth.AuthState
import com.example.eismoapplication.data.local.StationDao
import com.example.eismoapplication.data.local.StationEntity
import com.example.eismoapplication.data.local.SyncMetadataEntity
import com.example.eismoapplication.data.remote.EismoApiService
import com.example.eismoapplication.data.remote.StationDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.UnknownHostException

class DefaultStationRepositoryTest {

    @Test
    fun `refresh returns UNAUTHENTICATED and skips API when signed out`() = runTest {
        val dao = InMemoryStationDao()
        var apiCalls = 0
        val repo = DefaultStationRepository(
            apiService = object : EismoApiService {
                override suspend fun getWeatherConditions(): List<StationDto> {
                    apiCalls++
                    return emptyList()
                }
            },
            stationDao = dao,
            authRepository = StubAuthRepository(signedIn = false),
            networkChecker = NetworkChecker { true }
        )

        val result = repo.refreshStations()

        assertEquals(RefreshResult.Failure(RefreshFailureReason.UNAUTHENTICATED), result)
        assertEquals(0, apiCalls)
    }

    @Test
    fun `keeps cached stations and lastUpdatedMillis when refresh fails offline`() = runTest {
        val dao = InMemoryStationDao()
        dao.replaceCache(
            stations = listOf(sampleEntity("101")),
            updatedAtMillis = 1_700_000_000_000L
        )
        val repo = DefaultStationRepository(
            apiService = object : EismoApiService {
                override suspend fun getWeatherConditions(): List<StationDto> {
                    throw UnknownHostException("offline")
                }
            },
            stationDao = dao,
            authRepository = StubAuthRepository(signedIn = true),
            networkChecker = NetworkChecker { false }
        )

        val result = repo.refreshStations()
        val cached = repo.cachedStations.first()

        assertEquals(RefreshResult.Failure(RefreshFailureReason.OFFLINE), result)
        assertEquals(1, cached.stations.size)
        assertEquals("101", cached.stations.single().id)
        assertEquals(1_700_000_000_000L, cached.lastUpdatedMillis)
    }

    @Test
    fun `successful refresh replaces cached stations and updates timestamp`() = runTest {
        val dao = InMemoryStationDao()
        dao.replaceCache(
            stations = listOf(sampleEntity("old")),
            updatedAtMillis = 1_000L
        )
        val repo = DefaultStationRepository(
            apiService = object : EismoApiService {
                override suspend fun getWeatherConditions(): List<StationDto> = listOf(
                    StationDto(
                        id = JsonPrimitive("202"),
                        irenginys = JsonPrimitive("Kaunas"),
                        lat = JsonPrimitive("54.8985"),
                        lng = JsonPrimitive("23.9036")
                    )
                )
            },
            stationDao = dao,
            authRepository = StubAuthRepository(signedIn = true),
            networkChecker = NetworkChecker { true },
            clockMillis = { 2_000L }
        )

        val result = repo.refreshStations()
        val cached = repo.cachedStations.first()

        assertEquals(RefreshResult.Success, result)
        assertEquals(1, cached.stations.size)
        assertEquals("202", cached.stations.single().id)
        assertEquals(2_000L, cached.lastUpdatedMillis)
    }

    @Test
    fun `empty API response keeps cached stations and timestamp and reports failure`() = runTest {
        assertUnusableResponseKeepsCache(emptyList())
    }

    @Test
    fun `response without valid coordinates keeps cached stations and timestamp and reports failure`() = runTest {
        assertUnusableResponseKeepsCache(
            listOf(
                StationDto(id = JsonPrimitive("1"), lat = JsonPrimitive(""), lng = JsonPrimitive("")),
                StationDto(id = JsonPrimitive("2"), lat = JsonPrimitive("0"), lng = JsonPrimitive("0"))
            )
        )
    }

    @Test
    fun `empty API response on first load reports failure and leaves timestamp unset`() = runTest {
        val repo = repositoryReturning(InMemoryStationDao(), emptyList())

        val result = repo.refreshStations()
        val cached = repo.cachedStations.first()

        assertEquals(RefreshResult.Failure(RefreshFailureReason.REQUEST_FAILED), result)
        assertEquals(0, cached.stations.size)
        assertNull(cached.lastUpdatedMillis)
    }

    private suspend fun assertUnusableResponseKeepsCache(response: List<StationDto>) {
        val dao = InMemoryStationDao()
        dao.replaceCache(stations = listOf(sampleEntity("101")), updatedAtMillis = 1_000L)
        val repo = repositoryReturning(dao, response)

        val result = repo.refreshStations()
        val cached = repo.cachedStations.first()

        assertEquals(RefreshResult.Failure(RefreshFailureReason.REQUEST_FAILED), result)
        assertEquals(listOf("101"), cached.stations.map { it.id })
        assertEquals(1_000L, cached.lastUpdatedMillis)
    }

    private fun repositoryReturning(dao: StationDao, response: List<StationDto>) = DefaultStationRepository(
        apiService = object : EismoApiService {
            override suspend fun getWeatherConditions(): List<StationDto> = response
        },
        stationDao = dao,
        authRepository = StubAuthRepository(signedIn = true),
        networkChecker = NetworkChecker { true },
        clockMillis = { 2_000L }
    )

    private fun sampleEntity(id: String) = StationEntity(
        id = id,
        stationName = "Station $id",
        roadNumber = "A1",
        roadName = "Vilnius–Kaunas",
        kilometer = 10.0,
        collectedAtMillis = 1_700_000_000_000L,
        airTemperatureC = 1.0,
        roadTemperatureC = 0.5,
        windSpeedAvgMs = 2.0,
        windSpeedMaxMs = 4.0,
        windDirectionRaw = "Vakarų",
        precipitationTypeRaw = "Kritulių nėra",
        precipitationAmountMm = 0.0,
        visibilityM = 5000,
        roadSurfaceRaw = "Sausa",
        gripCoefficient = 0.82,
        latitude = 54.9,
        longitude = 23.9,
        warningsJson = "[]"
    )

    private class InMemoryStationDao : StationDao {
        private val stations = MutableStateFlow<List<StationEntity>>(emptyList())
        private val metadata = MutableStateFlow<SyncMetadataEntity?>(null)

        override fun observeStations(): Flow<List<StationEntity>> = stations
        override fun observeLastUpdatedMillis(): Flow<Long?> = metadata.map { it?.lastUpdatedMillis }

        override suspend fun insertStations(stations: List<StationEntity>) {
            this.stations.value = stations
        }

        override suspend fun deleteAllStations() {
            stations.value = emptyList()
        }

        override suspend fun upsertMetadata(metadata: SyncMetadataEntity) {
            this.metadata.value = metadata
        }

        override suspend fun deleteMetadata() {
            metadata.value = null
        }
    }

    private class StubAuthRepository(private val signedIn: Boolean) : AuthRepository {
        override val authState: StateFlow<AuthState> = MutableStateFlow(
            if (signedIn) AuthState.SignedIn("uid", "a@b.lt") else AuthState.SignedOut
        )
        override val accountCreatedNotice: StateFlow<Boolean> = MutableStateFlow(false)
        override fun isSignedIn(): Boolean = signedIn
        override fun consumeAccountCreatedNotice(): Boolean = false
        override suspend fun signIn(email: String, password: String) = AuthActionResult.Success
        override suspend fun register(email: String, password: String) = AuthActionResult.Success
        override suspend fun sendPasswordReset(email: String) = AuthActionResult.Success
        override suspend fun signOut() = Unit
    }
}
