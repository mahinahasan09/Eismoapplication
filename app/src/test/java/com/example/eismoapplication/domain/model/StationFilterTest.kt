package com.example.eismoapplication.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StationFilterTest {

    private val stations = listOf(
        station(
            id = "1",
            name = "Vievis A1",
            roadNumber = "A1",
            roadName = "Vilnius–Kaunas",
            surface = "Sausa",
            warnings = listOf(RoadWarning("GS", "Geros oro sąlygos"))
        ),
        station(
            id = "2",
            name = "Baisogala 144",
            roadNumber = "144",
            roadName = "Jonava–Kėdainiai–Šeduva",
            surface = "Šlapia",
            warnings = listOf(
                RoadWarning("KDB_003", "Kelio dangos būklė: Šlapia"),
                RoadWarning("NMS", "Nesudėtingos meteorologinės sąlygos"),
                RoadWarning("PS", "Patenkinamos eismo sąlygos")
            )
        ),
        station(
            id = "3",
            name = "Kartena A11",
            roadNumber = "A11",
            roadName = "Šiauliai–Palanga",
            surface = "Pažliugęs sniegas",
            warnings = listOf(
                RoadWarning("KDB_057", "Kelio dangos būklė: Pažliugęs sniegas"),
                RoadWarning("KR013", "Krituliai")
            )
        ),
        station(
            id = "4",
            name = "Nida 167",
            roadNumber = "167",
            roadName = "Smiltynė–Nida",
            surface = "Klaida",
            warnings = listOf(RoadWarning("YSMS003", "Ypač sudėtingos sąlygos"))
        ),
        station(
            id = "5",
            name = "Šiauliai A9",
            roadNumber = "a9",
            roadName = "Panevėžys–Šiauliai",
            surface = "",
            warnings = emptyList()
        )
    )

    @Test
    fun `search matches station name, road number, and road name case-insensitively`() {
        assertEquals(
            listOf("2"),
            StationFilters(query = "baisogala").filterStations(stations).map { it.id }
        )
        assertEquals(
            listOf("3"),
            StationFilters(query = "a11").filterStations(stations).map { it.id }
        )
        assertEquals(
            listOf("4"),
            StationFilters(query = "smiltynė").filterStations(stations).map { it.id }
        )
    }

    @Test
    fun `warnings only excludes GS, NMS, PS, and KDB_ codes`() {
        val filtered = StationFilters(warningsOnly = true).filterStations(stations)

        assertEquals(listOf("3", "4"), filtered.map { it.id })
        assertFalse(stations[0].hasActiveWarning)
        assertFalse(stations[1].hasActiveWarning)
        assertTrue(stations[2].hasActiveWarning)
        assertTrue(stations[3].hasActiveWarning)
        assertFalse(stations[4].hasActiveWarning)
    }

    @Test
    fun `road type distinguishes A-prefixed main roads from other roads`() {
        assertEquals(
            listOf("1", "3", "5"),
            StationFilters(roadType = RoadTypeFilter.MAIN_ROADS).filterStations(stations).map { it.id }
        )
        assertEquals(
            listOf("2", "4"),
            StationFilters(roadType = RoadTypeFilter.OTHER_ROADS).filterStations(stations).map { it.id }
        )
    }

    @Test
    fun `multi-select surface filter matches selected surfaces and maps Klaida and empty to UNKNOWN`() {
        val filtered = StationFilters(
            selectedSurfaces = setOf(RoadSurface.DRY, RoadSurface.UNKNOWN)
        ).filterStations(stations)

        assertEquals(listOf("1", "4", "5"), filtered.map { it.id })
    }

    @Test
    fun `combinable filters intersect all active criteria`() {
        val filters = StationFilters(
            query = "a",
            warningsOnly = true,
            roadType = RoadTypeFilter.OTHER_ROADS,
            selectedSurfaces = setOf(RoadSurface.UNKNOWN)
        )

        val filtered = filters.filterStations(stations)

        assertTrue(filters.isAnyActive)
        assertEquals(listOf("4"), filtered.map { it.id })
    }

    private fun station(
        id: String,
        name: String,
        roadNumber: String,
        roadName: String,
        surface: String?,
        warnings: List<RoadWarning>
    ) = RoadStation(
        id = id,
        stationName = name,
        roadNumber = roadNumber,
        roadName = roadName,
        kilometer = 10.0,
        collectedAtMillis = 1_797_471_640_000L,
        airTemperatureC = 1.5,
        roadTemperatureC = 0.5,
        windSpeedAvgMs = 3.0,
        windSpeedMaxMs = 5.0,
        windDirectionRaw = "Pietų",
        precipitationTypeRaw = "Kritulių nėra",
        precipitationAmountMm = 0.0,
        visibilityM = 5000,
        roadSurfaceRaw = surface,
        gripCoefficient = 0.78,
        latitude = 55.0,
        longitude = 24.0,
        warnings = warnings
    )
}
