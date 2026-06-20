package com.indianservers.busdriver.ui.safety

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.repository.LocationRepository
import com.indianservers.busdriver.data.repository.SafetyRepository
import com.indianservers.busdriver.data.repository.SafetySyncRepository
import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.domain.model.SafetyEventPriority
import com.indianservers.busdriver.domain.model.SafetyEventType
import com.indianservers.busdriver.utils.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SafetyViewModel(
    private val context: Context,
    private val sessionManager: SessionManager,
    private val locationRepository: LocationRepository,
    private val tripRepository: TripRepository,
    private val safetyRepository: SafetyRepository,
    private val safetySyncRepository: SafetySyncRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SafetyUiState())
    val uiState: StateFlow<SafetyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                safetyRepository.observeLatestSafetyEvent(),
                safetyRepository.observeSafetySyncSummary(),
                locationRepository.lastKnownLocationFlow,
                sessionManager.sessionFlow
            ) { latest, summary, location, session ->
                val bus = session.assignedBuses.firstOrNull()
                val trip = bus?.let { tripRepository.getActiveTrip(it.busId) }
                _uiState.value.copy(
                    lastKnownLocationText = location?.let { "${it.latitude}, ${it.longitude}" } ?: "Location not available. Alert will be sent without coordinates.",
                    tripStatusText = trip?.status?.name ?: "No active trip",
                    serverTripId = trip?.serverTripId,
                    networkConnected = NetworkUtils.isNetworkAvailable(context),
                    latestSafetyEvent = latest,
                    pendingSafetyCount = summary.pendingCount,
                    failedSafetyCount = summary.failedCount
                )
            }.collect { state -> _uiState.value = state }
        }
    }

    fun selectEventType(type: SafetyEventType) {
        val priority = when (type) {
            SafetyEventType.ACCIDENT, SafetyEventType.MEDICAL -> SafetyEventPriority.CRITICAL
            SafetyEventType.BREAKDOWN, SafetyEventType.ROUTE_BLOCKED -> SafetyEventPriority.HIGH
            else -> SafetyEventPriority.NORMAL
        }
        _uiState.update { it.copy(selectedEventType = type, selectedPriority = priority, successMessage = null, errorMessage = null) }
    }

    fun onMessageChanged(value: String) {
        _uiState.update { it.copy(message = value.take(500), successMessage = null, errorMessage = null) }
    }

    fun sendEmergency() {
        val type = _uiState.value.selectedEventType
        if (type == null) {
            _uiState.update { it.copy(errorMessage = "Select emergency type.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, successMessage = null, errorMessage = null) }
            when (val result = safetyRepository.sendEmergencyAlert(type, _uiState.value.selectedPriority, _uiState.value.message)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isSending = false, successMessage = result.data.lastErrorMessage ?: "Safety event sent.", errorMessage = null)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSending = false, errorMessage = result.message) }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun sendStatusUpdate() {
        val type = _uiState.value.selectedEventType
        if (type == null) {
            _uiState.update { it.copy(errorMessage = "Select status type.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, successMessage = null, errorMessage = null) }
            when (val result = safetyRepository.sendBusStatusUpdate(type, _uiState.value.message)) {
                is ApiResult.Success -> _uiState.update { it.copy(isSending = false, successMessage = "Status update sent.", errorMessage = null) }
                is ApiResult.Error -> _uiState.update { it.copy(isSending = false, errorMessage = result.message) }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun syncPendingSafetyEvents() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, successMessage = null, errorMessage = null) }
            when (val result = safetySyncRepository.syncPendingSafetyEvents()) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, successMessage = result.data.lastEventMessage ?: "Safety sync complete.") }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun refreshContext() {
        _uiState.update { it.copy(networkConnected = NetworkUtils.isNetworkAvailable(context)) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }
}
