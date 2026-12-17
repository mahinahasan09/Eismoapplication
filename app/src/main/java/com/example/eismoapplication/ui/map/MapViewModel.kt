package com.example.eismoapplication.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.eismoapplication.data.auth.AuthRepository
import com.example.eismoapplication.data.repository.RefreshFailureReason
import com.example.eismoapplication.data.repository.RefreshResult
import com.example.eismoapplication.data.repository.StationRepository
import com.example.eismoapplication.domain.model.RoadStation
import com.example.eismoapplication.domain.model.RoadSurface
import com.example.eismoapplication.domain.model.RoadTypeFilter
import com.example.eismoapplication.domain.model.StationFilters
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SyncStatus {
    IDLE,
    LOADING,
    OFFLINE,
    ERROR
}

data class MapCameraState(
    val latitude: Double = MapVisuals.LITHUANIA_LAT,
    val longitude: Double = MapVisuals.LITHUANIA_LNG,
    val zoom: Double = MapVisuals.LITHUANIA_ZOOM,
    val bearing: Double = 0.0,
    val tilt: Double = 0.0
)

data class MapUiState(
    val allStations: List<RoadStation> = emptyList(),
    val filteredStations: List<RoadStation> = emptyList(),
    val filters: StationFilters = StationFilters(),
    val lastUpdatedMillis: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.IDLE,
    val hasLoadedCacheOnce: Boolean = false,
    val selectedStationId: String? = null,
    val cameraState: MapCameraState = MapCameraState(),
    val isLegendExpanded: Boolean = false
) {
    val totalCount: Int get() = allStations.size
    val visibleCount: Int get() = filteredStations.size
    val selectedStation: RoadStation?
        get() = selectedStationId?.let { id -> allStations.firstOrNull { it.id == id } }
}

sealed interface MapEvent {
    data object ShowAccountCreated : MapEvent
}

class MapViewModel(
    private val authRepository: AuthRepository,
    private val stationRepository: StationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    private val _events = Channel<MapEvent>(Channel.BUFFERED)
    val events: Flow<MapEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            authRepository.accountCreatedNotice
                .filter { it }
                .collect {
                    if (authRepository.consumeAccountCreatedNotice()) {
                        _events.send(MapEvent.ShowAccountCreated)
                    }
                }
        }

        viewModelScope.launch {
            stationRepository.cachedStations.collect { cached ->
                _uiState.update { state ->
                    val filtered = state.filters.filterStations(cached.stations)
                    state.copy(
                        allStations = cached.stations,
                        filteredStations = filtered,
                        lastUpdatedMillis = cached.lastUpdatedMillis,
                        hasLoadedCacheOnce = true
                    )
                }
            }
        }

        refresh()
    }

    fun onSearchQueryChange(query: String) {
        updateFilters { it.copy(query = query) }
    }

    fun onToggleWarningsOnly() {
        updateFilters { it.copy(warningsOnly = !it.warningsOnly) }
    }

    fun onRoadTypeChange(roadType: RoadTypeFilter) {
        updateFilters { it.copy(roadType = roadType) }
    }

    fun onSurfaceSelectionChange(surfaces: Set<RoadSurface>) {
        updateFilters { it.copy(selectedSurfaces = surfaces) }
    }

    fun onClearFilters() {
        updateFilters { StationFilters() }
    }

    fun onSelectStation(stationId: String?) {
        _uiState.update { it.copy(selectedStationId = stationId) }
    }

    fun onDismissStation() {
        _uiState.update { it.copy(selectedStationId = null) }
    }

    fun onToggleLegend() {
        _uiState.update { it.copy(isLegendExpanded = !it.isLegendExpanded) }
    }

    fun onCameraMoved(
        latitude: Double,
        longitude: Double,
        zoom: Double,
        bearing: Double,
        tilt: Double
    ) {
        _uiState.update {
            it.copy(
                cameraState = MapCameraState(
                    latitude = latitude,
                    longitude = longitude,
                    zoom = zoom,
                    bearing = bearing,
                    tilt = tilt
                )
            )
        }
    }

    fun refresh() {
        if (_uiState.value.syncStatus == SyncStatus.LOADING) return
        viewModelScope.launch {
            _uiState.update { it.copy(syncStatus = SyncStatus.LOADING) }
            val result = stationRepository.refreshStations()
            val nextStatus = when (result) {
                RefreshResult.Success -> SyncStatus.IDLE
                is RefreshResult.Failure -> when (result.reason) {
                    RefreshFailureReason.OFFLINE -> SyncStatus.OFFLINE
                    RefreshFailureReason.UNAUTHENTICATED,
                    RefreshFailureReason.REQUEST_FAILED -> SyncStatus.ERROR
                }
            }
            _uiState.update { it.copy(syncStatus = nextStatus) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    private fun updateFilters(transform: (StationFilters) -> StationFilters) {
        _uiState.update { state ->
            val updatedFilters = transform(state.filters)
            state.copy(
                filters = updatedFilters,
                filteredStations = updatedFilters.filterStations(state.allStations)
            )
        }
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            stationRepository: StationRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MapViewModel(
                    authRepository = authRepository,
                    stationRepository = stationRepository
                ) as T
            }
        }
    }
}
