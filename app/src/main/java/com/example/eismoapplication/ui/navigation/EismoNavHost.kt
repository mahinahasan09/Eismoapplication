package com.example.eismoapplication.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.eismoapplication.data.auth.AuthState
import com.example.eismoapplication.di.AppContainer
import com.example.eismoapplication.ui.auth.AuthScreen
import com.example.eismoapplication.ui.auth.AuthViewModel
import com.example.eismoapplication.ui.map.MapScreen
import com.example.eismoapplication.ui.map.MapViewModel
import kotlinx.serialization.Serializable

@Serializable
data object AuthRoute

@Serializable
data object MapRoute

@Composable
fun EismoNavHost(appContainer: AppContainer) {
    val authState by appContainer.authRepository.authState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val initialDestination: Any = remember {
        if (appContainer.authRepository.isSignedIn()) MapRoute else AuthRoute
    }

    LaunchedEffect(authState) {
        when (authState) {
            is AuthState.SignedIn -> {
                navController.navigate(MapRoute) {
                    popUpTo<AuthRoute> { inclusive = true }
                    launchSingleTop = true
                }
            }
            AuthState.SignedOut -> {
                navController.navigate(AuthRoute) {
                    popUpTo<MapRoute> { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = initialDestination
    ) {
        composable<AuthRoute> {
            val authViewModel: AuthViewModel = viewModel(
                factory = AuthViewModel.factory(appContainer.authRepository)
            )
            AuthScreen(viewModel = authViewModel)
        }
        composable<MapRoute> {
            val mapViewModel: MapViewModel = viewModel(
                factory = MapViewModel.factory(
                    authRepository = appContainer.authRepository,
                    stationRepository = appContainer.stationRepository
                )
            )
            MapScreen(viewModel = mapViewModel)
        }
    }
}
