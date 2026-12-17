package com.example.eismoapplication.data.remote

import com.example.eismoapplication.data.local.toDomain
import com.example.eismoapplication.data.local.toEntity
import com.example.eismoapplication.domain.model.RoadSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StationMapperTest {

    @Test
    fun `parses valid station with quoted numbers, UTF-8 strings, and unix seconds timestamp`() {
        val rawJson = """
            [
              {
                "id": "206",
                "irenginys": "Baisogala 144 75,51",
                "numeris": "144",
                "pavadinimas": "Jonava–Kėdainiai–Šeduva",
                "kilometras": "75.51",
                "surinkimo_data_unix": "1797471640",
                "oro_temperatura": "4.6",
                "dangos_temperatura": "3.6",
                "vejo_greitis_vidut": "3.1",
                "vejo_greitis_maks": "5.3",
                "vejo_kryptis": "Pietvakarių",
                "krituliu_tipas": "Rūkas",
                "krituliu_kiekis": "0",
                "matomumas": "404",
                "kelio_danga": "Pažliugęs sniegas",
                "sukibimo_koeficientas": "0.81",
                "ilguma": "483177",
                "platuma": "6166586",
                "lat": "55.633768",
                "lng": "23.732846",
                "perspejimai": [
                  {"pavadinimas": "Kelio dangos būklė: Šlapia", "kodas": "KDB_003"},
                  {"pavadinimas": "Ypač sudėtingos meteorologinės sąlygos", "kodas": "YSMS003"}
                ]
              }
            ]
        """.trimIndent()

        val dtos = EismoApiFactory.networkJson.decodeFromString<List<StationDto>>(rawJson)
        val stations = StationMapper.mapValidStations(dtos)

        assertEquals(1, stations.size)
        val station = stations.single()
        assertEquals("206", station.id)
        assertEquals("Baisogala 144 75,51", station.stationName)
        assertEquals("144", station.roadNumber)
        assertEquals("Jonava–Kėdainiai–Šeduva", station.roadName)
        assertEquals(75.51, station.kilometer!!, 0.001)
        assertEquals(1797471640000L, station.collectedAtMillis)
        assertEquals(4.6, station.airTemperatureC!!, 0.001)
        assertEquals(3.6, station.roadTemperatureC!!, 0.001)
        assertEquals(3.1, station.windSpeedAvgMs!!, 0.001)
        assertEquals(5.3, station.windSpeedMaxMs!!, 0.001)
        assertEquals("Pietvakarių", station.windDirectionRaw)
        assertEquals("Rūkas", station.precipitationTypeRaw)
        assertEquals(0.0, station.precipitationAmountMm!!, 0.001)
        assertEquals(404, station.visibilityM)
        assertEquals("Pažliugęs sniegas", station.roadSurfaceRaw)
        assertEquals(RoadSurface.SLUSH, station.surface)
        assertEquals(0.81, station.gripCoefficient!!, 0.001)
        assertEquals(55.633768, station.latitude, 0.000001)
        assertEquals(23.732846, station.longitude, 0.000001)
        assertEquals(2, station.warnings.size)
        assertTrue(station.hasActiveWarning)

        val roundTrip = station.toEntity().toDomain()
        assertEquals(station, roundTrip)
    }

    @Test
    fun `handles null, empty, and invalid scalar values without crashing`() {
        val rawJson = """
            [
              {
                "id": "",
                "irenginys": "   ",
                "numeris": null,
                "pavadinimas": "null",
                "kilometras": "invalid",
                "surinkimo_data_unix": "not-a-timestamp",
                "oro_temperatura": "",
                "dangos_temperatura": null,
                "vejo_greitis_vidut": "N/A",
                "vejo_greitis_maks": "-",
                "vejo_kryptis": "",
                "krituliu_tipas": null,
                "krituliu_kiekis": "abc",
                "matomumas": "unknown",
                "kelio_danga": "Klaida",
                "sukibimo_koeficientas": "",
                "lat": 54.6872,
                "lng": "25,2797",
                "perspejimai": [
                  null,
                  {"pavadinimas": "", "kodas": null},
                  {"pavadinimas": "Geros oro sąlygos", "kodas": "GS"},
                  {"pavadinimas": "Patenkinamos eismo sąlygos", "kodas": "PS"},
                  {"pavadinimas": "Nesudėtingos meteorologinės sąlygos", "kodas": "NMS"},
                  {"pavadinimas": "Kelio dangos būklė: Drėgna", "kodas": "KDB_002"}
                ]
              }
            ]
        """.trimIndent()

        val dtos = EismoApiFactory.networkJson.decodeFromString<List<StationDto>>(rawJson)
        val stations = StationMapper.mapValidStations(dtos)

        assertEquals(1, stations.size)
        val station = stations.single()
        assertTrue(station.id.isNotBlank())
        assertNull(station.stationName)
        assertNull(station.roadNumber)
        assertNull(station.roadName)
        assertNull(station.kilometer)
        assertNull(station.collectedAtMillis)
        assertNull(station.airTemperatureC)
        assertNull(station.roadTemperatureC)
        assertNull(station.windSpeedAvgMs)
        assertNull(station.windSpeedMaxMs)
        assertNull(station.windDirectionRaw)
        assertNull(station.precipitationTypeRaw)
        assertNull(station.precipitationAmountMm)
        assertNull(station.visibilityM)
        assertEquals("Klaida", station.roadSurfaceRaw)
        assertEquals(RoadSurface.UNKNOWN, station.surface)
        assertNull(station.gripCoefficient)
        assertEquals(54.6872, station.latitude, 0.0001)
        assertEquals(25.2797, station.longitude, 0.0001)
        assertEquals(4, station.warnings.size)
        assertFalse(station.hasActiveWarning)
    }

    @Test
    fun `skips stations with missing, zero, non-numeric, or out-of-range coordinates even if ilguma and platuma exist`() {
        val rawJson = """
            [
              {"id": "1", "ilguma": "483177", "platuma": "6166586", "lat": null, "lng": "23.7"},
              {"id": "2", "lat": "", "lng": "23.7"},
              {"id": "3", "lat": "abc", "lng": "23.7"},
              {"id": "4", "lat": "91.0", "lng": "23.7"},
              {"id": "5", "lat": "55.0", "lng": "181.0"},
              {"id": "6", "lat": "0", "lng": "0"},
              {"id": "7", "lat": "55.123", "lng": "24.456", "surinkimo_data_unix": "0"},
              {"id": "8", "lat": "55.456", "lng": "24.789", "surinkimo_data_unix": "-100"}
            ]
        """.trimIndent()

        val dtos = EismoApiFactory.networkJson.decodeFromString<List<StationDto>>(rawJson)
        val stations = StationMapper.mapValidStations(dtos)

        assertEquals(2, stations.size)
        assertEquals("7", stations[0].id)
        assertNull(stations[0].collectedAtMillis)
        assertEquals("8", stations[1].id)
        assertNull(stations[1].collectedAtMillis)
    }
}
