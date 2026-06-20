package com.indianservers.busdriver.ui.safety

import com.indianservers.busdriver.domain.model.SafetyEvent
import com.indianservers.busdriver.domain.model.SafetyEventPriority
import com.indianservers.busdriver.domain.model.SafetyEventType

data class SafetyUiState(
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val selectedEventType: SafetyEventType? = null,
    val selectedPriority: SafetyEventPriority = SafetyEventPriority.HIGH,
    val message: String = "",
    val lastKnownLocationText: String? = null,
    val tripStatusText: String? = null,
    val serverTripId: String? = null,
    val networkConnected: Boolean = false,
    val latestSafetyEvent: SafetyEvent? = null,
    val pendingSafetyCount: Int = 0,
    val failedSafetyCount: Int = 0,
    val successMessage: String? = null,
    val errorMessage: String? = null
)
