package com.example.eismoapplication.data.remote

import com.example.eismoapplication.domain.model.RoadStation
import com.example.eismoapplication.domain.model.RoadWarning
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.roundToInt

object StationMapper {

    fun mapValidStations(dtos: List<StationDto>): List<RoadStation> =
        dtos.mapNotNull { it.toDomainOrNull() }

    fun StationDto.toDomainOrNull(): RoadStation? {
        val parsedLat = lat.asSafeDouble() ?: return null
        val parsedLng = lng.asSafeDouble() ?: return null
        if (!isValidCoordinate(parsedLat, parsedLng)) return null

        val stationName = irenginys.asSafeString()
        val resolvedId = id.asSafeString()
            ?: buildFallbackId(parsedLat, parsedLng, stationName)

        val mappedWarnings = perspejimai.orEmpty().mapNotNull { warning ->
            val code = warning?.kodas.asSafeString()
            val title = warning?.pavadinimas.asSafeString()
            if (code == null && title == null) null else RoadWarning(code = code, title = title)
        }

        return RoadStation(
            id = resolvedId,
            stationName = stationName,
            roadNumber = numeris.asSafeString(),
            roadName = pavadinimas.asSafeString(),
            kilometer = kilometras.asSafeDouble(),
            collectedAtMillis = surinkimoDataUnix.asSafeUnixSecondsToMillis(),
            airTemperatureC = oroTemperatura.asSafeDouble(),
            roadTemperatureC = dangosTemperatura.asSafeDouble(),
            windSpeedAvgMs = vejoGreitisVidut.asSafeDouble(),
            windSpeedMaxMs = vejoGreitisMaks.asSafeDouble(),
            windDirectionRaw = vejoKryptis.asSafeString(),
            precipitationTypeRaw = krituliuTipas.asSafeString(),
            precipitationAmountMm = krituliuKiekis.asSafeDouble(),
            visibilityM = matomumas.asSafeInt(),
            roadSurfaceRaw = kelioDanga.asSafeString(),
            gripCoefficient = sukibimoKoeficientas.asSafeDouble(),
            latitude = parsedLat,
            longitude = parsedLng,
            warnings = mappedWarnings
        )
    }

    internal fun isValidCoordinate(lat: Double, lng: Double): Boolean {
        if (!lat.isFinite() || !lng.isFinite()) return false
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return false
        if (lat == 0.0 && lng == 0.0) return false
        return true
    }

    internal fun JsonPrimitive?.asSafeString(): String? {
        if (this == null || this is JsonNull) return null
        val text = contentOrNull?.trim() ?: return null
        if (text.isEmpty() || text.equals("null", ignoreCase = true)) return null
        return text
    }

    internal fun JsonPrimitive?.asSafeDouble(): Double? {
        val text = asSafeString() ?: return null
        val normalized = text.replace(',', '.')
        val value = normalized.toDoubleOrNull() ?: return null
        return value.takeIf { it.isFinite() }
    }

    internal fun JsonPrimitive?.asSafeInt(): Int? {
        val text = asSafeString() ?: return null
        return text.toIntOrNull()
            ?: asSafeDouble()?.takeIf {
                it >= Int.MIN_VALUE.toDouble() && it <= Int.MAX_VALUE.toDouble()
            }?.roundToInt()
    }

    internal fun JsonPrimitive?.asSafeUnixSecondsToMillis(): Long? {
        val text = asSafeString() ?: return null
        val seconds = text.toLongOrNull()
            ?: text.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }?.toLong()
            ?: return null
        if (seconds <= 0L) return null
        return seconds * 1000L
    }

    private fun buildFallbackId(lat: Double, lng: Double, stationName: String?): String =
        "${lat}_${lng}_${stationName.orEmpty()}"
}
