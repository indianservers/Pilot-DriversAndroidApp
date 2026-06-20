package com.indianservers.busdriver.ui.trip

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.repository.LocationRepository
import com.indianservers.busdriver.data.repository.SettingsRepository
import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.domain.model.TripType
import com.indianservers.busdriver.utils.LocationUtils
import com.indianservers.busdriver.utils.PermissionUtils
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StartTripViewModel(
    private val context: Context,
    private val sessionManager: SessionManager,
    private val locationRepository: LocationRepository,
    private val settingsRepository: SettingsRepository,
    private val tripRepository: TripRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(StartTripUiState())
    val uiState: StateFlow<StartTripUiState> = _uiState.asStateFlow()

    init {
        refreshReadiness()
    }

    fun onTripTypeChanged(type: TripType) {
        _uiState.update { it.copy(tripType = type, error = null, message = null) }
    }

    fun refreshReadiness() {
        viewModelScope.launch {
            val session = sessionManager.getCurrentSession()
            val bus = session.assignedBuses.firstOrNull()
            val routeProfile = settingsRepository.routeProfileFlow.first()
            _uiState.update {
                it.copy(
                    driverName = session.driver?.name,
                    busNumber = bus?.busNumber,
                    routeName = routeProfile.routeName ?: bus?.routeName,
                    routeId = routeProfile.routeId ?: bus?.routeId,
                    routeStops = routeProfile.stops,
                    routeApproximateTime = routeProfile.approximateTime,
                    lastKnownLocation = locationRepository.lastKnownLocationFlow.first(),
                    hasPermission = PermissionUtils.hasRequiredLocationPermission(context),
                    gpsEnabled = LocationUtils.getGpsStatus(context).isLocationEnabled
                )
            }
        }
    }

    fun startTrip() {
        viewModelScope.launch {
            val state = _uiState.value
            val session = sessionManager.getCurrentSession()
            val bus = session.assignedBuses.firstOrNull()
            val activeTrip = bus?.let { tripRepository.getActiveTrip(it.busId) }
            val readiness = ValidationUtils.validateStartTripReadiness(
                isLoggedIn = session.isLoggedIn,
                hasAssignedBus = bus != null,
                hasLocationPermission = state.hasPermission,
                gpsEnabled = state.gpsEnabled,
                hasActiveTrip = activeTrip != null
            )
            readiness.getOrElse { throwable ->
                _uiState.update { it.copy(error = throwable.message, message = null) }
                return@launch
            }

            _uiState.update { it.copy(isStarting = true, error = null, message = null) }
            when (val result = tripRepository.startTrip(state.tripType, state.lastKnownLocation)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isStarting = false,
                            message = result.data.message ?: "Trip started.",
                            error = null,
                            startedSuccessfully = true
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isStarting = false, error = result.message, message = null)
                    }
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, message = null) }
    }
}
