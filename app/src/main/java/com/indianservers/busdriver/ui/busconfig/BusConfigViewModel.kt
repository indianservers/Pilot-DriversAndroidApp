package com.indianservers.busdriver.ui.busconfig

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.repository.BusConfigRepository
import com.indianservers.busdriver.domain.model.BusConfig
import com.indianservers.busdriver.domain.model.BusType
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.domain.model.TrackingMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BusConfigViewModel(
    private val busConfigRepository: BusConfigRepository,
    private val sessionManager: SessionManager
) : ViewModel() {
    private val _uiState = MutableStateFlow(BusConfigUiState())
    val uiState: StateFlow<BusConfigUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    fun loadBusConfig() {
        viewModelScope.launch {
            val session = sessionManager.getCurrentSession()
            val busId = session.assignedBuses.firstOrNull()?.busId
            if (!session.isLoggedIn) {
                _uiState.update { it.copy(error = "Please login again.") }
                return@launch
            }
            if (busId == null) {
                _uiState.update {
                    it.copy(error = "No bus assigned to this driver. Please contact school/admin.")
                }
                return@launch
            }

            observeJob?.cancel()
            observeJob = viewModelScope.launch {
                busConfigRepository.observeBusConfig(busId).collect { config ->
                    if (config != null && !_uiState.value.hasUnsavedChanges) {
                        _uiState.update {
                            it.copy(
                                busConfig = config,
                                editableBusConfig = config,
                                error = null
                            )
                        }
                    }
                }
            }

            refreshFromServer()
        }
    }

    fun refreshFromServer() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, message = null) }
            when (val result = busConfigRepository.refreshBusConfig()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            busConfig = result.data,
                            editableBusConfig = result.data,
                            message = "Bus configuration loaded.",
                            error = null,
                            isFromCache = false,
                            hasUnsavedChanges = false
                        )
                    }
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = result.message,
                            message = null
                        )
                    }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun onBusNumberChanged(value: String) = updateEditable { it.copy(busNumber = value) }

    fun onCapacityChanged(value: String) = updateEditable {
        it.copy(capacity = value.toIntOrNull())
    }

    fun onBusTypeChanged(value: BusType) = updateEditable { it.copy(busType = value) }

    fun onDriverMobileChanged(value: String) = updateEditable { it.copy(driverMobile = value.ifBlank { null }) }

    fun onHelperNameChanged(value: String) = updateEditable { it.copy(helperName = value.ifBlank { null }) }

    fun onHelperMobileChanged(value: String) = updateEditable { it.copy(helperMobile = value.ifBlank { null }) }

    fun onEmergencyContactChanged(value: String) = updateEditable {
        it.copy(emergencyContact = value.ifBlank { null })
    }

    fun onMorningTripEnabledChanged(value: Boolean) = updateEditable { it.copy(morningTripEnabled = value) }

    fun onEveningTripEnabledChanged(value: Boolean) = updateEditable { it.copy(eveningTripEnabled = value) }

    fun onLocationIntervalChanged(value: String) = updateTracking {
        it.copy(locationUpdateIntervalSeconds = value.toIntOrNull() ?: it.locationUpdateIntervalSeconds)
    }

    fun onMinimumDistanceChanged(value: String) = updateTracking {
        it.copy(minimumDistanceMeters = value.toIntOrNull() ?: it.minimumDistanceMeters)
    }

    fun onStationaryIntervalChanged(value: String) = updateTracking {
        it.copy(stationaryUpdateIntervalSeconds = value.toIntOrNull() ?: it.stationaryUpdateIntervalSeconds)
    }

    fun onHeartbeatIntervalChanged(value: String) = updateTracking {
        it.copy(heartbeatIntervalSeconds = value.toIntOrNull() ?: it.heartbeatIntervalSeconds)
    }

    fun onTrackingModeChanged(value: TrackingMode) = updateTracking { it.copy(trackingMode = value) }

    fun saveConfig() {
        val editable = _uiState.value.editableBusConfig ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null, message = null) }
            when (val result = busConfigRepository.updateBusConfig(editable)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            busConfig = result.data,
                            editableBusConfig = result.data,
                            message = "Bus configuration saved.",
                            error = null,
                            hasUnsavedChanges = false,
                            isFromCache = false
                        )
                    }
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isSaving = false, error = result.message, message = null)
                    }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun resetChanges() {
        _uiState.update {
            it.copy(
                editableBusConfig = it.busConfig,
                hasUnsavedChanges = false,
                message = "Changes reset.",
                error = null
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(message = null, error = null) }
    }

    private fun updateEditable(transform: (BusConfig) -> BusConfig) {
        _uiState.update { state ->
            val updated = state.editableBusConfig?.let(transform)
            state.copy(
                editableBusConfig = updated,
                hasUnsavedChanges = updated != null && updated != state.busConfig,
                message = null,
                error = null
            )
        }
    }

    private fun updateTracking(transform: (TrackingConfig) -> TrackingConfig) {
        updateEditable { config ->
            config.copy(trackingConfig = transform(config.trackingConfig))
        }
    }
}
