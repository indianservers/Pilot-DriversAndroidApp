package com.indianservers.busdriver.ui.settings

import com.indianservers.busdriver.app.AppConstants
import com.indianservers.busdriver.domain.model.ApiHealthStatus

data class SettingsUiState(
    val currentBaseUrl: String = AppConstants.DEFAULT_BASE_URL,
    val editableBaseUrl: String = "",
    val routeId: String = "",
    val routeName: String = "",
    val routeStops: String = "",
    val routeApproximateTime: String = "",
    val isSaving: Boolean = false,
    val isSavingRoute: Boolean = false,
    val isTestingConnection: Boolean = false,
    val apiHealthStatus: ApiHealthStatus = ApiHealthStatus.UNKNOWN,
    val lastHealthCheckedAtMillis: Long? = null,
    val healthMessage: String? = null,
    val latencyMs: Long? = null,
    val apiVersion: String? = null,
    val serverEnvironment: String? = null,
    val rateLimitRemaining: Int? = null,
    val diagnosticsError: String? = null,
    val message: String? = null,
    val error: String? = null
)
