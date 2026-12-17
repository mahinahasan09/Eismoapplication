package com.example.eismoapplication.data.repository

import com.example.eismoapplication.data.auth.AuthRepository
import com.example.eismoapplication.data.local.StationDao
import com.example.eismoapplication.data.local.toDomain
import com.example.eismoapplication.data.local.toEntity
import com.example.eismoapplication.data.remote.EismoApiService
import com.example.eismoapplication.data.remote.StationMapper
import com.example.eismoapplication.data.remote.UnauthenticatedRequestException
import com.example.eismoapplication.domain.model.RoadStation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class CachedStationsState(
    val stations: List<RoadStation>,
    val lastUpdatedMillis: Long?
)

enum class RefreshFailureReason {
    UNAUTHENTICATED,
    OFFLINE,
    REQUEST_FAILED
}

sealed interface RefreshResult {
    data object Success : RefreshResult
    data class Failure(val reason: RefreshFailureReason) : RefreshResult
}

interface StationRepository {
    val cachedStations: Flow<CachedStationsState>
    suspend fun refreshStations(): RefreshResult
    suspend fun clearCache()
}

class DefaultStationRepository(
    private val apiService: EismoApiService,
    private val stationDao: StationDao,
    private val authRepository: AuthRepository,
    private val networkChecker: NetworkChecker,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : StationRepository {

    override val cachedStations: Flow<CachedStationsState> = combine(
        stationDao.observeStations(),
        stationDao.observeLastUpdatedMillis()
    ) { entities, lastUpdatedMillis ->
        CachedStationsState(
            stations = entities.map { it.toDomain() },
            lastUpdatedMillis = lastUpdatedMillis
        )
    }

    override suspend fun refreshStations(): RefreshResult {
        if (!authRepository.isSignedIn()) {
            return RefreshResult.Failure(RefreshFailureReason.UNAUTHENTICATED)
        }
        if (!networkChecker.isOnline()) {
            return RefreshResult.Failure(RefreshFailureReason.OFFLINE)
        }

        return try {
            val dtos = apiService.getWeatherConditions()
            val stations = StationMapper.mapValidStations(dtos)
            if (stations.isEmpty()) {
                // An empty feed is never a valid state: keep the saved stations and their timestamp.
                return RefreshResult.Failure(RefreshFailureReason.REQUEST_FAILED)
            }
            stationDao.replaceCache(
                stations = stations.map { it.toEntity() },
                updatedAtMillis = clockMillis()
            )
            RefreshResult.Success
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: UnauthenticatedRequestException) {
            RefreshResult.Failure(RefreshFailureReason.UNAUTHENTICATED)
        } catch (throwable: Throwable) {
            val reason = if (!networkChecker.isOnline() || throwable.isOfflineException()) {
                RefreshFailureReason.OFFLINE
            } else {
                RefreshFailureReason.REQUEST_FAILED
            }
            RefreshResult.Failure(reason)
        }
    }

    override suspend fun clearCache() {
        stationDao.clearCache()
    }

    private fun Throwable.isOfflineException(): Boolean =
        this is UnknownHostException ||
            this is ConnectException ||
            this is NoRouteToHostException ||
            this is SocketTimeoutException ||
            cause?.isOfflineException() == true
}
