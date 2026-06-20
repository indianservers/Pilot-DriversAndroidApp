package com.indianservers.busdriver.data.repository

import android.content.Context
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.preferences.TrackingStatePreferences
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.LocationTrackingStatus
import com.indianservers.busdriver.domain.model.LocationValidationResult
import com.indianservers.busdriver.service.location.LocationServiceController
import com.indianservers.busdriver.service.location.LocationUpdateManager
import com.indianservers.busdriver.utils.LocationUtils
import com.indianservers.busdriver.utils.PermissionUtils
import kotlinx.coroutines.flow.Flow

class LocationRepository(
    private val context: Context,
    private val sessionManager: SessionManager,
    private val trackingStatePreferences: TrackingStatePreferences,
    private val locationServiceController: LocationServiceController
) {
    val isTrackingActiveFlow: Flow<Boolean> = trackingStatePreferences.isTrackingActiveFlow
    val lastKnownLocationFlow: Flow<BusLocation?> = trackingStatePreferences.lastKnownLocationFlow

    suspend fun startLocalTracking(): ApiResult<Unit> {
        val session = sessionManager.getCurrentSession()
        if (!session.isLoggedIn) return ApiResult.Error("Please login before starting tracking.")
        if (session.assignedBuses.firstOrNull() == null) {
            return ApiResult.Error("No bus assigned. Please contact school/admin.")
        }
        if (!PermissionUtils.hasRequiredLocationPermission(context)) {
            LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.PERMISSION_REQUIRED
            return ApiResult.Error("Location permission is required to start tracking.")
        }
        if (!PermissionUtils.hasNotificationPermission(context)) {
            return ApiResult.Error("Notification permission is required to show active tracking status.")
        }
        val gpsStatus = LocationUtils.getGpsStatus(context)
        if (!gpsStatus.isLocationEnabled) {
            LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.GPS_DISABLED
            return ApiResult.Error("Please enable device location/GPS before starting tracking.")
        }

        LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.STARTING
        locationServiceController.startService()
        trackingStatePreferences.markTrackingStarted(System.currentTimeMillis())
        LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.RUNNING
        return ApiResult.Success(Unit)
    }

    suspend fun stopLocalTracking(): ApiResult<Unit> {
        LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.STOPPING
        locationServiceController.stopService()
        trackingStatePreferences.markTrackingStopped(System.currentTimeMillis())
        LocationUpdateManager.trackingStatusFlow.value = LocationTrackingStatus.STOPPED
        return ApiResult.Success(Unit)
    }

    suspend fun handleNewRawLocation(location: BusLocation): LocationValidationResult {
        val result = LocationUtils.validateLocation(location)
        if (result is LocationValidationResult.Valid) {
            trackingStatePreferences.saveLastKnownLocation(location)
        }
        return result
    }
}
