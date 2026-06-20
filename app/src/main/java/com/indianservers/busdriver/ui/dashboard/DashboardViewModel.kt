package com.indianservers.busdriver.ui.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.indianservers.busdriver.app.AppConstants
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.repository.AuthRepository
import com.indianservers.busdriver.data.repository.BusConfigRepository
import com.indianservers.busdriver.data.repository.DiagnosticsRepository
import com.indianservers.busdriver.data.repository.DriverMessageRepository
import com.indianservers.busdriver.data.repository.LocationRepository
import com.indianservers.busdriver.data.repository.LocationBroadcastRepository
import com.indianservers.busdriver.data.repository.LocationQueueRepository
import com.indianservers.busdriver.data.repository.SettingsRepository
import com.indianservers.busdriver.data.repository.SyncRepository
import com.indianservers.busdriver.data.repository.SafetyRepository
import com.indianservers.busdriver.data.repository.TripRepository
import com.indianservers.busdriver.domain.model.LocationTrackingStatus
import com.indianservers.busdriver.domain.model.LocationValidationResult
import com.indianservers.busdriver.domain.model.SyncSummary
import com.indianservers.busdriver.domain.model.TripStatus
import com.indianservers.busdriver.service.location.LocationServiceController
import com.indianservers.busdriver.service.location.LocationUpdateManager
import com.indianservers.busdriver.utils.BatteryUtils
import com.indianservers.busdriver.utils.LocationUtils
import com.indianservers.busdriver.utils.NetworkUtils
import com.indianservers.busdriver.utils.PermissionUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val context: Context,
    settingsRepository: SettingsRepository,
    private val diagnosticsRepository: DiagnosticsRepository,
    private val sessionManager: SessionManager,
    private val authRepository: AuthRepository,
    private val busConfigRepository: BusConfigRepository,
    private val locationRepository: LocationRepository,
    private val locationBroadcastRepository: LocationBroadcastRepository,
    private val locationQueueRepository: LocationQueueRepository,
    private val syncRepository: SyncRepository,
    private val safetyRepository: SafetyRepository,
    private val driverMessageRepository: DriverMessageRepository,
    private val tripRepository: TripRepository,
    private val locationServiceController: LocationServiceController
) : ViewModel() {
    private val logoutState = MutableStateFlow(LogoutState())
    private val busConfigState = MutableStateFlow(BusConfigState())
    private val locationUiState = MutableStateFlow(LocationUiState())
    private val tripUiState = MutableStateFlow(TripUiState())
    private val syncUiState = MutableStateFlow(SyncUiState())
    private val diagnosticsUiState = MutableStateFlow(DiagnosticsUiState())
    private val driverMessageUiState = MutableStateFlow(DriverMessageUiState())
    private val refreshedBusIds = mutableSetOf<String>()

    private val observedBusConfig = sessionManager.sessionFlow.flatMapLatest { session ->
        val busId = session.assignedBuses.firstOrNull()?.busId
        if (session.isLoggedIn && busId != null) {
            busConfigRepository.observeBusConfig(busId)
        } else {
            flowOf(null)
        }
    }

    private val observedActiveTrip = sessionManager.sessionFlow.flatMapLatest { session ->
        val busId = session.assignedBuses.firstOrNull()?.busId
        if (session.isLoggedIn && busId != null) {
            tripRepository.observeActiveTrip(busId)
        } else {
            flowOf(null)
        }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        sessionManager.sessionFlow,
        settingsRepository.baseUrlFlow,
        settingsRepository.routeProfileFlow,
        observedBusConfig,
        locationRepository.isTrackingActiveFlow,
        locationRepository.lastKnownLocationFlow,
        LocationUpdateManager.trackingStatusFlow,
        locationBroadcastRepository.broadcastStateFlow,
        observedActiveTrip,
        locationQueueRepository.observeSyncSummary(),
        diagnosticsRepository.diagnosticsFlow,
        safetyRepository.observeSafetySyncSummary(),
        driverMessageRepository.observeLatestMessage(),
        locationUiState.asStateFlow(),
        logoutState.asStateFlow(),
        tripUiState.asStateFlow(),
        syncUiState.asStateFlow(),
        diagnosticsUiState.asStateFlow(),
        driverMessageUiState.asStateFlow(),
        busConfigState.asStateFlow()
    ) { values ->
        val session = values[0] as com.indianservers.busdriver.domain.model.DriverSession
        val baseUrl = values[1] as String
        val routeProfile = values[2] as com.indianservers.busdriver.domain.model.RouteProfile
        val busConfig = values[3] as com.indianservers.busdriver.domain.model.BusConfig?
        val isTrackingActive = values[4] as Boolean
        val lastKnownLocation = values[5] as com.indianservers.busdriver.domain.model.BusLocation?
        val serviceStatus = values[6] as LocationTrackingStatus
        val broadcastState = values[7] as com.indianservers.busdriver.domain.model.BroadcastState
        val activeTrip = values[8] as com.indianservers.busdriver.domain.model.Trip?
        val syncSummary = values[9] as SyncSummary
        val diagnostics = values[10] as com.indianservers.busdriver.domain.model.ApiDiagnostics
        val safetySummary = values[11] as com.indianservers.busdriver.domain.model.SafetySyncSummary
        val driverMessage = values[12] as com.indianservers.busdriver.domain.model.DriverMessage?
        val locationState = values[13] as LocationUiState
        val logout = values[14] as LogoutState
        val tripState = values[15] as TripUiState
        val syncState = values[16] as SyncUiState
        val diagnosticsState = values[17] as DiagnosticsUiState
        val driverState = values[18] as DriverMessageUiState
        val configState = values[19] as BusConfigState
        val assignedBus = session.assignedBuses.firstOrNull()
        val trackingConfig = busConfig?.trackingConfig
        val computedTrackingStatus = when {
            !session.isLoggedIn -> LocationTrackingStatus.NOT_READY
            assignedBus == null -> LocationTrackingStatus.NOT_READY
            !locationState.hasLocationPermission -> LocationTrackingStatus.PERMISSION_REQUIRED
            locationState.gpsStatus?.isLocationEnabled == false -> LocationTrackingStatus.GPS_DISABLED
            isTrackingActive && serviceStatus == LocationTrackingStatus.STOPPED -> LocationTrackingStatus.STOPPED
            isTrackingActive -> serviceStatus
            else -> LocationTrackingStatus.READY
        }
        DashboardUiState(
            isLoggedIn = session.isLoggedIn,
            driverName = session.driver?.name,
            driverMobile = session.driver?.mobile,
            schoolCode = session.schoolCode,
            assignedBusNumber = assignedBus?.busNumber,
            assignedRouteName = routeProfile.routeName ?: assignedBus?.routeName,
            routeId = routeProfile.routeId ?: assignedBus?.routeId,
            routeStops = routeProfile.stops,
            routeApproximateTime = routeProfile.approximateTime,
            activeBaseUrl = baseUrl,
            busConfigLoaded = busConfig != null,
            capacity = busConfig?.capacity,
            busType = busConfig?.busType?.name,
            helperName = busConfig?.helperName,
            helperMobile = busConfig?.helperMobile,
            emergencyContact = busConfig?.emergencyContact,
            morningTripEnabled = busConfig?.morningTripEnabled,
            eveningTripEnabled = busConfig?.eveningTripEnabled,
            locationUpdateIntervalSeconds = trackingConfig?.locationUpdateIntervalSeconds,
            minimumDistanceMeters = trackingConfig?.minimumDistanceMeters,
            stationaryUpdateIntervalSeconds = trackingConfig?.stationaryUpdateIntervalSeconds,
            heartbeatIntervalSeconds = trackingConfig?.heartbeatIntervalSeconds,
            trackingMode = trackingConfig?.trackingMode?.name,
            busConfigMessage = configState.message,
            hasLocationPermission = locationState.hasLocationPermission,
            hasNotificationPermission = locationState.hasNotificationPermission,
            gpsStatus = locationState.gpsStatus,
            locationTrackingStatus = computedTrackingStatus,
            isLocalTrackingActive = isTrackingActive,
            lastKnownLocation = lastKnownLocation,
            lastLocationValidationMessage = locationState.validationMessage,
            batteryStatus = locationState.batteryStatus,
            networkStatus = locationState.networkStatus,
            isBroadcastingEnabled = broadcastState.isBroadcastingEnabled,
            broadcastStatus = broadcastState.status,
            lastBroadcastDecisionReason = broadcastState.lastDecisionReason,
            lastSentAtMillis = broadcastState.lastSentAtMillis,
            lastSentLatitude = broadcastState.lastSentLocation?.latitude,
            lastSentLongitude = broadcastState.lastSentLocation?.longitude,
            lastAckSequenceNo = broadcastState.lastAck?.acceptedSequenceNo,
            lastAckServerTime = broadcastState.lastAck?.serverTime,
            currentSequenceNo = broadcastState.currentSequenceNo,
            totalSentCount = broadcastState.totalSentCount,
            totalFailedCount = broadcastState.totalFailedCount,
            lastBroadcastFailure = broadcastState.lastFailureMessage,
            activeServerTripId = broadcastState.activeServerTripId,
            activeTrip = activeTrip,
            tripStatus = activeTrip?.status ?: TripStatus.NOT_STARTED,
            serverTripId = activeTrip?.serverTripId,
            tripType = activeTrip?.tripType,
            startedAt = activeTrip?.startedAt,
            pausedAt = activeTrip?.pausedAt,
            resumedAt = activeTrip?.resumedAt,
            stoppedAt = activeTrip?.stoppedAt,
            isTripActionInProgress = tripState.isActionInProgress,
            tripMessage = tripState.message,
            tripError = tripState.error,
            pendingSyncCount = syncSummary.pendingCount,
            failedSyncCount = syncSummary.failedCount,
            syncingCount = syncSummary.syncingCount,
            rejectedSyncCount = syncSummary.rejectedCount,
            lastSyncAtMillis = syncSummary.lastSyncAtMillis,
            lastSyncMessage = syncSummary.lastSyncMessage,
            isManualSyncRunning = syncState.isManualSyncRunning,
            syncMessage = syncState.message,
            syncError = syncState.error,
            apiHealthStatus = diagnostics.healthStatus,
            apiLatencyMs = diagnostics.latencyMs,
            apiHealthMessage = diagnostics.message,
            lastHealthCheckedAtMillis = diagnostics.lastCheckedAtMillis,
            isTestingServer = diagnosticsState.isTestingServer,
            latestSafetyEventType = safetySummary.lastEventType,
            latestSafetyEventStatus = safetySummary.lastEventStatus,
            latestSafetyEventMessage = safetySummary.lastEventMessage,
            latestSafetyEventAtMillis = safetySummary.lastEventAtMillis,
            pendingSafetyCount = safetySummary.pendingCount,
            failedSafetyCount = safetySummary.failedCount,
            latestDriverMessageTitle = driverMessage?.title,
            latestDriverMessageBody = driverMessage?.message,
            latestDriverMessagePriority = driverMessage?.priority,
            latestAdminControlNotice = driverState.notice,
            isFetchingDriverMessage = driverState.isFetching,
            isLoggingOut = logout.isLoggingOut,
            message = logout.message,
            error = logout.error ?: configState.error ?: locationState.error ?: tripState.error ?: syncState.error ?: diagnosticsState.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(activeBaseUrl = AppConstants.DEFAULT_BASE_URL)
    )

    init {
        viewModelScope.launch {
            sessionManager.sessionFlow
                .map { session -> session.assignedBuses.firstOrNull()?.busId to session.isLoggedIn }
                .distinctUntilChanged()
                .collect { (busId, isLoggedIn) ->
                    if (isLoggedIn && busId != null && refreshedBusIds.add(busId)) {
                        refreshBusConfig()
                    }
                }
        }
        observeLocationUpdates()
        observeServiceStopForBroadcastState()
            refreshPermissionAndGpsStatus()
        observeDriverMessages()
    }

    fun refreshBusConfig() {
        viewModelScope.launch {
            when (val result = busConfigRepository.refreshBusConfig()) {
                is ApiResult.Success -> {
                    busConfigState.update {
                        it.copy(message = "Bus configuration loaded.", error = null)
                    }
                }

                is ApiResult.Error -> {
                    busConfigState.update {
                        it.copy(message = null, error = result.message)
                    }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            logoutState.update { it.copy(isLoggingOut = true, message = null, error = null) }
            when (val result = authRepository.logout()) {
                is ApiResult.Success -> {
                    locationBroadcastRepository.clearBroadcastState()
                    logoutState.update {
                        it.copy(
                            isLoggingOut = false,
                            message = "Logged out.",
                            error = null
                        )
                    }
                }

                is ApiResult.Error -> {
                    locationBroadcastRepository.clearBroadcastState()
                    logoutState.update {
                        it.copy(
                            isLoggingOut = false,
                            message = null,
                            error = result.message
                        )
                    }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun clearMessages() {
        logoutState.update { it.copy(message = null, error = null) }
        busConfigState.update { it.copy(message = null, error = null) }
        tripUiState.update { it.copy(message = null, error = null) }
        syncUiState.update { it.copy(message = null, error = null) }
        diagnosticsUiState.update { it.copy(error = null) }
        clearLocationMessage()
    }

    fun refreshPermissionAndGpsStatus() {
        locationUiState.update {
            it.copy(
                hasLocationPermission = PermissionUtils.hasRequiredLocationPermission(context),
                hasNotificationPermission = PermissionUtils.hasNotificationPermission(context),
                gpsStatus = LocationUtils.getGpsStatus(context),
                batteryStatus = BatteryUtils.getBatteryStatus(context),
                networkStatus = NetworkUtils.getNetworkStatus(context)
            )
        }
    }

    fun startLocalTracking() {
        viewModelScope.launch {
            refreshPermissionAndGpsStatus()
            when (val result = locationRepository.startLocalTracking()) {
                is ApiResult.Success -> {
                    locationUiState.update {
                        it.copy(error = null, validationMessage = "Local tracking started.")
                    }
                }

                is ApiResult.Error -> {
                    locationUiState.update { it.copy(error = result.message) }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun stopLocalTracking() {
        viewModelScope.launch {
            when (val result = locationRepository.stopLocalTracking()) {
                is ApiResult.Success -> {
                    locationBroadcastRepository.setBroadcastingEnabled(false)
                    locationUiState.update {
                        it.copy(error = null, validationMessage = "Local tracking stopped.")
                    }
                }

                is ApiResult.Error -> {
                    locationUiState.update { it.copy(error = result.message) }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun openLocationSettings() {
        locationServiceController.openLocationSettings()
    }

    fun observeLocationUpdates() {
        viewModelScope.launch {
            LocationUpdateManager.rawLocationFlow.collect { location ->
                when (val result = locationRepository.handleNewRawLocation(location)) {
                    LocationValidationResult.Valid -> {
                        locationBroadcastRepository.processValidatedLocation(location)
                        locationUiState.update {
                            val mockWarning = if (location.isMockLocation) {
                                "Mock location detected in debug mode."
                            } else {
                                "Latest location accepted."
                            }
                            it.copy(validationMessage = mockWarning, error = null)
                        }
                    }

                    is LocationValidationResult.Invalid -> {
                        locationUiState.update {
                            it.copy(validationMessage = result.reason)
                        }
                    }
                }
            }
        }
    }

    private fun observeServiceStopForBroadcastState() {
        viewModelScope.launch {
            LocationUpdateManager.trackingStatusFlow.collect { status ->
                if (status == LocationTrackingStatus.STOPPED &&
                    locationRepository.isTrackingActiveFlow.valueOrFalse()
                ) {
                    locationBroadcastRepository.setBroadcastingEnabled(false)
                    locationRepository.stopLocalTracking()
                }
            }
        }
    }

    fun clearLocationMessage() {
        locationUiState.update { it.copy(validationMessage = null, error = null) }
    }

    fun enableServerBroadcasting() {
        viewModelScope.launch {
            when (val result = locationBroadcastRepository.setBroadcastingEnabled(true)) {
                is ApiResult.Success -> {
                    locationUiState.update {
                        it.copy(error = null, validationMessage = "Server broadcasting enabled.")
                    }
                }

                is ApiResult.Error -> {
                    locationUiState.update { it.copy(error = result.message) }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun pauseTrip() {
        viewModelScope.launch {
            tripUiState.update { it.copy(isActionInProgress = true, error = null, message = null) }
            when (val result = tripRepository.pauseTrip()) {
                is ApiResult.Success -> {
                    tripUiState.update {
                        it.copy(isActionInProgress = false, message = result.data.message ?: "Trip paused.", error = null)
                    }
                }
                is ApiResult.Error -> {
                    tripUiState.update { it.copy(isActionInProgress = false, error = result.message, message = null) }
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun resumeTrip() {
        viewModelScope.launch {
            tripUiState.update { it.copy(isActionInProgress = true, error = null, message = null) }
            when (val result = tripRepository.resumeTrip()) {
                is ApiResult.Success -> {
                    tripUiState.update {
                        it.copy(isActionInProgress = false, message = result.data.message ?: "Trip resumed.", error = null)
                    }
                }
                is ApiResult.Error -> {
                    tripUiState.update { it.copy(isActionInProgress = false, error = result.message, message = null) }
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun stopTrip() {
        viewModelScope.launch {
            tripUiState.update { it.copy(isActionInProgress = true, error = null, message = null) }
            when (val result = tripRepository.stopTrip(uiState.value.lastKnownLocation, null)) {
                is ApiResult.Success -> {
                    tripUiState.update {
                        it.copy(isActionInProgress = false, message = result.data.message ?: "Trip stopped.", error = null)
                    }
                }
                is ApiResult.Error -> {
                    tripUiState.update { it.copy(isActionInProgress = false, error = result.message, message = null) }
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun disableServerBroadcasting() {
        viewModelScope.launch {
            locationBroadcastRepository.setBroadcastingEnabled(false)
            locationUiState.update {
                it.copy(error = null, validationMessage = "Server broadcasting disabled.")
            }
        }
    }

    fun sendLocationNow() {
        val location = uiState.value.lastKnownLocation
        if (location == null) {
            locationUiState.update { it.copy(error = "No valid location available to send.") }
            return
        }
        viewModelScope.launch {
            when (val result = locationBroadcastRepository.sendLocationNow(location)) {
                is ApiResult.Success -> {
                    locationUiState.update {
                        it.copy(error = null, validationMessage = "Location sent now.")
                    }
                }

                is ApiResult.Error -> {
                    locationUiState.update { it.copy(error = result.message) }
                }

                ApiResult.Loading -> Unit
            }
        }
    }

    fun syncPendingNow() {
        viewModelScope.launch {
            syncUiState.update { it.copy(isManualSyncRunning = true, message = null, error = null) }
            when (val result = syncRepository.syncPendingLocations()) {
                is ApiResult.Success -> {
                    syncUiState.update {
                        it.copy(
                            isManualSyncRunning = false,
                            message = result.data.message ?: "Pending locations synced.",
                            error = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    syncUiState.update {
                        it.copy(isManualSyncRunning = false, message = null, error = result.message)
                    }
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun cleanupSyncedRecords() {
        viewModelScope.launch {
            val deleted = locationQueueRepository.cleanupOldRecords()
            syncUiState.update {
                it.copy(message = "Cleanup complete. Removed $deleted old sync records.", error = null)
            }
        }
    }

    fun testServerConnection() {
        viewModelScope.launch {
            diagnosticsUiState.update { it.copy(isTestingServer = true, error = null) }
            when (val result = diagnosticsRepository.runHealthCheck()) {
                is ApiResult.Success -> {
                    diagnosticsUiState.update { it.copy(isTestingServer = false, error = null) }
                }
                is ApiResult.Error -> {
                    diagnosticsUiState.update { it.copy(isTestingServer = false, error = result.message) }
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun clearSyncMessages() {
        syncUiState.update { it.copy(message = null, error = null) }
    }

    fun fetchLatestDriverMessage() {
        viewModelScope.launch {
            driverMessageUiState.update { it.copy(isFetching = true, notice = null) }
            when (val result = driverMessageRepository.fetchLatestMessage()) {
                is ApiResult.Success -> {
                    driverMessageUiState.update {
                        it.copy(
                            isFetching = false,
                            notice = result.data?.adminControl?.reason ?: result.data?.message
                        )
                    }
                }
                is ApiResult.Error -> {
                    driverMessageUiState.update { it.copy(isFetching = false, notice = result.message) }
                }
                ApiResult.Loading -> Unit
            }
        }
    }

    fun clearAdminMessageNotice() {
        driverMessageUiState.update { it.copy(notice = null) }
    }

    private fun observeDriverMessages() {
        viewModelScope.launch {
            while (true) {
                if (sessionManager.getCurrentSession().isLoggedIn) {
                    driverMessageRepository.fetchLatestMessage()
                }
                val interval = if (uiState.value.tripStatus == TripStatus.RUNNING) 60_000L else 300_000L
                delay(interval)
            }
        }
    }

    private data class LogoutState(
        val isLoggingOut: Boolean = false,
        val message: String? = null,
        val error: String? = null
    )

    private data class BusConfigState(
        val message: String? = null,
        val error: String? = null
    )

    private data class LocationUiState(
        val hasLocationPermission: Boolean = false,
        val hasNotificationPermission: Boolean = false,
        val gpsStatus: com.indianservers.busdriver.domain.model.GpsStatus? = null,
        val validationMessage: String? = null,
        val batteryStatus: com.indianservers.busdriver.domain.model.BatteryStatus? = null,
        val networkStatus: com.indianservers.busdriver.domain.model.NetworkStatus? = null,
        val error: String? = null
    )

    private data class TripUiState(
        val isActionInProgress: Boolean = false,
        val message: String? = null,
        val error: String? = null
    )

    private data class SyncUiState(
        val isManualSyncRunning: Boolean = false,
        val message: String? = null,
        val error: String? = null
    )

    private data class DiagnosticsUiState(
        val isTestingServer: Boolean = false,
        val error: String? = null
    )

    private data class DriverMessageUiState(
        val isFetching: Boolean = false,
        val notice: String? = null
    )
}

private suspend fun kotlinx.coroutines.flow.Flow<Boolean>.valueOrFalse(): Boolean {
    return first()
}
