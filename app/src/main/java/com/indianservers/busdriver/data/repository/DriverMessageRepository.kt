package com.indianservers.busdriver.data.repository

import com.google.gson.Gson
import com.indianservers.busdriver.data.local.dao.DriverMessageDao
import com.indianservers.busdriver.data.local.entity.DriverMessageEntity
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.remote.api.DriverMessageApiService
import com.indianservers.busdriver.data.remote.dto.AdminControlDto
import com.indianservers.busdriver.data.remote.dto.DriverMessageDto
import com.indianservers.busdriver.data.remote.dto.TrackingConfigDto
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.domain.model.AdminControl
import com.indianservers.busdriver.domain.model.AdminControlType
import com.indianservers.busdriver.domain.model.DriverMessage
import com.indianservers.busdriver.domain.model.TrackingConfig
import com.indianservers.busdriver.domain.model.TrackingMode
import com.indianservers.busdriver.utils.ValidationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DriverMessageRepository(
    private val dynamicRetrofitFactory: DynamicRetrofitFactory,
    private val sessionManager: SessionManager,
    private val driverMessageDao: DriverMessageDao,
    private val busConfigRepository: BusConfigRepository,
    private val locationBroadcastRepository: LocationBroadcastRepository,
    private val authRepository: AuthRepository,
    private val gson: Gson = Gson()
) {
    fun observeLatestMessage(): Flow<DriverMessage?> = driverMessageDao.observeLatestMessage().map { it?.toDomain(gson) }

    suspend fun fetchLatestMessage(): ApiResult<DriverMessage?> {
        val session = sessionManager.getCurrentSession()
        val bus = session.assignedBuses.firstOrNull()
        val driverId = session.driver?.driverId
        if (!session.isLoggedIn || bus == null || driverId.isNullOrBlank()) {
            return ApiResult.Error("Please login before fetching admin messages.")
        }
        return try {
            val api = dynamicRetrofitFactory.createRetrofit().create(DriverMessageApiService::class.java)
            val response = api.getLatestDriverMessage(session.schoolCode.orEmpty(), driverId, bus.busId)
            if (response.code() == 401) {
                sessionManager.clearSession()
                return ApiResult.Error("Session expired. Please login again.", code = 401)
            }
            if (response.code() == 429) {
                return ApiResult.Error("Server rate limit reached. App will retry later.", code = 429)
            }
            val body = response.body()
            if (!response.isSuccessful || body == null || !body.success) {
                return ApiResult.Error(body?.message ?: "Unable to fetch admin message.", code = response.code())
            }
            val dto = body.driver_message ?: return ApiResult.Success(null)
            val message = dto.toDomain(gson)
            driverMessageDao.upsert(message.toEntity(gson))
            message.adminControl?.let { handleAdminControl(it) }
            ApiResult.Success(message)
        } catch (exception: Exception) {
            ApiResult.Error(exception.message ?: "Unable to fetch admin message.", throwable = exception)
        }
    }

    suspend fun handleAdminControl(control: AdminControl): ApiResult<Unit> {
        return when (control.type) {
            AdminControlType.FORCE_LOGOUT -> {
                locationBroadcastRepository.setBroadcastingEnabled(false)
                authRepository.logout()
                ApiResult.Success(Unit)
            }
            AdminControlType.DISABLE_BROADCASTING,
            AdminControlType.MARK_BUS_INACTIVE -> {
                locationBroadcastRepository.setBroadcastingEnabled(false)
                ApiResult.Success(Unit)
            }
            AdminControlType.UPDATE_TRACKING_CONFIG -> {
                val session = sessionManager.getCurrentSession()
                val bus = session.assignedBuses.firstOrNull()
                    ?: return ApiResult.Error("No bus assigned. Please contact school/admin.")
                val config = control.trackingConfigOverride
                    ?: return ApiResult.Error("Admin tracking config was empty.")
                val validated = ValidationUtils.validateTrackingConfig(config).getOrElse {
                    return ApiResult.Error(it.message ?: "Invalid admin tracking config.")
                }
                busConfigRepository.updateCachedTrackingConfig(bus.busId, validated)
                ApiResult.Success(Unit)
            }
            AdminControlType.SHOW_MESSAGE,
            AdminControlType.NONE -> ApiResult.Success(Unit)
        }
    }

    suspend fun markMessageRead(messageId: String) {
        driverMessageDao.markRead(messageId)
    }
}

private fun DriverMessageDto.toDomain(gson: Gson): DriverMessage = DriverMessage(
    messageId = message_id,
    title = title,
    message = message,
    priority = priority,
    sentAt = sent_at,
    receivedAtMillis = System.currentTimeMillis(),
    adminControl = admin_control.toDomain(),
    isRead = false
)

private fun AdminControlDto?.toDomain(): AdminControl? {
    if (this == null) return null
    val type = when (type?.lowercase()) {
        "force_logout" -> AdminControlType.FORCE_LOGOUT
        "disable_broadcasting" -> AdminControlType.DISABLE_BROADCASTING
        "update_tracking_config" -> AdminControlType.UPDATE_TRACKING_CONFIG
        "mark_bus_inactive" -> AdminControlType.MARK_BUS_INACTIVE
        "show_message" -> AdminControlType.SHOW_MESSAGE
        else -> AdminControlType.NONE
    }
    return AdminControl(type, reason, tracking_config?.toTrackingConfig())
}

private fun TrackingConfigDto.toTrackingConfig(): TrackingConfig? {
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

private fun DriverMessage.toEntity(gson: Gson): DriverMessageEntity = DriverMessageEntity(
    messageId = messageId,
    title = title,
    message = message,
    priority = priority,
    sentAt = sentAt,
    receivedAtMillis = receivedAtMillis,
    adminControlType = adminControl?.type?.name,
    adminControlReason = adminControl?.reason,
    trackingConfigJson = adminControl?.trackingConfigOverride?.let { gson.toJson(it) },
    isRead = isRead
)

private fun DriverMessageEntity.toDomain(gson: Gson): DriverMessage = DriverMessage(
    messageId = messageId,
    title = title,
    message = message,
    priority = priority,
    sentAt = sentAt,
    receivedAtMillis = receivedAtMillis,
    adminControl = adminControlType?.let {
        AdminControl(
            type = runCatching { AdminControlType.valueOf(it) }.getOrDefault(AdminControlType.NONE),
            reason = adminControlReason,
            trackingConfigOverride = trackingConfigJson?.let { json ->
                runCatching { gson.fromJson(json, TrackingConfig::class.java) }.getOrNull()
            }
        )
    },
    isRead = isRead
)
