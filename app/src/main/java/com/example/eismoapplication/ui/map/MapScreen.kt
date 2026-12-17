package com.example.eismoapplication.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.eismoapplication.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MapScreen(
    viewModel: MapViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val accountCreatedMessage = stringResource(R.string.auth_account_created_success)

    var showSurfaceSheet by rememberSaveable { mutableStateOf(false) }
    var showDataCreditDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel, accountCreatedMessage) {
        viewModel.events.collect { event ->
            when (event) {
                MapEvent.ShowAccountCreated -> {
                    snackbarHostState.showSnackbar(accountCreatedMessage)
                }
            }
        }
    }

    val locale = Locale.getDefault()
    val formattedLastUpdated = remember(state.lastUpdatedMillis, locale) {
        state.lastUpdatedMillis?.let { millis ->
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
                .format(Date(millis))
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 56.dp)
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            MapLibreMapView(
                stations = state.filteredStations,
                cameraState = state.cameraState,
                onStationClick = viewModel::onSelectStation,
                onCameraMoved = viewModel::onCameraMoved,
                modifier = Modifier.fillMaxSize()
            )

            MapTopOverlay(
                filters = state.filters,
                visibleCount = state.visibleCount,
                totalCount = state.totalCount,
                formattedLastUpdated = formattedLastUpdated,
                syncStatus = state.syncStatus,
                hasLoadedCacheOnce = state.hasLoadedCacheOnce,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onToggleWarningsOnly = viewModel::onToggleWarningsOnly,
                onRoadTypeChange = viewModel::onRoadTypeChange,
                onOpenSurfaceSheet = { showSurfaceSheet = true },
                onClearFilters = viewModel::onClearFilters,
                onRefresh = viewModel::refresh,
                onOpenDataCredit = { showDataCreditDialog = true },
                onSignOut = viewModel::signOut,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )

            CollapsibleMapLegend(
                expanded = state.isLegendExpanded,
                onToggle = viewModel::onToggleLegend,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 12.dp, bottom = 12.dp)
            )
        }
    }

    state.selectedStation?.let { station ->
        StationDetailSheet(
            station = station,
            onDismiss = viewModel::onDismissStation
        )
    }

    if (showSurfaceSheet) {
        SurfaceFilterSheet(
            selectedSurfaces = state.filters.selectedSurfaces,
            onSelectionChange = viewModel::onSurfaceSelectionChange,
            onDismiss = { showSurfaceSheet = false }
        )
    }

    if (showDataCreditDialog) {
        DataCreditDialog(
            formattedLastUpdated = formattedLastUpdated,
            onDismiss = { showDataCreditDialog = false }
        )
    }
}
