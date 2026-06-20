package com.indianservers.busdriver.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.busdriver.BuildConfig
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.repository.DiagnosticsRepository
import com.indianservers.busdriver.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val diagnosticsRepository: DiagnosticsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.baseUrlFlow.collect { baseUrl ->
                _uiState.update { state ->
                    state.copy(
                        currentBaseUrl = baseUrl,
                        editableBaseUrl = state.editableBaseUrl.ifBlank { baseUrl }
                    )
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.routeProfileFlow.collect { profile ->
                _uiState.update { state ->
                    state.copy(
                        routeId = state.routeId.ifBlank { profile.routeId.orEmpty() },
                        routeName = state.routeName.ifBlank { profile.routeName.orEmpty() },
                        routeStops = state.routeStops.ifBlank { profile.stops.orEmpty() },
                        routeApproximateTime = state.routeApproximateTime.ifBlank { profile.approximateTime.orEmpty() }
                    )
                }
            }
        }
        viewModelScope.launch {
            diagnosticsRepository.diagnosticsFlow.collect { diagnostics ->
                _uiState.update {
                    it.copy(
                        apiHealthStatus = diagnostics.healthStatus,
                        lastHealthCheckedAtMillis = diagnostics.lastCheckedAtMillis,
                        healthMessage = diagnostics.message,
                        latencyMs = diagnostics.latencyMs,
                        apiVersion = diagnostics.apiVersion,
                        serverEnvironment = diagnostics.environment,
                        rateLimitRemaining = diagnostics.rateLimitInfo?.remaining,
                        diagnosticsError = diagnostics.lastError?.message
                    )
                }
            }
        }
    }

    fun onUrlChanged(value: String) {
        _uiState.update {
            it.copy(
                editableBaseUrl = value,
                message = null,
                error = null
            )
        }
    }

    fun onRouteIdChanged(value: String) {
        _uiState.update { it.copy(routeId = value, message = null, error = null) }
    }

    fun onRouteNameChanged(value: String) {
        _uiState.update { it.copy(routeName = value, message = null, error = null) }
    }

    fun onRouteStopsChanged(value: String) {
        _uiState.update { it.copy(routeStops = value, message = null, error = null) }
    }

    fun onRouteApproximateTimeChanged(value: String) {
        _uiState.update { it.copy(routeApproximateTime = value, message = null, error = null) }
    }

    fun saveBaseUrl() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, message = null, error = null) }

            val result = settingsRepository.updateBaseUrl(_uiState.value.editableBaseUrl)
            result.fold(
                onSuccess = { savedUrl ->
                    val securityWarning = if (!BuildConfig.DEBUG && savedUrl.startsWith("http://")) {
                        " HTTP is not secure. Use HTTPS for production."
                    } else {
                        ""
                    }
                    _uiState.update {
                        it.copy(
                            currentBaseUrl = savedUrl,
                            editableBaseUrl = savedUrl,
                            isSaving = false,
                            message = "Server URL saved. Use Test Server Connection to verify.$securityWarning",
                            error = null
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            message = null,
                            error = throwable.message ?: "Unable to save API base URL."
                        )
                    }
                }
            )
        }
    }

    fun resetBaseUrl() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, message = null, error = null) }

            val result = settingsRepository.resetBaseUrl()
            result.fold(
                onSuccess = { defaultUrl ->
                    _uiState.update {
                        it.copy(
                            currentBaseUrl = defaultUrl,
                            editableBaseUrl = defaultUrl,
                            isSaving = false,
                            message = "API base URL reset to default.",
                            error = null
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            message = null,
                            error = throwable.message ?: "Unable to reset API base URL."
                        )
                    }
                }
            )
            diagnosticsRepository.clearDiagnostics()
        }
    }

    fun saveRouteProfile() {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(isSavingRoute = true, message = null, error = null) }
            val result = settingsRepository.saveRouteProfile(
                routeId = state.routeId,
                routeName = state.routeName,
                stops = state.routeStops,
                approximateTime = state.routeApproximateTime
            )
            result.fold(
                onSuccess = { profile ->
                    _uiState.update {
                        it.copy(
                            isSavingRoute = false,
                            routeId = profile.routeId.orEmpty(),
                            routeName = profile.routeName.orEmpty(),
                            routeStops = profile.stops.orEmpty(),
                            routeApproximateTime = profile.approximateTime.orEmpty(),
                            message = "Route details saved. They will be reused every trip until updated.",
                            error = null
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isSavingRoute = false,
                            message = null,
                            error = throwable.message ?: "Unable to save route details."
                        )
                    }
                }
            )
        }
    }

    fun clearRouteProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingRoute = true, message = null, error = null) }
            settingsRepository.clearRouteProfile()
            _uiState.update {
                it.copy(
                    isSavingRoute = false,
                    routeId = "",
                    routeName = "",
                    routeStops = "",
                    routeApproximateTime = "",
                    message = "Route details cleared.",
                    error = null
                )
            }
        }
    }

    fun testServerConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingConnection = true, diagnosticsError = null, message = null, error = null) }
            when (val result = diagnosticsRepository.runHealthCheck()) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            message = result.data.message ?: "Server connection verified.",
                            diagnosticsError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            diagnosticsError = result.message,
                            message = null
                        )
                    }
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun clearDiagnosticsMessage() {
        _uiState.update { it.copy(diagnosticsError = null) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, error = null) }
    }
}
