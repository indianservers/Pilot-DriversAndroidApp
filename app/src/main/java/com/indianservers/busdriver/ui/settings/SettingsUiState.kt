package com.indianservers.busdriver.ui.settings

import com.indianservers.busdriver.app.AppConstants

data class SettingsUiState(
    val currentBaseUrl: String = AppConstants.DEFAULT_BASE_URL,
    val editableBaseUrl: String = "",
    val isSaving: Boolean = false,
    val message: String? = null,
    val error: String? = null
)
