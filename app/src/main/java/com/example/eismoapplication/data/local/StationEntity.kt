package com.example.eismoapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.eismoapplication.domain.model.RoadStation
import com.example.eismoapplication.domain.model.RoadWarning
import kotlinx.serialization.json.Json

@Entity(tableName = "stations")
data class StationEntity(
    @PrimaryKey
    val id: String,
    val stationName: String?,
    val roadNumber: String?,
    val roadName: String?,
    val kilometer: Double?,
    val collectedAtMillis: Long?,
    val airTemperatureC: Double?,
    val roadTemperatureC: Double?,
    val windSpeedAvgMs: Double?,
    val windSpeedMaxMs: Double?,
    val windDirectionRaw: String?,
    val precipitationTypeRaw: String?,
    val precipitationAmountMm: Double?,
    val visibilityM: Int?,
    val roadSurfaceRaw: String?,
    val gripCoefficient: Double?,
    val latitude: Double,
    val longitude: Double,
    val warningsJson: String
)

private val storageJson = Json { ignoreUnknownKeys = true }

fun StationEntity.toDomain(): RoadStation {
    val parsedWarnings = runCatching {
        storageJson.decodeFromString<List<RoadWarning>>(warningsJson)
    }.getOrDefault(emptyList())

    return RoadStation(
        id = id,
        stationName = stationName,
        roadNumber = roadNumber,
        roadName = roadName,
        kilometer = kilometer,
        collectedAtMillis = collectedAtMillis,
        airTemperatureC = airTemperatureC,
        roadTemperatureC = roadTemperatureC,
        windSpeedAvgMs = windSpeedAvgMs,
        windSpeedMaxMs = windSpeedMaxMs,
        windDirectionRaw = windDirectionRaw,
        precipitationTypeRaw = precipitationTypeRaw,
        precipitationAmountMm = precipitationAmountMm,
        visibilityM = visibilityM,
        roadSurfaceRaw = roadSurfaceRaw,
        gripCoefficient = gripCoefficient,
        latitude = latitude,
        longitude = longitude,
        warnings = parsedWarnings
    )
}

fun RoadStation.toEntity(): StationEntity = StationEntity(
    id = id,
    stationName = stationName,
    roadNumber = roadNumber,
    roadName = roadName,
    kilometer = kilometer,
    collectedAtMillis = collectedAtMillis,
    airTemperatureC = airTemperatureC,
    roadTemperatureC = roadTemperatureC,
    windSpeedAvgMs = windSpeedAvgMs,
    windSpeedMaxMs = windSpeedMaxMs,
    windDirectionRaw = windDirectionRaw,
    precipitationTypeRaw = precipitationTypeRaw,
    precipitationAmountMm = precipitationAmountMm,
    visibilityM = visibilityM,
    roadSurfaceRaw = roadSurfaceRaw,
    gripCoefficient = gripCoefficient,
    latitude = latitude,
    longitude = longitude,
    warningsJson = storageJson.encodeToString(warnings)
)
