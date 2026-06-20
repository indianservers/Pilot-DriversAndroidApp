package com.indianservers.busdriver.ui.dashboard

import com.indianservers.busdriver.app.AppConstants
import com.indianservers.busdriver.domain.model.BatteryStatus
import com.indianservers.busdriver.domain.model.BroadcastStatus
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.GpsStatus
import com.indianservers.busdriver.domain.model.LocationTrackingStatus
import com.indianservers.busdriver.domain.model.NetworkStatus

data class DashboardUiState(
    val isLoggedIn: Boolean = false,
    val driverName: String? = null,
    val driverMobile: String? = null,
    val schoolCode: String? = null,
    val assignedBusNumber: String? = null,
    val assignedRouteName: String? = null,
    val activeBaseUrl: String = AppConstants.DEFAULT_BASE_URL,
    val busConfigLoaded: Boolean = false,
    val capacity: Int? = null,
    val busType: String? = null,
    val helperName: String? = null,
    val helperMobile: String? = null,
    val emergencyContact: String? = null,
    val morningTripEnabled: Boolean? = null,
    val eveningTripEnabled: Boolean? = null,
    val locationUpdateIntervalSeconds: Int? = null,
    val minimumDistanceMeters: Int? = null,
    val stationaryUpdateIntervalSeconds: Int? = null,
    val heartbeatIntervalSeconds: Int? = null,
    val trackingMode: String? = null,
    val busConfigMessage: String? = null,
    val hasLocationPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val gpsStatus: GpsStatus? = null,
    val locationTrackingStatus: LocationTrackingStatus = LocationTrackingStatus.NOT_READY,
    val isLocalTrackingActive: Boolean = false,
    val lastKnownLocation: BusLocation? = null,
    val lastLocationValidationMessage: String? = null,
    val batteryStatus: BatteryStatus? = null,
    val networkStatus: NetworkStatus? = null,
    val phase4Notice: String = "Phase 5: Location is now sent to backend only when smart throttling allows. Trip lifecycle APIs will be added in Phase 6.",
    val isBroadcastingEnabled: Boolean = false,
    val broadcastStatus: BroadcastStatus = BroadcastStatus.IDLE,
    val lastBroadcastDecisionReason: String? = null,
    val lastSentAtMillis: Long? = null,
    val lastSentLatitude: Double? = null,
    val lastSentLongitude: Double? = null,
    val lastAckSequenceNo: Long? = null,
    val lastAckServerTime: String? = null,
    val currentSequenceNo: Long = 0L,
    val totalSentCount: Long = 0L,
    val totalFailedCount: Long = 0L,
    val lastBroadcastFailure: String? = null,
    val temporaryTripId: String? = null,
    val isLoggingOut: Boolean = false,
    val message: String? = null,
    val error: String? = null
)
