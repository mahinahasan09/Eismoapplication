package com.example.eismoapplication.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.eismoapplication.R
import com.example.eismoapplication.domain.model.RoadStation
import com.example.eismoapplication.domain.model.RoadWarning
import com.example.eismoapplication.ui.common.asString
import com.example.eismoapplication.ui.localization.WeatherTextMapper
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationDetailSheet(
    station: RoadStation,
    onDismiss: () -> Unit
) {
    val locale = Locale.getDefault()
    val noData = stringResource(R.string.value_no_data)
    val numberFormat = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }
    val collectedTimeText = remember(station.collectedAtMillis, locale) {
        station.collectedAtMillis?.let { millis ->
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
                .format(Date(millis))
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = station.stationName ?: noData,
                style = MaterialTheme.typography.titleLarge
            )

            val roadText = buildRoadDescription(
                roadNumber = station.roadNumber,
                roadName = station.roadName,
                kilometer = station.kilometer,
                numberFormat = numberFormat,
                kmUnit = stringResource(R.string.unit_km),
                noData = noData
            )
            Text(
                text = roadText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(MapVisuals.surfaceColor(station.surface))
                )
                DetailRow(
                    label = stringResource(R.string.detail_road_surface),
                    value = WeatherTextMapper.surfaceText(station.roadSurfaceRaw).asString(),
                    modifier = Modifier.weight(1f)
                )
            }

            DetailRow(
                label = stringResource(R.string.detail_grip_coefficient),
                value = station.gripCoefficient?.let { numberFormat.format(it) } ?: noData
            )

            DetailRow(
                label = stringResource(R.string.detail_air_temperature),
                value = station.airTemperatureC?.let {
                    stringResource(R.string.value_with_unit, numberFormat.format(it), stringResource(R.string.unit_celsius))
                } ?: noData
            )

            DetailRow(
                label = stringResource(R.string.detail_road_temperature),
                value = station.roadTemperatureC?.let {
                    stringResource(R.string.value_with_unit, numberFormat.format(it), stringResource(R.string.unit_celsius))
                } ?: noData
            )

            val windSummary = buildWindDescription(
                avgMs = station.windSpeedAvgMs,
                maxMs = station.windSpeedMaxMs,
                directionText = WeatherTextMapper.windDirectionText(station.windDirectionRaw).asString(),
                hasDirection = !station.windDirectionRaw.isNullOrBlank(),
                numberFormat = numberFormat,
                unitMs = stringResource(R.string.unit_meters_per_second),
                gustLabel = stringResource(R.string.detail_wind_gust_label),
                noData = noData
            )
            DetailRow(
                label = stringResource(R.string.detail_wind),
                value = windSummary
            )

            val precipType = WeatherTextMapper.precipitationTypeText(station.precipitationTypeRaw).asString()
            val precipAmount = station.precipitationAmountMm?.let {
                stringResource(R.string.value_with_unit, numberFormat.format(it), stringResource(R.string.unit_mm))
            }
            val precipValue = when {
                station.precipitationTypeRaw.isNullOrBlank() && precipAmount == null -> noData
                !station.precipitationTypeRaw.isNullOrBlank() && precipAmount != null -> "$precipType ($precipAmount)"
                !station.precipitationTypeRaw.isNullOrBlank() -> precipType
                else -> precipAmount ?: noData
            }
            DetailRow(
                label = stringResource(R.string.detail_precipitation),
                value = precipValue
            )

            DetailRow(
                label = stringResource(R.string.detail_visibility),
                value = station.visibilityM?.let {
                    stringResource(R.string.value_with_unit, numberFormat.format(it), stringResource(R.string.unit_meters))
                } ?: noData
            )

            DetailRow(
                label = stringResource(R.string.detail_collection_time),
                value = collectedTimeText ?: noData
            )

            HorizontalDivider()

            Text(
                text = stringResource(R.string.detail_warnings_header),
                style = MaterialTheme.typography.titleSmall
            )

            if (station.warnings.isEmpty()) {
                Text(
                    text = stringResource(R.string.detail_warnings_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                station.warnings.forEach { warning ->
                    WarningRow(warning = warning)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun WarningRow(warning: RoadWarning) {
    val isActionable = warning.isActionableWarning()
    val containerColor = if (isActionable) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isActionable) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isActionable) Icons.Filled.Warning else Icons.Filled.Info,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = WeatherTextMapper.warningText(warning).asString(),
                color = contentColor,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun buildRoadDescription(
    roadNumber: String?,
    roadName: String?,
    kilometer: Double?,
    numberFormat: NumberFormat,
    kmUnit: String,
    noData: String
): String {
    val parts = buildList {
        if (!roadNumber.isNullOrBlank()) add(roadNumber)
        if (!roadName.isNullOrBlank()) add(roadName)
        if (kilometer != null) add("${numberFormat.format(kilometer)} $kmUnit")
    }
    return if (parts.isEmpty()) noData else parts.joinToString(" · ")
}

private fun buildWindDescription(
    avgMs: Double?,
    maxMs: Double?,
    directionText: String,
    hasDirection: Boolean,
    numberFormat: NumberFormat,
    unitMs: String,
    gustLabel: String,
    noData: String
): String {
    val parts = buildList {
        if (avgMs != null) add("${numberFormat.format(avgMs)} $unitMs")
        if (maxMs != null) add("$gustLabel ${numberFormat.format(maxMs)} $unitMs")
        if (hasDirection) add(directionText)
    }
    return if (parts.isEmpty()) noData else parts.joinToString(" · ")
}
