package com.indianservers.busdriver.ui.diagnostics

import com.indianservers.busdriver.domain.model.ApiDiagnostics
import com.indianservers.busdriver.domain.model.NetworkDiagnosticResult
import com.indianservers.busdriver.domain.model.SyncSummary

data class DiagnosticsUiState(
    val isLoading: Boolean = false,
    val diagnostics: ApiDiagnostics? = null,
    val networkDiagnosticResult: NetworkDiagnosticResult? = null,
    val currentTrackingConfigSummary: String? = null,
    val broadcastSummary: String? = null,
    val syncSummary: SyncSummary? = null,
    val appVersion: String? = null,
    val deviceModel: String? = null,
    val deviceIdMasked: String? = null,
    val message: String? = null,
    val error: String? = null
)
