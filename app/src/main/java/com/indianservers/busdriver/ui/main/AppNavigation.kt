package com.indianservers.busdriver.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.repository.AuthRepository
import com.indianservers.busdriver.data.repository.BusConfigRepository
import com.indianservers.busdriver.data.repository.DiagnosticsRepository
import com.indianservers.busdriver.data.repository.DriverMessageRepository
import com.indianservers.busdriver.data.repository.LocationRepository
import com.indianservers.busdriver.data.repository.LocationBroadcastRepository
import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.data.repository.SafetyRepository
import com.indianservers.busdriver.data.repository.SafetySyncRepository
import com.indianservers.busdriver.data.repository.SettingsRepository
import com.indianservers.busdriver.data.repository.SyncRepository
import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.domain.usecase.LoginUseCase
import com.indianservers.busdriver.service.location.LocationServiceController
import com.indianservers.busdriver.ui.busconfig.BusConfigScreen
import com.indianservers.busdriver.ui.busconfig.BusConfigViewModel
import com.indianservers.busdriver.ui.login.LoginScreen
import com.indianservers.busdriver.ui.login.LoginViewModel
import com.indianservers.busdriver.ui.dashboard.DashboardScreen
import com.indianservers.busdriver.ui.dashboard.DashboardViewModel
import com.indianservers.busdriver.ui.diagnostics.DiagnosticsScreen
import com.indianservers.busdriver.ui.diagnostics.DiagnosticsViewModel
import com.indianservers.busdriver.ui.permissions.LocationPermissionScreen
import com.indianservers.busdriver.ui.permissions.LocationPermissionViewModel
import com.indianservers.busdriver.ui.settings.SettingsScreen
import com.indianservers.busdriver.ui.settings.SettingsViewModel
import com.indianservers.busdriver.ui.safety.SafetyScreen
import com.indianservers.busdriver.ui.safety.SafetyViewModel
import com.indianservers.busdriver.ui.trip.StartTripScreen
import com.indianservers.busdriver.ui.trip.StartTripViewModel
import com.indianservers.busdriver.utils.DeviceUtils

@Composable
fun AppNavigation(
    settingsRepository: SettingsRepository,
    diagnosticsRepository: DiagnosticsRepository,
    sessionManager: SessionManager,
    authRepository: AuthRepository,
    busConfigRepository: BusConfigRepository,
    locationRepository: LocationRepository,
    locationBroadcastRepository: LocationBroadcastRepository,
    locationQueueRepository: LocationQueueRepository,
    syncRepository: SyncRepository,
    safetyRepository: SafetyRepository,
    safetySyncRepository: SafetySyncRepository,
    driverMessageRepository: DriverMessageRepository,
    tripRepository: TripRepository,
    locationServiceController: LocationServiceController,
    deviceUtils: DeviceUtils
) {
    val navController = rememberNavController()
    val session by sessionManager.sessionFlow.collectAsState(initial = null)
    val currentSession = session

    if (currentSession == null) {
        LoadingScreen()
        return
    }

    val viewModelFactory = appViewModelFactory(
        settingsRepository = settingsRepository,
        diagnosticsRepository = diagnosticsRepository,
        sessionManager = sessionManager,
        authRepository = authRepository,
        busConfigRepository = busConfigRepository,
        locationRepository = locationRepository,
        locationBroadcastRepository = locationBroadcastRepository,
        locationQueueRepository = locationQueueRepository,
        syncRepository = syncRepository,
        safetyRepository = safetyRepository,
        safetySyncRepository = safetySyncRepository,
        driverMessageRepository = driverMessageRepository,
        tripRepository = tripRepository,
        locationServiceController = locationServiceController,
        deviceUtils = deviceUtils
    )
    val startDestination = if (currentSession.isLoggedIn) {
        AppRoute.Dashboard.route
    } else {
        AppRoute.Login.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(AppRoute.Login.route) {
            val loginViewModel: LoginViewModel = viewModel(factory = viewModelFactory)
            LoginScreen(
                viewModel = loginViewModel,
                onOpenSettings = { navController.navigate(AppRoute.Settings.route) }
            )
        }

        composable(AppRoute.Dashboard.route) {
            val dashboardViewModel: DashboardViewModel = viewModel(factory = viewModelFactory)
            DashboardScreen(
                viewModel = dashboardViewModel,
                onOpenSettings = { navController.navigate(AppRoute.Settings.route) },
                onOpenBusConfig = { navController.navigate(AppRoute.BusConfig.route) },
                onOpenLocationPermission = { navController.navigate(AppRoute.LocationPermission.route) },
                onStartTrip = { navController.navigate(AppRoute.StartTrip.route) },
                onOpenDiagnostics = { navController.navigate(AppRoute.Diagnostics.route) },
                onOpenSafety = { navController.navigate(AppRoute.Safety.route) }
            )
        }

        composable(AppRoute.BusConfig.route) {
            if (!currentSession.isLoggedIn) {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(0)
                    }
                }
            } else {
                val busConfigViewModel: BusConfigViewModel = viewModel(factory = viewModelFactory)
                BusConfigScreen(
                    viewModel = busConfigViewModel,
                    onBack = { navController.popBackStack(AppRoute.Dashboard.route, inclusive = false) }
                )
            }
        }

        composable(AppRoute.Settings.route) {
            val settingsViewModel: SettingsViewModel = viewModel(factory = viewModelFactory)
            SettingsScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoute.LocationPermission.route) {
            if (!currentSession.isLoggedIn) {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(0)
                    }
                }
            } else {
                val permissionViewModel: LocationPermissionViewModel = viewModel(factory = viewModelFactory)
                LocationPermissionScreen(
                    viewModel = permissionViewModel,
                    onBack = { navController.popBackStack(AppRoute.Dashboard.route, inclusive = false) }
                )
            }
        }

        composable(AppRoute.StartTrip.route) {
            if (!currentSession.isLoggedIn) {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(0)
                    }
                }
            } else {
                val startTripViewModel: StartTripViewModel = viewModel(factory = viewModelFactory)
                StartTripScreen(
                    viewModel = startTripViewModel,
                    onBack = { navController.popBackStack(AppRoute.Dashboard.route, inclusive = false) }
                )
            }
        }

        composable(AppRoute.Diagnostics.route) {
            if (!currentSession.isLoggedIn) {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(0)
                    }
                }
            } else {
                val diagnosticsViewModel: DiagnosticsViewModel = viewModel(factory = viewModelFactory)
                DiagnosticsScreen(
                    viewModel = diagnosticsViewModel,
                    onBack = { navController.popBackStack(AppRoute.Dashboard.route, inclusive = false) }
                )
            }
        }

        composable(AppRoute.Safety.route) {
            if (!currentSession.isLoggedIn) {
                LaunchedEffect(Unit) {
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(0)
                    }
                }
            } else {
                val safetyViewModel: SafetyViewModel = viewModel(factory = viewModelFactory)
                SafetyScreen(
                    viewModel = safetyViewModel,
                    onBack = { navController.popBackStack(AppRoute.Dashboard.route, inclusive = false) }
                )
            }
        }
    }

    LaunchedEffect(currentSession.isLoggedIn) {
        val targetRoute = if (currentSession.isLoggedIn) {
            AppRoute.Dashboard.route
        } else {
            AppRoute.Login.route
        }

        val currentRoute = navController.currentDestination?.route
        val isAllowedLoggedInRoute = currentRoute == AppRoute.Settings.route ||
            currentRoute == AppRoute.BusConfig.route ||
            currentRoute == AppRoute.LocationPermission.route ||
            currentRoute == AppRoute.StartTrip.route ||
            currentRoute == AppRoute.Diagnostics.route ||
            currentRoute == AppRoute.Safety.route
        if (currentRoute != targetRoute && !isAllowedLoggedInRoute) {
            navController.navigate(targetRoute) {
                popUpTo(0)
                launchSingleTop = true
            }
        }
    }
}

private sealed class AppRoute(val route: String) {
    data object Login : AppRoute("login")
    data object Dashboard : AppRoute("dashboard")
    data object Settings : AppRoute("settings")
    data object BusConfig : AppRoute("bus_config")
    data object LocationPermission : AppRoute("location_permission")
    data object StartTrip : AppRoute("start_trip")
    data object Diagnostics : AppRoute("diagnostics")
    data object Safety : AppRoute("safety")
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

private fun appViewModelFactory(
    settingsRepository: SettingsRepository,
    diagnosticsRepository: DiagnosticsRepository,
    sessionManager: SessionManager,
    authRepository: AuthRepository,
    busConfigRepository: BusConfigRepository,
    locationRepository: LocationRepository,
    locationBroadcastRepository: LocationBroadcastRepository,
    locationQueueRepository: LocationQueueRepository,
    syncRepository: SyncRepository,
    safetyRepository: SafetyRepository,
    safetySyncRepository: SafetySyncRepository,
    driverMessageRepository: DriverMessageRepository,
    tripRepository: TripRepository,
    locationServiceController: LocationServiceController,
    deviceUtils: DeviceUtils
): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return when {
                modelClass.isAssignableFrom(LoginViewModel::class.java) -> {
                    LoginViewModel(
                        loginUseCase = LoginUseCase(authRepository),
                        deviceUtils = deviceUtils
                    ) as T
                }

                modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                    DashboardViewModel(
                        context = deviceUtils.context,
                        settingsRepository = settingsRepository,
                        diagnosticsRepository = diagnosticsRepository,
                        sessionManager = sessionManager,
                        authRepository = authRepository,
                        busConfigRepository = busConfigRepository,
                        locationRepository = locationRepository,
                        locationBroadcastRepository = locationBroadcastRepository,
                        locationQueueRepository = locationQueueRepository,
                        syncRepository = syncRepository,
                        safetyRepository = safetyRepository,
                        driverMessageRepository = driverMessageRepository,
                        tripRepository = tripRepository,
                        locationServiceController = locationServiceController
                    ) as T
                }

                modelClass.isAssignableFrom(BusConfigViewModel::class.java) -> {
                    BusConfigViewModel(
                        busConfigRepository = busConfigRepository,
                        sessionManager = sessionManager
                    ) as T
                }

                modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                    SettingsViewModel(
                        settingsRepository = settingsRepository,
                        diagnosticsRepository = diagnosticsRepository
                    ) as T
                }

                modelClass.isAssignableFrom(LocationPermissionViewModel::class.java) -> {
                    LocationPermissionViewModel(deviceUtils.context) as T
                }

                modelClass.isAssignableFrom(StartTripViewModel::class.java) -> {
                    StartTripViewModel(
                        context = deviceUtils.context,
                        sessionManager = sessionManager,
                        locationRepository = locationRepository,
                        settingsRepository = settingsRepository,
                        tripRepository = tripRepository
                    ) as T
                }

                modelClass.isAssignableFrom(DiagnosticsViewModel::class.java) -> {
                    DiagnosticsViewModel(
                        context = deviceUtils.context,
                        diagnosticsRepository = diagnosticsRepository,
                        busConfigRepository = busConfigRepository,
                        locationBroadcastRepository = locationBroadcastRepository,
                        locationQueueRepository = locationQueueRepository,
                        deviceUtils = deviceUtils
                    ) as T
                }

                modelClass.isAssignableFrom(SafetyViewModel::class.java) -> {
                    SafetyViewModel(
                        context = deviceUtils.context,
                        sessionManager = sessionManager,
                        locationRepository = locationRepository,
                        tripRepository = tripRepository,
                        safetyRepository = safetyRepository,
                        safetySyncRepository = safetySyncRepository
                    ) as T
                }

                else -> error("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
