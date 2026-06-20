package com.indianservers.busdriver.ui.busconfig

import com.indianservers.busdriver.domain.model.BusConfig

data class BusConfigUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val busConfig: BusConfig? = null,
    val editableBusConfig: BusConfig? = null,
    val error: String? = null,
    val message: String? = null,
    val isFromCache: Boolean = false,
    val hasUnsavedChanges: Boolean = false
)
