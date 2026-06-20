package com.indianservers.busdriver.ui.permissions

data class LocationPermissionUiState(
    val hasLocationPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val message: String? = null,
    val error: String? = null
)
