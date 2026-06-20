package com.indianservers.busdriver.data.repository

import com.indianservers.busdriver.data.local.dao.TripDao
import com.indianservers.busdriver.data.local.entity.TripEntity
import com.indianservers.busdriver.data.preferences.BroadcastStatePreferences
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.data.remote.api.TripApiService
import com.indianservers.busdriver.data.remote.dto.PauseTripRequestDto
import com.indianservers.busdriver.data.remote.dto.ResumeTripRequestDto
import com.indianservers.busdriver.data.remote.dto.StartTripRequestDto
import com.indianservers.busdriver.data.remote.dto.StopTripRequestDto
import com.indianservers.busdriver.data.remote.dto.TrackingConfigDto
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.domain.model.BusLocation
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.domain.model.TrackingMode
import com.indianservers.busdriver.domain.model.Trip
import com.indianservers.busdriver.domain.model.TripActionResult
import com.indianservers.busdriver.domain.model.TripStatus
import com.indianservers.busdriver.domain.model.TripType
import com.indianservers.busdriver.utils.DateTimeUtils
import com.indianservers.busdriver.utils.DeviceUtils
import com.indianservers.busdriver.utils.TripStateMachine
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID

class TripRepository(
    private val dynamicRetrofitFactory: DynamicRetrofitFactory,
    private val sessionManager: SessionManager,
    private val settingsPreferences: SettingsPreferences,
    private val tripDao: TripDao,
    private val busConfigRepository: BusConfigRepository,
    private val locationRepository: LocationRepository,
    private val locationBroadcastRepository: LocationBroadcastRepository,
    private val broadcastStatePreferences: BroadcastStatePreferences,
    private val deviceUtils: DeviceUtils,
    private val tripStateMachine: TripStateMachine
) {
    fun observeActiveTrip(busId: String): Flow<Trip?> = tripDao.observeActiveTrip(busId).map { it?.toDomain() }

    suspend fun getActiveTrip(busId: String): Trip? = tripDao.getActiveTrip(busId)?.toDomain()

    suspend fun startTrip(
        tripType: TripType,
        startLocation: BusLocation?
    ): ApiResult<TripActionResult> {
        val session = sessionManager.getCurrentSession()
        if (!session.isLoggedIn) return ApiResult.Error("Please login before starting trip.")
        val bus = session.assignedBuses.firstOrNull()
            ?: return ApiResult.Error("No bus assigned. Please contact school/admin.")
        val routeProfile = settingsPreferences.routeProfileFlow.first()
        val routeId = routeProfile.routeId ?: bus.routeId
        if (tripDao.getActiveTrip(bus.busId) != null) {
            return ApiResult.Error("A trip is already active for this bus.")
        }
        if (!tripStateMachine.canStart(null)) return ApiResult.Error("A trip is already active for this bus.")

        val nowMillis = System.currentTimeMillis()
        val startedAt = DateTimeUtils.toIsoTimestamp(nowMillis)
        val localTrip = Trip(
            localId = UUID.randomUUID().toString(),
            serverTripId = null,
            schoolCode = session.schoolCode.orEmpty(),
            busId = bus.busId,
            routeId = routeId,
            driverId = session.driver?.driverId.orEmpty(),
            tripType = tripType,
            status = TripStatus.STARTING,
            startedAt = startedAt,
            pausedAt = null,
            resumedAt = null,
            stoppedAt = null,
            startLatitude = startLocation?.latitude,
            startLongitude = startLocation?.longitude,
            endLatitude = null,
            endLongitude = null,
            totalDistanceMeters = null,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
        tripDao.upsertTrip(localTrip.toEntity())

        return try {
            val api = dynamicRetrofitFactory.createRetrofit().create(TripApiService::class.java)
            val response = api.startTrip(
                StartTripRequestDto(
                    school_code = localTrip.schoolCode,
                    bus_id = bus.busId,
                    route_id = routeId,
                    driver_id = localTrip.driverId,
                    trip_type = tripType.toApiValue(),
                    start_latitude = startLocation?.latitude,
                    start_longitude = startLocation?.longitude,
                    started_at = startedAt,
                    device_id = deviceUtils.getDeviceId()
                )
            )
            if (response.code() == 401) {
                sessionManager.clearSession()
                locationBroadcastRepository.clearBroadcastState()
                return failTrip(localTrip, "Session expired. Please login again.")
            }
            if (response.code() == 429) {
                return failTrip(localTrip, "Server rate limit reached. App will retry later.")
            }
            val body = response.body()
            if (!response.isSuccessful || body == null || !body.success) {
                return failTrip(localTrip, body?.message ?: "Trip could not be started on server.")
            }
            val serverTripId = body.trip_id
            if (serverTripId.isNullOrBlank()) {
                return failTrip(localTrip, "Server did not return trip ID. Trip cannot start.")
            }
            body.tracking_config?.toDomainOrNull()?.let {
                busConfigRepository.updateCachedTrackingConfig(bus.busId, it)
            }
            val runningTrip = localTrip.copy(
                serverTripId = serverTripId,
                status = TripStatus.RUNNING,
                updatedAtMillis = System.currentTimeMillis()
            )
            tripDao.upsertTrip(runningTrip.toEntity())
            broadcastStatePreferences.resetForServerTrip(bus.busId, serverTripId)
            ApiResult.Success(TripActionResult(runningTrip, body.message ?: "Trip started."))
        } catch (exception: IOException) {
            failTrip(localTrip, "Trip could not be started on server.")
        } catch (exception: Exception) {
            failTrip(localTrip, exception.message ?: "Trip could not be started on server.")
        }
    }

    suspend fun pauseTrip(): ApiResult<TripActionResult> {
        val active = currentActiveTripOrError().getOrElse { return ApiResult.Error(it.message.orEmpty()) }
        if (!tripStateMachine.canPause(active.status)) return ApiResult.Error("Unable to pause trip. Please try again.")
        val serverTripId = active.serverTripId ?: return ApiResult.Error("Trip has no server trip ID.")
        val previousBroadcasting = broadcastStatePreferences.broadcastStateFlow.map { it.isBroadcastingEnabled }.firstValue()
        broadcastStatePreferences.setPreviousBroadcastingEnabledBeforePause(previousBroadcasting)
        val pausing = active.copy(status = TripStatus.PAUSING, updatedAtMillis = System.currentTimeMillis())
        tripDao.upsertTrip(pausing.toEntity())
        return try {
            val api = dynamicRetrofitFactory.createRetrofit().create(TripApiService::class.java)
            val at = DateTimeUtils.currentIsoTimestamp()
            val response = api.pauseTrip(
                PauseTripRequestDto(
                    school_code = active.schoolCode,
                    bus_id = active.busId,
                    route_id = active.routeId,
                    driver_id = active.driverId,
                    trip_id = serverTripId,
                    paused_at = at,
                    latitude = null,
                    longitude = null
                )
            )
            if (response.code() == 401) {
                tripDao.upsertTrip(active.toEntity())
                sessionManager.clearSession()
                locationBroadcastRepository.clearBroadcastState()
                return ApiResult.Error("Session expired. Please login again.", code = 401)
            }
            if (response.code() == 429) {
                tripDao.upsertTrip(active.toEntity())
                return ApiResult.Error("Server rate limit reached. App will retry later.", code = 429)
            }
            if (!response.isSuccessful || response.body()?.success != true) {
                tripDao.upsertTrip(active.toEntity())
                return ApiResult.Error("Unable to pause trip. Please try again.")
            }
            val paused = active.copy(status = TripStatus.PAUSED, pausedAt = at, updatedAtMillis = System.currentTimeMillis())
            tripDao.upsertTrip(paused.toEntity())
            locationBroadcastRepository.setBroadcastingEnabled(false)
            ApiResult.Success(TripActionResult(paused, response.body()?.message ?: "Trip paused."))
        } catch (exception: Exception) {
            tripDao.upsertTrip(active.toEntity())
            ApiResult.Error("Unable to pause trip. Please try again.", throwable = exception)
        }
    }

    suspend fun resumeTrip(): ApiResult<TripActionResult> {
        val active = currentActiveTripOrError().getOrElse { return ApiResult.Error(it.message.orEmpty()) }
        if (!tripStateMachine.canResume(active.status)) return ApiResult.Error("Unable to resume trip. Please try again.")
        val serverTripId = active.serverTripId ?: return ApiResult.Error("Trip has no server trip ID.")
        val resuming = active.copy(status = TripStatus.RESUMING, updatedAtMillis = System.currentTimeMillis())
        tripDao.upsertTrip(resuming.toEntity())
        return try {
            val api = dynamicRetrofitFactory.createRetrofit().create(TripApiService::class.java)
            val at = DateTimeUtils.currentIsoTimestamp()
            val response = api.resumeTrip(
                ResumeTripRequestDto(
                    school_code = active.schoolCode,
                    bus_id = active.busId,
                    route_id = active.routeId,
                    driver_id = active.driverId,
                    trip_id = serverTripId,
                    resumed_at = at,
                    latitude = null,
                    longitude = null
                )
            )
            if (response.code() == 401) {
                tripDao.upsertTrip(active.toEntity())
                sessionManager.clearSession()
                locationBroadcastRepository.clearBroadcastState()
                return ApiResult.Error("Session expired. Please login again.", code = 401)
            }
            if (response.code() == 429) {
                tripDao.upsertTrip(active.toEntity())
                return ApiResult.Error("Server rate limit reached. App will retry later.", code = 429)
            }
            if (!response.isSuccessful || response.body()?.success != true) {
                tripDao.upsertTrip(active.toEntity())
                return ApiResult.Error("Unable to resume trip. Please try again.")
            }
            val running = active.copy(status = TripStatus.RUNNING, resumedAt = at, updatedAtMillis = System.currentTimeMillis())
            tripDao.upsertTrip(running.toEntity())
            if (broadcastStatePreferences.getPreviousBroadcastingEnabledBeforePause() &&
                locationRepository.isTrackingActiveFlow.firstValue()
            ) {
                locationBroadcastRepository.setBroadcastingEnabled(true)
            }
            ApiResult.Success(TripActionResult(running, response.body()?.message ?: "Trip resumed."))
        } catch (exception: Exception) {
            tripDao.upsertTrip(active.toEntity())
            ApiResult.Error("Unable to resume trip. Please try again.", throwable = exception)
        }
    }

    suspend fun stopTrip(
        endLocation: BusLocation?,
        totalDistanceMeters: Float?
    ): ApiResult<TripActionResult> {
        val active = currentActiveTripOrError().getOrElse { return ApiResult.Error(it.message.orEmpty()) }
        if (!tripStateMachine.canStop(active.status)) return ApiResult.Error("Unable to stop trip on server. Please try again.")
        val serverTripId = active.serverTripId ?: return ApiResult.Error("Trip has no server trip ID.")
        val stopping = active.copy(status = TripStatus.STOPPING, updatedAtMillis = System.currentTimeMillis())
        tripDao.upsertTrip(stopping.toEntity())
        return try {
            val api = dynamicRetrofitFactory.createRetrofit().create(TripApiService::class.java)
            val at = DateTimeUtils.currentIsoTimestamp()
            val response = api.stopTrip(
                StopTripRequestDto(
                    school_code = active.schoolCode,
                    bus_id = active.busId,
                    route_id = active.routeId,
                    driver_id = active.driverId,
                    trip_id = serverTripId,
                    end_latitude = endLocation?.latitude,
                    end_longitude = endLocation?.longitude,
                    stopped_at = at,
                    total_distance_meters = totalDistanceMeters
                )
            )
            if (response.code() == 401) {
                tripDao.upsertTrip(active.toEntity())
                sessionManager.clearSession()
                locationBroadcastRepository.clearBroadcastState()
                return ApiResult.Error("Session expired. Please login again.", code = 401)
            }
            if (response.code() == 429) {
                tripDao.upsertTrip(active.toEntity())
                return ApiResult.Error("Server rate limit reached. App will retry later.", code = 429)
            }
            if (!response.isSuccessful || response.body()?.success != true) {
                tripDao.upsertTrip(active.toEntity())
                return ApiResult.Error("Unable to stop trip on server. Please try again.")
            }
            val stopped = active.copy(
                status = TripStatus.STOPPED,
                stoppedAt = at,
                endLatitude = endLocation?.latitude,
                endLongitude = endLocation?.longitude,
                totalDistanceMeters = totalDistanceMeters,
                updatedAtMillis = System.currentTimeMillis()
            )
            tripDao.upsertTrip(stopped.toEntity())
            locationBroadcastRepository.setBroadcastingEnabled(false)
            locationRepository.stopLocalTracking()
            broadcastStatePreferences.clearBroadcastState()
            ApiResult.Success(TripActionResult(stopped, response.body()?.message ?: "Trip stopped."))
        } catch (exception: Exception) {
            tripDao.upsertTrip(active.toEntity())
            ApiResult.Error("Unable to stop trip on server. Please try again.", throwable = exception)
        }
    }

    private suspend fun currentActiveTripOrError(): Result<Trip> {
        val session = sessionManager.getCurrentSession()
        val bus = session.assignedBuses.firstOrNull()
            ?: return Result.failure(IllegalStateException("No bus assigned. Please contact school/admin."))
        return tripDao.getActiveTrip(bus.busId)?.toDomain()?.let { Result.success(it) }
            ?: Result.failure(IllegalStateException("No active trip."))
    }

    private suspend fun failTrip(trip: Trip, message: String): ApiResult<TripActionResult> {
        tripDao.upsertTrip(trip.copy(status = TripStatus.FAILED, updatedAtMillis = System.currentTimeMillis()).toEntity())
        return ApiResult.Error(message)
    }
}

private fun TrackingConfigDto.toDomainOrNull(): TrackingConfig? {
    val config = TrackingConfig(
        locationUpdateIntervalSeconds = location_update_interval_seconds ?: TrackingConfig.Default.locationUpdateIntervalSeconds,
        minimumDistanceMeters = minimum_distance_meters ?: TrackingConfig.Default.minimumDistanceMeters,
        stationaryUpdateIntervalSeconds = stationary_update_interval_seconds ?: TrackingConfig.Default.stationaryUpdateIntervalSeconds,
        heartbeatIntervalSeconds = heartbeat_interval_seconds ?: TrackingConfig.Default.heartbeatIntervalSeconds,
        trackingMode = when (tracking_mode?.lowercase()) {
            "low_power" -> TrackingMode.LOW_POWER
            "high_frequency" -> TrackingMode.HIGH_FREQUENCY
            "emergency" -> TrackingMode.EMERGENCY
            else -> TrackingMode.NORMAL
        }
    )
    return ValidationUtils.validateTrackingConfig(config).getOrNull()
}

private fun TripType.toApiValue(): String = name.lowercase()

fun TripEntity.toDomain(): Trip = Trip(
    localId = localId,
    serverTripId = serverTripId,
    schoolCode = schoolCode,
    busId = busId,
    routeId = routeId,
    driverId = driverId,
    tripType = runCatching { TripType.valueOf(tripType) }.getOrDefault(TripType.MORNING),
    status = runCatching { TripStatus.valueOf(status) }.getOrDefault(TripStatus.FAILED),
    startedAt = startedAt,
    pausedAt = pausedAt,
    resumedAt = resumedAt,
    stoppedAt = stoppedAt,
    startLatitude = startLatitude,
    startLongitude = startLongitude,
    endLatitude = endLatitude,
    endLongitude = endLongitude,
    totalDistanceMeters = totalDistanceMeters,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun Trip.toEntity(): TripEntity = TripEntity(
    localId = localId,
    serverTripId = serverTripId,
    schoolCode = schoolCode,
    busId = busId,
    routeId = routeId,
    driverId = driverId,
    tripType = tripType.name,
    status = status.name,
    startedAt = startedAt,
    pausedAt = pausedAt,
    resumedAt = resumedAt,
    stoppedAt = stoppedAt,
    startLatitude = startLatitude,
    startLongitude = startLongitude,
    endLatitude = endLatitude,
    endLongitude = endLongitude,
    totalDistanceMeters = totalDistanceMeters,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

private suspend fun <T> kotlinx.coroutines.flow.Flow<T>.firstValue(): T = first()
