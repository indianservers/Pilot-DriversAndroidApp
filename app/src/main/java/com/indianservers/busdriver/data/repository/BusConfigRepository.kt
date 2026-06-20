package com.indianservers.busdriver.data.repository

import com.indianservers.busdriver.data.local.dao.BusConfigDao
import com.indianservers.busdriver.data.local.entity.BusConfigEntity
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.remote.api.BusConfigApiService
import com.indianservers.busdriver.data.remote.dto.BusConfigDto
import com.indianservers.busdriver.data.remote.dto.TrackingConfigDto
import com.indianservers.busdriver.data.remote.dto.UpdateBusConfigRequestDto
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.domain.model.BusConfig
import com.indianservers.busdriver.domain.model.BusType
import com.indianservers.busdriver.domain.model.DriverSession
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.domain.model.TrackingMode
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException

class BusConfigRepository(
    private val dynamicRetrofitFactory: DynamicRetrofitFactory,
    private val sessionManager: SessionManager,
    private val busConfigDao: BusConfigDao
) {
    fun observeBusConfig(busId: String): Flow<BusConfig?> {
        return busConfigDao.observeBusConfig(busId).map { it?.toDomain() }
    }

    suspend fun refreshBusConfig(): ApiResult<BusConfig> {
        val session = sessionManager.getCurrentSession()
        val activeBus = session.assignedBuses.firstOrNull()

        if (!session.isLoggedIn) return ApiResult.Error("Please login again.")
        if (activeBus == null) {
            return ApiResult.Error("No bus assigned to this driver. Please contact school/admin.")
        }

        return try {
            val api = dynamicRetrofitFactory.createRetrofit().create(BusConfigApiService::class.java)
            val response = api.getBusConfig(activeBus.busId)

            if (response.code() == 401) {
                sessionManager.clearSession()
                return ApiResult.Error("Session expired. Please login again.", code = 401)
            }

            if (!response.isSuccessful) {
                return cachedFallback(activeBus.busId, response.code())
            }

            val body = response.body()
                ?: return ApiResult.Error("Invalid bus configuration response from server.")

            if (!body.success || body.bus_config == null) {
                return ApiResult.Error(body.message ?: "Invalid bus configuration response from server.")
            }

            val config = body.bus_config.toDomain(session)
            busConfigDao.upsertBusConfig(config.toEntity())
            ApiResult.Success(config)
        } catch (exception: IOException) {
            cachedFallback(activeBus.busId, throwable = exception)
        } catch (exception: Exception) {
            ApiResult.Error(
                message = exception.message ?: "Unable to load bus configuration.",
                throwable = exception
            )
        }
    }

    suspend fun updateBusConfig(config: BusConfig): ApiResult<BusConfig> {
        val session = sessionManager.getCurrentSession()
        if (!session.isLoggedIn) return ApiResult.Error("Please login again.")

        val validated = ValidationUtils.validateBusConfig(config).getOrElse { throwable ->
            return ApiResult.Error(throwable.message ?: "Invalid bus configuration.")
        }

        return try {
            val api = dynamicRetrofitFactory.createRetrofit().create(BusConfigApiService::class.java)
            val response = api.updateBusConfig(validated.toUpdateRequest(session))

            if (response.code() == 401) {
                sessionManager.clearSession()
                return ApiResult.Error("Session expired. Please login again.", code = 401)
            }

            if (!response.isSuccessful) {
                return ApiResult.Error(messageForHttpCode(response.code()), code = response.code())
            }

            val body = response.body()
            if (body == null || !body.success) {
                return ApiResult.Error(body?.message ?: "Failed to save bus configuration.")
            }

            val updatedConfig = body.bus_config?.toDomain(session) ?: validated
            busConfigDao.upsertBusConfig(updatedConfig.toEntity())
            ApiResult.Success(updatedConfig)
        } catch (exception: IOException) {
            ApiResult.Error(
                message = "Server unavailable. Bus configuration was not saved.",
                throwable = exception
            )
        } catch (exception: Exception) {
            ApiResult.Error(
                message = exception.message ?: "Failed to save bus configuration.",
                throwable = exception
            )
        }
    }

    suspend fun getCachedBusConfig(busId: String): BusConfig? {
        return busConfigDao.getBusConfig(busId)?.toDomain()
    }

    suspend fun updateCachedTrackingConfig(
        busId: String,
        trackingConfig: TrackingConfig
    ) {
        val existing = getCachedBusConfig(busId) ?: return
        val updated = existing.copy(trackingConfig = trackingConfig)
        val validated = ValidationUtils.validateBusConfig(updated).getOrNull() ?: return
        busConfigDao.upsertBusConfig(validated.toEntity())
    }

    private suspend fun cachedFallback(
        busId: String,
        code: Int? = null,
        throwable: Throwable? = null
    ): ApiResult<BusConfig> {
        val cached = getCachedBusConfig(busId)
        return if (cached != null) {
            ApiResult.Success(cached)
        } else {
            ApiResult.Error(
                message = "Server unavailable. Showing cached bus configuration if available.",
                code = code,
                throwable = throwable
            )
        }
    }

    private fun messageForHttpCode(code: Int): String {
        return when (code) {
            401 -> "Session expired. Please login again."
            429 -> "Server rate limit reached. App will retry later."
            in 500..599 -> "Server error. Please try again later."
            else -> "Request failed with code $code."
        }
    }
}

private fun BusConfigDto.toDomain(session: DriverSession): BusConfig {
    val defaults = TrackingConfig.Default
    val tracking = tracking_config.toDomain(defaults)
    return BusConfig(
        schoolCode = school_code ?: session.schoolCode.orEmpty(),
        busId = bus_id,
        busNumber = bus_number,
        routeId = route_id ?: session.assignedBuses.firstOrNull { it.busId == bus_id }?.routeId,
        routeName = route_name ?: session.assignedBuses.firstOrNull { it.busId == bus_id }?.routeName,
        capacity = capacity,
        busType = bus_type.toBusType(),
        driverId = driver_id ?: session.driver?.driverId,
        driverMobile = driver_mobile ?: session.driver?.mobile,
        helperName = helper_name,
        helperMobile = helper_mobile,
        emergencyContact = emergency_contact,
        morningTripEnabled = morning_trip_enabled ?: true,
        eveningTripEnabled = evening_trip_enabled ?: true,
        trackingConfig = tracking,
        updatedAt = updated_at
    )
}

private fun TrackingConfigDto?.toDomain(defaults: TrackingConfig): TrackingConfig {
    val config = TrackingConfig(
        locationUpdateIntervalSeconds = this?.location_update_interval_seconds
            ?: defaults.locationUpdateIntervalSeconds,
        minimumDistanceMeters = this?.minimum_distance_meters ?: defaults.minimumDistanceMeters,
        stationaryUpdateIntervalSeconds = this?.stationary_update_interval_seconds
            ?: defaults.stationaryUpdateIntervalSeconds,
        heartbeatIntervalSeconds = this?.heartbeat_interval_seconds ?: defaults.heartbeatIntervalSeconds,
        trackingMode = this?.tracking_mode.toTrackingMode()
    )
    return ValidationUtils.validateTrackingConfig(config).getOrDefault(defaults)
}

private fun BusConfig.toEntity(): BusConfigEntity {
    return BusConfigEntity(
        busId = busId,
        schoolCode = schoolCode,
        busNumber = busNumber,
        routeId = routeId,
        routeName = routeName,
        capacity = capacity,
        busType = busType.toApiValue(),
        driverId = driverId,
        driverMobile = driverMobile,
        helperName = helperName,
        helperMobile = helperMobile,
        emergencyContact = emergencyContact,
        morningTripEnabled = morningTripEnabled,
        eveningTripEnabled = eveningTripEnabled,
        locationUpdateIntervalSeconds = trackingConfig.locationUpdateIntervalSeconds,
        minimumDistanceMeters = trackingConfig.minimumDistanceMeters,
        stationaryUpdateIntervalSeconds = trackingConfig.stationaryUpdateIntervalSeconds,
        heartbeatIntervalSeconds = trackingConfig.heartbeatIntervalSeconds,
        trackingMode = trackingConfig.trackingMode.toApiValue(),
        updatedAt = updatedAt,
        cachedAt = System.currentTimeMillis()
    )
}

private fun BusConfigEntity.toDomain(): BusConfig {
    return BusConfig(
        schoolCode = schoolCode,
        busId = busId,
        busNumber = busNumber,
        routeId = routeId,
        routeName = routeName,
        capacity = capacity,
        busType = busType.toBusType(),
        driverId = driverId,
        driverMobile = driverMobile,
        helperName = helperName,
        helperMobile = helperMobile,
        emergencyContact = emergencyContact,
        morningTripEnabled = morningTripEnabled,
        eveningTripEnabled = eveningTripEnabled,
        trackingConfig = TrackingConfig(
            locationUpdateIntervalSeconds = locationUpdateIntervalSeconds,
            minimumDistanceMeters = minimumDistanceMeters,
            stationaryUpdateIntervalSeconds = stationaryUpdateIntervalSeconds,
            heartbeatIntervalSeconds = heartbeatIntervalSeconds,
            trackingMode = trackingMode.toTrackingMode()
        ),
        updatedAt = updatedAt
    )
}

private fun BusConfig.toUpdateRequest(session: DriverSession): UpdateBusConfigRequestDto {
    return UpdateBusConfigRequestDto(
        school_code = schoolCode.ifBlank { session.schoolCode.orEmpty() },
        bus_id = busId,
        driver_id = driverId ?: session.driver?.driverId.orEmpty(),
        bus_number = busNumber,
        capacity = capacity,
        bus_type = busType.toApiValue(),
        helper_name = helperName,
        helper_mobile = helperMobile,
        emergency_contact = emergencyContact,
        morning_trip_enabled = morningTripEnabled,
        evening_trip_enabled = eveningTripEnabled,
        location_update_interval_seconds = trackingConfig.locationUpdateIntervalSeconds,
        minimum_distance_meters = trackingConfig.minimumDistanceMeters,
        stationary_update_interval_seconds = trackingConfig.stationaryUpdateIntervalSeconds,
        heartbeat_interval_seconds = trackingConfig.heartbeatIntervalSeconds,
        tracking_mode = trackingConfig.trackingMode.toApiValue()
    )
}

private fun String?.toBusType(): BusType {
    return when (this?.lowercase()) {
        "school_bus" -> BusType.SCHOOL_BUS
        "college_bus" -> BusType.COLLEGE_BUS
        "van" -> BusType.VAN
        else -> BusType.OTHER
    }
}

private fun BusType.toApiValue(): String {
    return when (this) {
        BusType.SCHOOL_BUS -> "school_bus"
        BusType.COLLEGE_BUS -> "college_bus"
        BusType.VAN -> "van"
        BusType.OTHER -> "other"
    }
}

private fun String?.toTrackingMode(): TrackingMode {
    return when (this?.lowercase()) {
        "low_power" -> TrackingMode.LOW_POWER
        "high_frequency" -> TrackingMode.HIGH_FREQUENCY
        "emergency" -> TrackingMode.EMERGENCY
        else -> TrackingMode.NORMAL
    }
}

private fun TrackingMode.toApiValue(): String {
    return when (this) {
        TrackingMode.NORMAL -> "normal"
        TrackingMode.LOW_POWER -> "low_power"
        TrackingMode.HIGH_FREQUENCY -> "high_frequency"
        TrackingMode.EMERGENCY -> "emergency"
    }
}
