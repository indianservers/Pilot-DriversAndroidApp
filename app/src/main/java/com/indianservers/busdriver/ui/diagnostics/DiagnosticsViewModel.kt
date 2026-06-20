package com.indianservers.busdriver.ui.diagnostics

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.repository.BusConfigRepository
import com.indianservers.busdriver.data.repository.DiagnosticsRepository
import com.indianservers.busdriver.data.repository.LocationBroadcastRepository
import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.utils.DeviceUtils
import com.indianservers.busdriver.utils.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DiagnosticsViewModel(
    private val context: Context,
    private val diagnosticsRepository: DiagnosticsRepository,
    private val busConfigRepository: BusConfigRepository,
    private val locationBroadcastRepository: LocationBroadcastRepository,
    private val locationQueueRepository: LocationQueueRepository,
    private val deviceUtils: DeviceUtils
) : ViewModel() {
    private val _uiState = MutableStateFlow(DiagnosticsUiState())
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                diagnosticsRepository.diagnosticsFlow,
                locationBroadcastRepository.broadcastStateFlow,
                locationQueueRepository.observeSyncSummary()
            ) { diagnostics, broadcast, sync ->
                val busConfig = busConfigRepository.observeBusConfig("").first()
                DiagnosticsUiState(
                    diagnostics = diagnostics,
                    syncSummary = sync,
                    broadcastSummary = "Enabled=${broadcast.isBroadcastingEnabled}, status=${broadcast.status}, sequence=${broadcast.currentSequenceNo}",
                    currentTrackingConfigSummary = busConfig?.trackingConfig?.let {
                        "interval=${it.locationUpdateIntervalSeconds}s, distance=${it.minimumDistanceMeters}m, mode=${it.trackingMode}"
                    } ?: "Use Bus Configuration dashboard section for current effective config.",
                    appVersion = deviceUtils.getAppVersion(),
                    deviceModel = deviceUtils.getDeviceModel(),
                    deviceIdMasked = maskDeviceId(deviceUtils.getDeviceId()),
                    message = _uiState.value.message,
                    error = _uiState.value.error
                )
            }.collect { state -> _uiState.value = state }
        }
    }

    fun runHealthCheck() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, message = null, error = null) }
            when (val result = diagnosticsRepository.runHealthCheck()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isLoading = false, message = result.data.message ?: "Health check complete.", error = null)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, message = null, error = result.message)
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun testServerConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, message = null, error = null) }
            when (val result = diagnosticsRepository.testServerConnection()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        networkDiagnosticResult = result.data,
                        message = result.data.message,
                        error = null
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = result.message, message = null)
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun clearDiagnostics() {
        viewModelScope.launch {
            diagnosticsRepository.clearDiagnostics()
            _uiState.update { it.copy(message = "Diagnostics cleared.", error = null) }
        }
    }

    fun copyDiagnosticsSummary() {
        val diagnostics = _uiState.value.diagnostics
        val network = NetworkUtils.getNetworkStatus(context)
        _uiState.update {
            it.copy(
                message = buildString {
                    appendLine("API Diagnostics")
                    appendLine("Base URL: ${diagnostics?.baseUrl ?: "-"}")
                    appendLine("Status: ${diagnostics?.healthStatus ?: "-"}")
                    appendLine("Latency: ${diagnostics?.latencyMs ?: "-"} ms")
                    appendLine("HTTP: ${diagnostics?.lastHttpCode ?: "-"}")
                    appendLine("Network: ${network.type}")
                    appendLine("Device: ${it.deviceModel ?: "-"}")
                },
                error = null
            )
        }
    }

    fun refreshLocalDiagnostics() {
        _uiState.update {
            it.copy(message = "Local diagnostics refreshed.", error = null)
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(message = null, error = null) }
    }

    private fun maskDeviceId(value: String): String {
        if (value.length <= 8) return "****"
        return "${value.take(4)}****${value.takeLast(4)}"
    }
}
