package com.indianservers.busdriver.ui.permissions

import android.content.Context
import androidx.lifecycle.ViewModel
import com.indianservers.busdriver.utils.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class LocationPermissionViewModel(
    private val context: Context
) : ViewModel() {
    private val _uiState = MutableStateFlow(LocationPermissionUiState())
    val uiState: StateFlow<LocationPermissionUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionState()
    }

    fun refreshPermissionState() {
        _uiState.update {
            it.copy(
                hasLocationPermission = PermissionUtils.hasRequiredLocationPermission(context),
                hasNotificationPermission = PermissionUtils.hasNotificationPermission(context)
            )
        }
    }

    fun onPermissionResult() {
        refreshPermissionState()
        _uiState.update {
            if (it.hasLocationPermission && it.hasNotificationPermission) {
                it.copy(message = "Required permissions granted.", error = null)
            } else {
                it.copy(message = null, error = "Permission denied. Tracking cannot start until permissions are granted.")
            }
        }
    }
}
