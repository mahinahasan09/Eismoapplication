package com.example.eismoapplication.ui.localization

import androidx.annotation.StringRes
import com.example.eismoapplication.R
import com.example.eismoapplication.domain.model.RoadSurface
import com.example.eismoapplication.domain.model.RoadWarning
import com.example.eismoapplication.ui.common.UiText

object WeatherTextMapper {

    fun surfaceText(raw: String?): UiText {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return UiText.StringResource(R.string.surface_unknown)
        return when (trimmed.lowercase()) {
            "sausa" -> UiText.StringResource(R.string.surface_dry)
            "drėgna" -> UiText.StringResource(R.string.surface_damp)
            "šlapia" -> UiText.StringResource(R.string.surface_wet)
            "sniegas" -> UiText.StringResource(R.string.surface_snow)
            "pažliugęs sniegas" -> UiText.StringResource(R.string.surface_slush)
            "klaida" -> UiText.StringResource(R.string.surface_unknown)
            else -> UiText.DynamicString(trimmed)
        }
    }

    @StringRes
    fun surfaceEnumLabelRes(surface: RoadSurface): Int = when (surface) {
        RoadSurface.DRY -> R.string.surface_dry
        RoadSurface.DAMP -> R.string.surface_damp
        RoadSurface.WET -> R.string.surface_wet
        RoadSurface.SNOW -> R.string.surface_snow
        RoadSurface.SLUSH -> R.string.surface_slush
        RoadSurface.UNKNOWN -> R.string.surface_unknown
    }

    fun precipitationTypeText(raw: String?): UiText {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return UiText.StringResource(R.string.value_no_data)
        return when (trimmed.lowercase()) {
            "kritulių nėra" -> UiText.StringResource(R.string.precip_none)
            "rūkas" -> UiText.StringResource(R.string.precip_fog)
            "migla" -> UiText.StringResource(R.string.precip_mist)
            "dulksna" -> UiText.StringResource(R.string.precip_drizzle)
            "dulksna, silpna" -> UiText.StringResource(R.string.precip_light_drizzle)
            "krituliai, silpni" -> UiText.StringResource(R.string.precip_light_precipitation)
            "lietus, silpnas" -> UiText.StringResource(R.string.precip_light_rain)
            "trumpalaikis lietus, silpnas" -> UiText.StringResource(R.string.precip_light_rain_showers)
            "lietus, vidutinis" -> UiText.StringResource(R.string.precip_moderate_rain)
            "lietus" -> UiText.StringResource(R.string.precip_rain)
            "sniegas" -> UiText.StringResource(R.string.precip_snow)
            "šlapdriba" -> UiText.StringResource(R.string.precip_sleet)
            else -> UiText.DynamicString(trimmed)
        }
    }

    fun windDirectionText(raw: String?): UiText {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return UiText.StringResource(R.string.value_no_data)
        return when (trimmed.lowercase()) {
            "šiaurės" -> UiText.StringResource(R.string.wind_dir_n)
            "šiaurės rytų" -> UiText.StringResource(R.string.wind_dir_ne)
            "rytų" -> UiText.StringResource(R.string.wind_dir_e)
            "pietryčių" -> UiText.StringResource(R.string.wind_dir_se)
            "pietų" -> UiText.StringResource(R.string.wind_dir_s)
            "pietvakarių" -> UiText.StringResource(R.string.wind_dir_sw)
            "vakarų" -> UiText.StringResource(R.string.wind_dir_w)
            "šiaurės vakarų" -> UiText.StringResource(R.string.wind_dir_nw)
            "štilis", "ramu" -> UiText.StringResource(R.string.wind_dir_calm)
            else -> UiText.DynamicString(trimmed)
        }
    }

    fun warningText(warning: RoadWarning): UiText {
        val code = warning.code?.trim()?.uppercase()
        val mappedRes = when (code) {
            "GS" -> R.string.warning_code_gs
            "NMS" -> R.string.warning_code_nms
            "PS" -> R.string.warning_code_ps
            "PK" -> R.string.warning_code_pk
            "BS" -> R.string.warning_code_bs
            "BK" -> R.string.warning_code_bk
            "YSMS001" -> R.string.warning_code_ysms001
            "YSMS_01" -> R.string.warning_code_ysms_01
            "YSMS_02" -> R.string.warning_code_ysms_02
            "YSMS003" -> R.string.warning_code_ysms003
            "KR001" -> R.string.warning_code_kr001
            "KR013" -> R.string.warning_code_kr013
            "MAT001" -> R.string.warning_code_mat001
            "KDB_001" -> R.string.warning_code_kdb_001
            "KDB_002" -> R.string.warning_code_kdb_002
            "KDB_003" -> R.string.warning_code_kdb_003
            "KDB_004" -> R.string.warning_code_kdb_004
            "KDB_057" -> R.string.warning_code_kdb_057
            else -> null
        }
        if (mappedRes != null) return UiText.StringResource(mappedRes)

        val fallback = warning.title?.trim()?.takeIf { it.isNotEmpty() }
            ?: warning.code?.trim()?.takeIf { it.isNotEmpty() }
        return if (fallback != null) {
            UiText.DynamicString(fallback)
        } else {
            UiText.StringResource(R.string.value_no_data)
        }
    }
}
