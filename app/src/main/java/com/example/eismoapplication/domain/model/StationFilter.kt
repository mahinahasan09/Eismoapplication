package com.example.eismoapplication.domain.model

enum class RoadTypeFilter {
    ALL,
    MAIN_ROADS,
    OTHER_ROADS
}

data class StationFilters(
    val query: String = "",
    val warningsOnly: Boolean = false,
    val roadType: RoadTypeFilter = RoadTypeFilter.ALL,
    val selectedSurfaces: Set<RoadSurface> = emptySet()
) {
    val isAnyActive: Boolean
        get() = query.isNotBlank() ||
            warningsOnly ||
            roadType != RoadTypeFilter.ALL ||
            selectedSurfaces.isNotEmpty()

    fun filterStations(stations: List<RoadStation>): List<RoadStation> {
        val normalizedQuery = query.trim().lowercase()
        return stations.filter { station ->
            matchesQuery(station, normalizedQuery) &&
                (!warningsOnly || station.hasActiveWarning) &&
                matchesRoadType(station) &&
                matchesSurface(station)
        }
    }

    private fun matchesQuery(station: RoadStation, normalizedQuery: String): Boolean {
        if (normalizedQuery.isEmpty()) return true
        return station.stationName?.lowercase()?.contains(normalizedQuery) == true ||
            station.roadNumber?.lowercase()?.contains(normalizedQuery) == true ||
            station.roadName?.lowercase()?.contains(normalizedQuery) == true
    }

    private fun matchesRoadType(station: RoadStation): Boolean = when (roadType) {
        RoadTypeFilter.ALL -> true
        RoadTypeFilter.MAIN_ROADS -> station.isMainRoad
        RoadTypeFilter.OTHER_ROADS -> !station.isMainRoad
    }

    private fun matchesSurface(station: RoadStation): Boolean =
        selectedSurfaces.isEmpty() || station.surface in selectedSurfaces
}
