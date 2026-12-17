package com.example.eismoapplication.ui.localization

import com.example.eismoapplication.R
import com.example.eismoapplication.domain.model.RoadWarning
import com.example.eismoapplication.ui.common.UiText
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherTextMapperTest {

    @Test
    fun `known surface values map to string resources`() {
        assertEquals(UiText.StringResource(R.string.surface_dry), WeatherTextMapper.surfaceText("Sausa"))
        assertEquals(UiText.StringResource(R.string.surface_damp), WeatherTextMapper.surfaceText("Drėgna"))
        assertEquals(UiText.StringResource(R.string.surface_wet), WeatherTextMapper.surfaceText("Šlapia"))
        assertEquals(UiText.StringResource(R.string.surface_slush), WeatherTextMapper.surfaceText("Pažliugęs sniegas"))
    }

    @Test
    fun `missing and error surface values map to unknown`() {
        val unknown = UiText.StringResource(R.string.surface_unknown)
        assertEquals(unknown, WeatherTextMapper.surfaceText(null))
        assertEquals(unknown, WeatherTextMapper.surfaceText(""))
        assertEquals(unknown, WeatherTextMapper.surfaceText("Klaida"))
    }

    @Test
    fun `unrecognised values keep the original API text`() {
        assertEquals(UiText.DynamicString("Ledas"), WeatherTextMapper.surfaceText("Ledas"))
        assertEquals(UiText.DynamicString("Kruša"), WeatherTextMapper.precipitationTypeText("Kruša"))
        assertEquals(
            UiText.DynamicString("Naujas įspėjimas"),
            WeatherTextMapper.warningText(RoadWarning("NEW_1", "Naujas įspėjimas"))
        )
    }

    @Test
    fun `warning codes map to their own string resources`() {
        assertEquals(
            UiText.StringResource(R.string.warning_code_kr013),
            WeatherTextMapper.warningText(RoadWarning("KR013", "Lijundra"))
        )
        assertEquals(
            UiText.StringResource(R.string.warning_code_ysms003),
            WeatherTextMapper.warningText(RoadWarning(" ysms003 ", null))
        )
    }
}
