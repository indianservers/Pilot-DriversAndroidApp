package com.indianservers.busdriver.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indianservers.busdriver.R
import com.indianservers.busdriver.app.AppConstants
import com.indianservers.busdriver.domain.model.LocationTrackingStatus
import com.indianservers.busdriver.domain.model.TripStatus
import com.indianservers.busdriver.ui.components.IconLabel
import com.indianservers.busdriver.ui.trip.TripControls

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenSettings: () -> Unit,
    onOpenBusConfig: () -> Unit,
    onOpenLocationPermission: () -> Unit,
    onStartTrip: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSafety: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val assignedBusNumber = uiState.assignedBusNumber

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = AppConstants.APP_NAME,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = if (uiState.isLoggedIn) "Logged in" else "Not logged in",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = uiState.phase4Notice,
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Driver Profile",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine(label = "Name", value = uiState.driverName ?: "-")
                    DetailLine(label = "Mobile", value = uiState.driverMobile ?: "-")
                    DetailLine(label = "School Code", value = uiState.schoolCode ?: "-")
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Assigned Bus",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (assignedBusNumber.isNullOrBlank()) {
                        Text(
                            text = "No bus assigned to this driver yet. Please contact school/admin.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        DetailLine(label = "Bus Number", value = assignedBusNumber)
                        DetailLine(label = "Route", value = uiState.assignedRouteName ?: "-")
                        DetailLine(label = "Route ID", value = uiState.routeId ?: "-")
                        DetailLine(label = "Stops", value = uiState.routeStops ?: "-")
                        DetailLine(label = "Approx Time", value = uiState.routeApproximateTime ?: "-")
                    }
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Bus Configuration",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine(label = "Loaded", value = if (uiState.busConfigLoaded) "Yes" else "No")
                    DetailLine(label = "Capacity", value = uiState.capacity?.toString() ?: "-")
                    DetailLine(label = "Bus Type", value = uiState.busType ?: "-")
                    DetailLine(label = "Helper", value = uiState.helperName ?: "-")
                    DetailLine(label = "Helper Mobile", value = uiState.helperMobile ?: "-")
                    DetailLine(label = "Emergency Contact", value = uiState.emergencyContact ?: "-")
                    DetailLine(label = "Morning Trip", value = uiState.morningTripEnabled?.toString() ?: "-")
                    DetailLine(label = "Evening Trip", value = uiState.eveningTripEnabled?.toString() ?: "-")
                    uiState.busConfigMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Tracking Config",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine(label = "Location Interval", value = uiState.locationUpdateIntervalSeconds?.let { "$it seconds" } ?: "-")
                    DetailLine(label = "Minimum Distance", value = uiState.minimumDistanceMeters?.let { "$it meters" } ?: "-")
                    DetailLine(label = "Stationary Interval", value = uiState.stationaryUpdateIntervalSeconds?.let { "$it seconds" } ?: "-")
                    DetailLine(label = "Heartbeat Interval", value = uiState.heartbeatIntervalSeconds?.let { "$it seconds" } ?: "-")
                    DetailLine(label = "Mode", value = uiState.trackingMode ?: "-")
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Trip Management",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine("Status", uiState.tripStatus.name)
                    DetailLine("Server Trip ID", uiState.serverTripId ?: "-")
                    DetailLine("Trip Type", uiState.tripType?.name ?: "-")
                    DetailLine("Started", uiState.startedAt ?: "-")
                    DetailLine("Paused", uiState.pausedAt ?: "-")
                    DetailLine("Resumed", uiState.resumedAt ?: "-")
                    DetailLine("Stopped", uiState.stoppedAt ?: "-")
                    val activeTrip = uiState.activeTrip
                    DetailLine(
                        "Start Location",
                        if (activeTrip?.startLatitude != null && activeTrip.startLongitude != null) {
                            "${activeTrip.startLatitude}, ${activeTrip.startLongitude}"
                        } else {
                            "-"
                        }
                    )
                    DetailLine(
                        "End Location",
                        if (activeTrip?.endLatitude != null && activeTrip.endLongitude != null) {
                            "${activeTrip.endLatitude}, ${activeTrip.endLongitude}"
                        } else {
                            "-"
                        }
                    )
                    DetailLine(
                        "Total Distance",
                        activeTrip?.totalDistanceMeters?.let { "$it meters" } ?: "-"
                    )
                    uiState.tripMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, color = MaterialTheme.colorScheme.primary)
                    }
                    uiState.tripError?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    TripControls(
                        tripStatus = uiState.tripStatus,
                        isActionInProgress = uiState.isTripActionInProgress,
                        onStart = onStartTrip,
                        onPause = viewModel::pauseTrip,
                        onResume = viewModel::resumeTrip,
                        onStop = viewModel::stopTrip
                    )
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Active API Base URL",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.activeBaseUrl,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "API / Server Status",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine("Health", uiState.apiHealthStatus.name)
                    DetailLine("Last Checked", uiState.lastHealthCheckedAtMillis?.toString() ?: "-")
                    DetailLine("Latency", uiState.apiLatencyMs?.let { "$it ms" } ?: "-")
                    DetailLine("Message", uiState.apiHealthMessage ?: "-")
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onOpenDiagnostics,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconLabel(R.drawable.ic_health, "Diagnostics")
                        }
                        OutlinedButton(
                            onClick = viewModel::testServerConnection,
                            enabled = !uiState.isTestingServer,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconLabel(R.drawable.ic_sync, if (uiState.isTestingServer) "Testing..." else "Test Server")
                        }
                    }
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Local Location Tracking",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine("Location Permission", if (uiState.hasLocationPermission) "Granted" else "Required")
                    DetailLine("Notification Permission", if (uiState.hasNotificationPermission) "Granted" else "Required")
                    DetailLine("GPS", if (uiState.gpsStatus?.isLocationEnabled == true) "Enabled" else "Disabled")
                    DetailLine("GPS Provider", uiState.gpsStatus?.isGpsProviderEnabled?.toString() ?: "-")
                    DetailLine("Network Provider", uiState.gpsStatus?.isNetworkProviderEnabled?.toString() ?: "-")
                    DetailLine("Tracking Status", uiState.locationTrackingStatus.name)
                    DetailLine("Local Tracking Active", uiState.isLocalTrackingActive.toString())
                    uiState.lastLocationValidationMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (uiState.isLocalTrackingActive &&
                        uiState.locationTrackingStatus == LocationTrackingStatus.STOPPED
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tracking was active earlier. Tap Start Local Tracking to resume service.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Server Broadcasting",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine("Enabled", uiState.isBroadcastingEnabled.toString())
                    DetailLine("Status", uiState.broadcastStatus.name)
                    DetailLine("Last Decision", uiState.lastBroadcastDecisionReason ?: "-")
                    DetailLine("Last Sent At", uiState.lastSentAtMillis?.toString() ?: "-")
                    DetailLine("Last Sent Lat", uiState.lastSentLatitude?.toString() ?: "-")
                    DetailLine("Last Sent Lng", uiState.lastSentLongitude?.toString() ?: "-")
                    DetailLine("Ack Sequence", uiState.lastAckSequenceNo?.toString() ?: "-")
                    DetailLine("Ack Server Time", uiState.lastAckServerTime ?: "-")
                    DetailLine("Current Sequence", uiState.currentSequenceNo.toString())
                    DetailLine("Total Sent", uiState.totalSentCount.toString())
                    DetailLine("Total Failed", uiState.totalFailedCount.toString())
                    DetailLine("Last Failure", uiState.lastBroadcastFailure ?: "-")
                    DetailLine("Server Trip ID", uiState.activeServerTripId ?: uiState.serverTripId ?: "-")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Broadcasting sends only when a server-confirmed trip is RUNNING.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Offline Sync",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine("Pending Locations", uiState.pendingSyncCount.toString())
                    DetailLine("Syncing", uiState.syncingCount.toString())
                    DetailLine("Failed", uiState.failedSyncCount.toString())
                    DetailLine("Rejected", uiState.rejectedSyncCount.toString())
                    DetailLine("Last Sync", uiState.lastSyncAtMillis?.toString() ?: "-")
                    DetailLine("Last Sync Message", uiState.lastSyncMessage ?: "-")
                    if (uiState.networkStatus?.isConnected == false &&
                        (uiState.pendingSyncCount + uiState.failedSyncCount) > 0
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Network unavailable. Sync will retry when internet returns.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    uiState.syncMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, color = MaterialTheme.colorScheme.primary)
                    }
                    uiState.syncError?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = viewModel::syncPendingNow,
                            enabled = !uiState.isManualSyncRunning &&
                                (uiState.pendingSyncCount + uiState.failedSyncCount) > 0 &&
                                uiState.networkStatus?.isConnected == true,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconLabel(R.drawable.ic_sync, if (uiState.isManualSyncRunning) "Syncing..." else "Sync Pending")
                        }
                        OutlinedButton(
                            onClick = viewModel::cleanupSyncedRecords,
                            enabled = !uiState.isManualSyncRunning,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconLabel(R.drawable.ic_refresh, "Cleanup")
                        }
                    }
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Safety / Admin",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine("Last Safety Event", uiState.latestSafetyEventType?.name ?: "-")
                    DetailLine("Safety Status", uiState.latestSafetyEventStatus?.name ?: "-")
                    DetailLine("Safety Time", uiState.latestSafetyEventAtMillis?.toString() ?: "-")
                    DetailLine("Pending Safety", uiState.pendingSafetyCount.toString())
                    DetailLine("Failed Safety", uiState.failedSafetyCount.toString())
                    DetailLine("Admin Message", uiState.latestDriverMessageTitle ?: "-")
                    uiState.latestDriverMessageBody?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, style = MaterialTheme.typography.bodyMedium)
                    }
                    uiState.latestAdminControlNotice?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = it, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onOpenSafety,
                            modifier = Modifier.weight(1f)
                        ) { IconLabel(R.drawable.ic_emergency, "Emergency") }
                        OutlinedButton(
                            onClick = viewModel::fetchLatestDriverMessage,
                            enabled = !uiState.isFetchingDriverMessage,
                            modifier = Modifier.weight(1f)
                        ) { IconLabel(R.drawable.ic_admin_message, if (uiState.isFetchingDriverMessage) "Fetching..." else "Admin Message") }
                    }
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Last Known Location",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val location = uiState.lastKnownLocation
                    if (location == null) {
                        Text(text = "No valid location collected yet.")
                    } else {
                        DetailLine("Latitude", location.latitude.toString())
                        DetailLine("Longitude", location.longitude.toString())
                        DetailLine("Accuracy", location.accuracyMeters?.let { "$it m" } ?: "-")
                        DetailLine("Speed", location.speedMetersPerSecond?.let { "$it m/s" } ?: "-")
                        DetailLine("Bearing", location.bearingDegrees?.let { "$it deg" } ?: "-")
                        DetailLine("Recorded", location.recordedAtMillis.toString())
                    }
                }
            }
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Device Status",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailLine("Battery", uiState.batteryStatus?.batteryPercent?.let { "$it%" } ?: "-")
                    DetailLine("Charging", uiState.batteryStatus?.isCharging?.toString() ?: "-")
                    DetailLine("Network", if (uiState.networkStatus?.isConnected == true) "Connected" else "Not connected")
                    DetailLine("Network Type", uiState.networkStatus?.type ?: "-")
                }
            }
            uiState.error?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            uiState.message?.let { message ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onOpenBusConfig,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_bus, "Bus")
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_settings, "Settings")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenLocationPermission,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_location, "Permission")
                }
                OutlinedButton(
                    onClick = viewModel::openLocationSettings,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_settings, "GPS Settings")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = viewModel::startLocalTracking,
                    enabled = uiState.isLoggedIn &&
                        !assignedBusNumber.isNullOrBlank() &&
                        uiState.hasLocationPermission &&
                        uiState.hasNotificationPermission &&
                        uiState.gpsStatus?.isLocationEnabled == true &&
                        uiState.locationTrackingStatus != LocationTrackingStatus.RUNNING,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_start, "Start Tracking")
                }
                OutlinedButton(
                    onClick = viewModel::stopLocalTracking,
                    enabled = uiState.locationTrackingStatus == LocationTrackingStatus.RUNNING ||
                        uiState.isLocalTrackingActive,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_stop, "Stop Tracking")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = viewModel::enableServerBroadcasting,
                    enabled = uiState.isLoggedIn &&
                        !assignedBusNumber.isNullOrBlank() &&
                        uiState.isLocalTrackingActive &&
                        uiState.tripStatus == TripStatus.RUNNING &&
                        !uiState.serverTripId.isNullOrBlank() &&
                        uiState.networkStatus?.isConnected == true &&
                        !uiState.isBroadcastingEnabled,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_location, "Go Live")
                }
                OutlinedButton(
                    onClick = viewModel::disableServerBroadcasting,
                    enabled = uiState.isBroadcastingEnabled,
                    modifier = Modifier.weight(1f)
                ) {
                    IconLabel(R.drawable.ic_stop, "Stop Live")
                }
            }
            OutlinedButton(
                onClick = viewModel::sendLocationNow,
                enabled = uiState.isLoggedIn &&
                    !assignedBusNumber.isNullOrBlank() &&
                    uiState.tripStatus == TripStatus.RUNNING &&
                    !uiState.serverTripId.isNullOrBlank() &&
                    uiState.lastKnownLocation != null &&
                    uiState.networkStatus?.isConnected == true,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconLabel(R.drawable.ic_location, "Send Location Now")
            }
            Button(
                onClick = viewModel::logout,
                enabled = !uiState.isLoggingOut,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isLoggingOut) {
                    CircularProgressIndicator()
                } else {
                    IconLabel(R.drawable.ic_logout, "Logout")
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodyMedium
    )
}
