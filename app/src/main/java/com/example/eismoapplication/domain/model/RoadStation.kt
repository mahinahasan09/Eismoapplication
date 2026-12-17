package com.example.eismoapplication.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class RoadWarning(
    val code: String?,
    val title: String?
) {
    fun isActionableWarning(): Boolean {
        val normalized = code?.trim()?.uppercase()
        if (normalized.isNullOrEmpty()) return !title.isNullOrBlank()
        if (normalized in INFORMATIONAL_CODES) return false
        if (normalized.startsWith(SURFACE_INFO_PREFIX)) return false
        return true
    }

    companion object {
        private val INFORMATIONAL_CODES = setOf("GS", "NMS", "PS")
        private const val SURFACE_INFO_PREFIX = "KDB_"
    }
}

enum class RoadSurface {
    DRY,
    DAMP,
    WET,
    SNOW,
    SLUSH,
    UNKNOWN;

    companion object {
        fun fromApiValue(raw: String?): RoadSurface {
            val normalized = raw?.trim()?.lowercase() ?: return UNKNOWN
            return when (normalized) {
                "sausa" -> DRY
                "drėgna" -> DAMP
                "šlapia" -> WET
                "sniegas" -> SNOW
                "pažliugęs sniegas" -> SLUSH
                "", "klaida" -> UNKNOWN
                else -> UNKNOWN
            }
        }
    }
}

data class RoadStation(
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
    val warnings: List<RoadWarning>
) {
    val surface: RoadSurface
        get() = RoadSurface.fromApiValue(roadSurfaceRaw)

    val isMainRoad: Boolean
        get() = roadNumber?.trim()?.startsWith("A", ignoreCase = true) == true

    val hasActiveWarning: Boolean
        get() = warnings.any { it.isActionableWarning() }
}
