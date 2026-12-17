package com.example.eismoapplication.ui.map

import androidx.compose.ui.graphics.Color
import com.example.eismoapplication.domain.model.RoadSurface

object MapVisuals {
    const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
    const val LITHUANIA_LAT = 55.1694
    const val LITHUANIA_LNG = 23.8813
    const val LITHUANIA_ZOOM = 6.5

    const val WARNING_RING_HEX = "#D50000"
    val WarningRingColor = Color(0xFFD50000)

    fun surfaceHex(surface: RoadSurface): String = when (surface) {
        RoadSurface.DRY -> "#2E7D32"
        RoadSurface.DAMP -> "#00897B"
        RoadSurface.WET -> "#1565C0"
        RoadSurface.SNOW -> "#7E57C2"
        RoadSurface.SLUSH -> "#EF6C00"
        RoadSurface.UNKNOWN -> "#757575"
    }

    fun surfaceColor(surface: RoadSurface): Color = when (surface) {
        RoadSurface.DRY -> Color(0xFF2E7D32)
        RoadSurface.DAMP -> Color(0xFF00897B)
        RoadSurface.WET -> Color(0xFF1565C0)
        RoadSurface.SNOW -> Color(0xFF7E57C2)
        RoadSurface.SLUSH -> Color(0xFFEF6C00)
        RoadSurface.UNKNOWN -> Color(0xFF757575)
    }
}
