package com.indianservers.busdriver.data.repository

import android.content.Context
import com.indianservers.busdriver.data.preferences.BroadcastStatePreferences
import com.indianservers.busdriver.data.local.dao.TripDao
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.data.remote.api.LocationBroadcastApiService
import com.indianservers.busdriver.data.remote.dto.LocationUpdateRequestDto
import com.indianservers.busdriver.data.remote.dto.LocationUpdateResponseDto
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.domain.model.BroadcastAck
import com.indianservers.busdriver.domain.model.BroadcastDecision
import com.indianservers.busdriver.domain.model.BroadcastState
import com.indianservers.busdriver.domain.model.BroadcastStatus
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.LocationBroadcastPayload
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.domain.model.TrackingMode
import com.indianservers.busdriver.domain.model.TripStatus
import com.indianservers.busdriver.service.sync.NetworkSyncScheduler
import com.indianservers.busdriver.utils.BatteryUtils
import com.indianservers.busdriver.utils.DateTimeUtils
import com.indianservers.busdriver.utils.LocationThrottler
import com.indianservers.busdriver.utils.LocationUtils
import com.indianservers.busdriver.utils.NetworkUtils
import com.indianservers.busdriver.utils.SequenceNumberGenerator
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.IOException

class LocationBroadcastRepository(
    private val context: Context,
    private val dynamicRetrofitFactory: DynamicRetrofitFactory,
    private val sessionManager: com.indianservers.busdriver.data.preferences.SessionManager,
    private val settingsPreferences: SettingsPreferences,
    private val busConfigRepository: BusConfigRepository,
    private val tripDao: TripDao,
    private val locationRepository: LocationRepository,
    private val locationQueueRepository: LocationQueueRepository,
    private val networkSyncScheduler: NetworkSyncScheduler,
    private val broadcastStatePreferences: BroadcastStatePreferences,
    private val sequenceNumberGenerator: SequenceNumberGenerator,
    private val locationThrottler: LocationThrottler
) {
    val broadcastStateFlow: Flow<BroadcastState> = broadcastStatePreferences.broadcastStateFlow

    suspend fun setBroadcastingEnabled(enabled: Boolean): ApiResult<Unit> {
        if (!enabled) {
            broadcastStatePreferences.setBroadcastingEnabled(false)
            return ApiResult.Success(Unit)
        }

        val session = sessionManager.getCurrentSession()
        if (!session.isLoggedIn) return ApiResult.Error("Please login before enabling broadcasting.")
        val assignedBus = session.assignedBuses.firstOrNull()
            ?: return ApiResult.Error("No bus assigned. Please contact school/admin.")
        val activeTrip = tripDao.getActiveTrip(assignedBus.busId)
        val serverTripId = activeTrip?.serverTripId
        if (activeTrip?.status != TripStatus.RUNNING.name || serverTripId.isNullOrBlank()) {
            return ApiResult.Error("Start a running server-confirmed trip before enabling broadcasting.")
        }
        if (!locationRepository.isTrackingActiveFlow.first()) {
            return ApiResult.Error("Start local tracking before enabling server broadcasting.")
        }
        val network = NetworkUtils.getNetworkStatus(context)
        if (!network.isConnected) {
            broadcastStatePreferences.saveStatus(BroadcastStatus.OFFLINE)
            return ApiResult.Error("Network unavailable. Broadcasting will queue approved updates when tracking runs.")
        }

        broadcastStatePreferences.setActiveServerTripId(serverTripId)
        broadcastStatePreferences.setBroadcastingEnabled(true)
        return ApiResult.Success(Unit)
    }

    suspend fun processValidatedLocation(
        location: BusLocation,
        forceSend: Boolean = false
    ): ApiResult<BroadcastDecision> {
        val session = sessionManager.getCurrentSession()
        if (!session.isLoggedIn) {
            broadcastStatePreferences.setBroadcastingEnabled(false)
            return ApiResult.Error("Please login again.")
        }
        val assignedBus = session.assignedBuses.firstOrNull()
            ?: return ApiResult.Error("No bus assigned. Please contact school/admin.")
        val activeTrip = tripDao.getActiveTrip(assignedBus.busId)
        val serverTripId = activeTrip?.serverTripId
        if (activeTrip == null || serverTripId.isNullOrBlank()) {
            broadcastStatePreferences.setBroadcastingEnabled(false)
            broadcastStatePreferences.saveDecisionReason("No active server trip. Location not broadcast.")
            return ApiResult.Success(BroadcastDecision.DoNotSend("No active server trip."))
        }
        if (activeTrip.status != TripStatus.RUNNING.name) {
            broadcastStatePreferences.setBroadcastingEnabled(false)
            broadcastStatePreferences.saveDecisionReason("Trip is ${activeTrip.status}. Location not broadcast.")
            return ApiResult.Success(BroadcastDecision.DoNotSend("Trip is not running."))
        }
        if (!locationRepository.isTrackingActiveFlow.first()) {
            broadcastStatePreferences.saveDecisionReason("Local tracking is not active.")
            return ApiResult.Success(BroadcastDecision.DoNotSend("Local tracking is not active."))
        }

        val broadcastState = broadcastStateFlow.first()
        val cachedConfig = busConfigRepository.getCachedBusConfig(assignedBus.busId)
        val trackingConfig = cachedConfig?.trackingConfig ?: TrackingConfig.Default
        val network = NetworkUtils.getNetworkStatus(context)
        val decision = locationThrottler.shouldBroadcast(
            newLocation = location,
            lastSentLocation = broadcastState.lastSentLocation,
            trackingConfig = trackingConfig,
            isBroadcastingEnabled = broadcastState.isBroadcastingEnabled,
            isNetworkConnected = network.isConnected,
            forceSend = forceSend
        )
        val reason = when (decision) {
            is BroadcastDecision.ShouldSend -> decision.reason
            is BroadcastDecision.DoNotSend -> decision.reason
        }
        broadcastStatePreferences.saveDecisionReason(reason)

        if (decision is BroadcastDecision.DoNotSend) {
            return ApiResult.Success(decision)
        }

        val sequenceNo = sequenceNumberGenerator.nextSequenceNo()
        broadcastStatePreferences.setActiveServerTripId(serverTripId)
        val routeProfile = settingsPreferences.routeProfileFlow.first()
        val payload = LocationBroadcastPayload(
            schoolCode = session.schoolCode.orEmpty(),
            busId = assignedBus.busId,
            routeId = routeProfile.routeId ?: assignedBus.routeId,
            driverId = session.driver?.driverId.orEmpty(),
            tripId = serverTripId,
            location = location,
            sequenceNo = sequenceNo,
            batteryPercent = BatteryUtils.getBatteryStatus(context).batteryPercent,
            networkType = network.type,
            movementStatus = LocationUtils.getMovementStatus(location)
        )

        if (!network.isConnected) {
            val message = "Network unavailable. Location queued for sync."
            queuePayload(payload, message)
            broadcastStatePreferences.saveStatus(BroadcastStatus.OFFLINE)
            broadcastStatePreferences.saveDecisionReason(message)
            return ApiResult.Success(BroadcastDecision.DoNotSend(message))
        }

        return when (val result = sendPayload(payload)) {
            is ApiResult.Success -> ApiResult.Success(decision)
            is ApiResult.Error -> result
            ApiResult.Loading -> ApiResult.Loading
        }
    }

    suspend fun sendLocationNow(location: BusLocation): ApiResult<BroadcastAck> {
        val result = processValidatedLocation(location, forceSend = true)
        return when (result) {
            is ApiResult.Success -> {
                val ack = broadcastStateFlow.first().lastAck
                    ?: return ApiResult.Error("Location sent but acknowledgement was not saved.")
                ApiResult.Success(ack)
            }
            is ApiResult.Error -> ApiResult.Error(result.message, result.code, result.throwable)
            ApiResult.Loading -> ApiResult.Loading
        }
    }

    suspend fun clearBroadcastState() {
        broadcastStatePreferences.clearBroadcastState()
    }

    private suspend fun sendPayload(payload: LocationBroadcastPayload): ApiResult<BroadcastAck> {
        return try {
            broadcastStatePreferences.saveLastAttempt(System.currentTimeMillis())
            val api = dynamicRetrofitFactory.createRetrofit().create(LocationBroadcastApiService::class.java)
            val response = api.updateLocation(payload.toRequestDto())

            if (response.code() == 401) {
                sessionManager.clearSession()
                broadcastStatePreferences.setBroadcastingEnabled(false)
                return ApiResult.Error("Session expired. Please login again.", code = 401)
            }

            if (!response.isSuccessful) {
                val shouldQueue = response.code() in 500..599 ||
                    response.code() == 408 ||
                    response.code() == 429
                val message = if (shouldQueue) {
                    val queuedMessage = if (response.code() == 429) {
                        "Server rate limit reached. App will retry later."
                    } else {
                        "Server unavailable. Location queued for retry."
                    }
                    queuePayload(payload, queuedMessage)
                    queuedMessage
                } else {
                    "Location update failed with code ${response.code()}."
                }
                broadcastStatePreferences.saveFailure(message)
                broadcastStatePreferences.incrementFailedCount()
                return ApiResult.Error(message, code = response.code())
            }

            val body = response.body()
            if (body == null || !body.success) {
                val message = body?.message ?: "Location update was not accepted."
                broadcastStatePreferences.saveFailure(message)
                broadcastStatePreferences.incrementFailedCount()
                return ApiResult.Error(message)
            }

            applyServerTrackingConfig(payload.busId, body)
            val now = System.currentTimeMillis()
            val ack = BroadcastAck(
                success = true,
                message = body.message,
                acceptedSequenceNo = body.accepted_sequence_no,
                serverTime = body.server_time,
                receivedAtMillis = now
            )
            broadcastStatePreferences.saveLastSent(payload.location, payload.sequenceNo, now)
            broadcastStatePreferences.saveAck(ack)
            ApiResult.Success(ack)
        } catch (exception: IOException) {
            val message = "Server unavailable. Location queued for retry."
            queuePayload(payload, message)
            broadcastStatePreferences.saveFailure(message)
            broadcastStatePreferences.incrementFailedCount()
            ApiResult.Error(message, throwable = exception)
        } catch (exception: Exception) {
            val message = exception.message ?: "Location broadcast failed."
            queuePayload(payload, "Server unavailable. Location queued for retry.")
            broadcastStatePreferences.saveFailure(message)
            broadcastStatePreferences.incrementFailedCount()
            ApiResult.Error(message, throwable = exception)
        }
    }

    private suspend fun queuePayload(payload: LocationBroadcastPayload, reason: String) {
        locationQueueRepository.enqueueFromBroadcastPayload(payload, reason)
        networkSyncScheduler.scheduleOneTimeSync()
    }

    private suspend fun applyServerTrackingConfig(
        busId: String,
        response: LocationUpdateResponseDto
    ) {
        val existing = busConfigRepository.getCachedBusConfig(busId) ?: return
        val current = existing.trackingConfig
        val updated = current.copy(
            locationUpdateIntervalSeconds = response.next_update_interval_seconds
                ?: current.locationUpdateIntervalSeconds,
            minimumDistanceMeters = response.minimum_distance_meters
                ?: current.minimumDistanceMeters,
            stationaryUpdateIntervalSeconds = response.stationary_update_interval_seconds
                ?: current.stationaryUpdateIntervalSeconds,
            heartbeatIntervalSeconds = response.heartbeat_interval_seconds
                ?: current.heartbeatIntervalSeconds,
            trackingMode = response.tracking_mode.toTrackingMode() ?: current.trackingMode
        )
        val validated = ValidationUtils.validateTrackingConfig(updated).getOrNull() ?: return
        busConfigRepository.updateCachedTrackingConfig(busId, validated)
    }
}

private fun LocationBroadcastPayload.toRequestDto(): LocationUpdateRequestDto {
    return LocationUpdateRequestDto(
        school_code = schoolCode,
        bus_id = busId,
        route_id = routeId,
        driver_id = driverId,
        trip_id = tripId,
        latitude = location.latitude,
        longitude = location.longitude,
        accuracy = location.accuracyMeters,
        speed = location.speedMetersPerSecond,
        bearing = location.bearingDegrees,
        altitude = location.altitudeMeters,
        recorded_at = DateTimeUtils.toIsoTimestamp(location.recordedAtMillis),
        sequence_no = sequenceNo,
        battery_percent = batteryPercent,
        network_type = networkType,
        status = movementStatus
    )
}

private fun String?.toTrackingMode(): TrackingMode? {
    return when (this?.lowercase()) {
        "normal" -> TrackingMode.NORMAL
        "low_power" -> TrackingMode.LOW_POWER
        "high_frequency" -> TrackingMode.HIGH_FREQUENCY
        "emergency" -> TrackingMode.EMERGENCY
        else -> null
    }
}
