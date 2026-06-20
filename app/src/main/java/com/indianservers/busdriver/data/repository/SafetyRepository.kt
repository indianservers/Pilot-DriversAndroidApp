package com.indianservers.busdriver.data.repository

import android.content.Context
import com.indianservers.busdriver.data.local.dao.SafetyEventDao
import com.indianservers.busdriver.data.local.entity.SafetyEventEntity
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.preferences.SettingsPreferences
import com.indianservers.busdriver.data.remote.api.SafetyApiService
import com.indianservers.busdriver.data.remote.dto.EmergencyAlertRequestDto
import com.indianservers.busdriver.data.remote.dto.SafetyEventResponseDto
import com.indianservers.busdriver.data.remote.dto.SafetyStatusUpdateRequestDto
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.domain.model.SafetyEvent
import com.indianservers.busdriver.domain.model.SafetyEventPriority
import com.indianservers.busdriver.domain.model.SafetyEventStatus
import com.indianservers.busdriver.domain.model.SafetyEventType
import com.indianservers.busdriver.domain.model.SafetySyncSummary
import com.indianservers.busdriver.service.sync.SafetySyncScheduler
import com.indianservers.busdriver.utils.DateTimeUtils
import com.indianservers.busdriver.utils.NetworkUtils
import com.indianservers.busdriver.utils.SafetyValidationUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.UUID

class SafetyRepository(
    private val context: Context,
    private val dynamicRetrofitFactory: DynamicRetrofitFactory,
    private val sessionManager: SessionManager,
    private val settingsPreferences: SettingsPreferences,
    private val tripRepository: TripRepository,
    private val locationRepository: LocationRepository,
    private val locationBroadcastRepository: LocationBroadcastRepository,
    private val safetyEventDao: SafetyEventDao,
    private val safetySyncScheduler: SafetySyncScheduler
) {
    private var lastEmergencyType: SafetyEventType? = null
    private var lastEmergencyAtMillis: Long = 0L

    fun observeLatestSafetyEvent(): Flow<SafetyEvent?> =
        safetyEventDao.observeLatestSafetyEvent().map { it?.toDomain() }

    fun observeSafetySyncSummary(): Flow<SafetySyncSummary> {
        return combine(
            safetyEventDao.observePendingCount(),
            safetyEventDao.observeFailedCount(),
            safetyEventDao.observeSentCount(),
            safetyEventDao.observeLatestSafetyEvent()
        ) { pending, failed, sent, latest ->
            val event = latest?.toDomain()
            SafetySyncSummary(
                pendingCount = pending,
                failedCount = failed,
                sentCount = sent,
                lastEventType = event?.eventType,
                lastEventStatus = event?.status,
                lastEventMessage = event?.message ?: event?.lastErrorMessage,
                lastEventAtMillis = event?.recordedAtMillis
            )
        }
    }

    suspend fun sendEmergencyAlert(
        type: SafetyEventType,
        priority: SafetyEventPriority,
        message: String?
    ): ApiResult<SafetyEvent> {
        val now = System.currentTimeMillis()
        if (lastEmergencyType == type && now - lastEmergencyAtMillis < 10_000L) {
            return ApiResult.Error("Similar alert was just sent. Please wait before sending again.")
        }
        lastEmergencyType = type
        lastEmergencyAtMillis = now
        return sendSafetyEvent(type, priority, message, isEmergency = true)
    }

    suspend fun sendBusStatusUpdate(
        type: SafetyEventType,
        message: String?
    ): ApiResult<SafetyEvent> {
        return sendSafetyEvent(type, SafetyEventPriority.NORMAL, message, isEmergency = false)
    }

    private suspend fun sendSafetyEvent(
        type: SafetyEventType,
        priority: SafetyEventPriority,
        message: String?,
        isEmergency: Boolean
    ): ApiResult<SafetyEvent> {
        val session = sessionManager.getCurrentSession()
        val bus = session.assignedBuses.firstOrNull()
        SafetyValidationUtils.validateSafetyEvent(
            isLoggedIn = session.isLoggedIn,
            hasAssignedBus = bus != null,
            type = type,
            message = message
        ).getOrElse { return ApiResult.Error(it.message ?: "Invalid safety event.") }
        bus ?: return ApiResult.Error("No bus assigned. Please contact school/admin.")
        val routeProfile = settingsPreferences.routeProfileFlow.first()
        val trip = tripRepository.getActiveTrip(bus.busId)
        val location = locationRepository.lastKnownLocationFlow.first()
        val now = System.currentTimeMillis()
        val event = SafetyEvent(
            localId = UUID.randomUUID().toString(),
            serverEventId = null,
            schoolCode = session.schoolCode.orEmpty(),
            busId = bus.busId,
            routeId = routeProfile.routeId ?: bus.routeId,
            driverId = session.driver?.driverId.orEmpty(),
            tripId = trip?.serverTripId,
            eventType = type,
            priority = priority,
            message = message?.trim()?.ifBlank { null },
            latitude = location?.latitude,
            longitude = location?.longitude,
            accuracy = location?.accuracyMeters,
            recordedAt = DateTimeUtils.toIsoTimestamp(now),
            recordedAtMillis = now,
            status = SafetyEventStatus.PENDING,
            retryCount = 0,
            lastErrorMessage = null,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        safetyEventDao.upsert(event.toEntity())
        if (!NetworkUtils.isNetworkAvailable(context)) {
            safetySyncScheduler.scheduleOneTimeSafetySync()
            return ApiResult.Success(event.copy(lastErrorMessage = "Emergency saved locally. It will sync automatically when internet returns."))
        }
        return sendEventToServer(event, isEmergency)
    }

    suspend fun sendEventToServer(event: SafetyEvent, isEmergency: Boolean): ApiResult<SafetyEvent> {
        return try {
            safetyEventDao.markSending(listOf(event.localId), System.currentTimeMillis())
            val api = dynamicRetrofitFactory.createRetrofit().create(SafetyApiService::class.java)
            val response = if (isEmergency) {
                api.sendEmergencyAlert(event.toEmergencyRequest())
            } else {
                api.sendBusStatusUpdate(event.toStatusRequest())
            }
            if (response.code() == 401) {
                sessionManager.clearSession()
                safetyEventDao.markFailed(event.localId, "Session expired. Please login again.", System.currentTimeMillis())
                return ApiResult.Error("Session expired. Please login again.", code = 401)
            }
            if (response.code() == 429) {
                safetyEventDao.markFailed(event.localId, "Server rate limit reached. App will retry later.", System.currentTimeMillis())
                safetySyncScheduler.scheduleOneTimeSafetySync()
                return ApiResult.Error("Server rate limit reached. App will retry later.", code = 429)
            }
            val body = response.body()
            if (!response.isSuccessful || body == null || !body.success) {
                val msg = body?.message ?: "Safety event queued for retry."
                safetyEventDao.markFailed(event.localId, msg, System.currentTimeMillis())
                safetySyncScheduler.scheduleOneTimeSafetySync()
                return ApiResult.Error(msg, code = response.code())
            }
            safetyEventDao.markSent(event.localId, body.event_id, System.currentTimeMillis())
            if (isEmergency && locationBroadcastRepository.broadcastStateFlow.first().isBroadcastingEnabled) {
                val location = locationRepository.lastKnownLocationFlow.first()
                if (location != null && NetworkUtils.isNetworkAvailable(context)) {
                    locationBroadcastRepository.sendLocationNow(location)
                }
            }
            ApiResult.Success(event.copy(serverEventId = body.event_id, status = SafetyEventStatus.SENT))
        } catch (exception: IOException) {
            safetyEventDao.markFailed(event.localId, "Emergency queued for retry.", System.currentTimeMillis())
            safetySyncScheduler.scheduleOneTimeSafetySync()
            ApiResult.Error("Emergency queued for retry.", throwable = exception)
        } catch (exception: Exception) {
            safetyEventDao.markFailed(event.localId, exception.message ?: "Safety event failed.", System.currentTimeMillis())
            safetySyncScheduler.scheduleOneTimeSafetySync()
            ApiResult.Error(exception.message ?: "Safety event failed.", throwable = exception)
        }
    }
}

fun SafetyEventEntity.toDomain(): SafetyEvent = SafetyEvent(
    localId = localId,
    serverEventId = serverEventId,
    schoolCode = schoolCode,
    busId = busId,
    routeId = routeId,
    driverId = driverId,
    tripId = tripId,
    eventType = runCatching { SafetyEventType.valueOf(eventType) }.getOrDefault(SafetyEventType.OTHER),
    priority = runCatching { SafetyEventPriority.valueOf(priority) }.getOrDefault(SafetyEventPriority.NORMAL),
    message = message,
    latitude = latitude,
    longitude = longitude,
    accuracy = accuracy,
    recordedAt = recordedAt,
    recordedAtMillis = recordedAtMillis,
    status = runCatching { SafetyEventStatus.valueOf(status) }.getOrDefault(SafetyEventStatus.FAILED),
    retryCount = retryCount,
    lastErrorMessage = lastErrorMessage,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun SafetyEvent.toEntity(): SafetyEventEntity = SafetyEventEntity(
    localId = localId,
    serverEventId = serverEventId,
    schoolCode = schoolCode,
    busId = busId,
    routeId = routeId,
    driverId = driverId,
    tripId = tripId,
    eventType = eventType.name,
    priority = priority.name,
    message = message,
    latitude = latitude,
    longitude = longitude,
    accuracy = accuracy,
    recordedAt = recordedAt,
    recordedAtMillis = recordedAtMillis,
    status = status.name,
    retryCount = retryCount,
    lastErrorMessage = lastErrorMessage,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

private fun SafetyEvent.toEmergencyRequest(): EmergencyAlertRequestDto = EmergencyAlertRequestDto(
    school_code = schoolCode,
    bus_id = busId,
    route_id = routeId,
    driver_id = driverId,
    trip_id = tripId,
    latitude = latitude,
    longitude = longitude,
    accuracy = accuracy,
    emergency_type = eventType.name.lowercase(),
    priority = priority.name.lowercase(),
    message = message,
    created_at = recordedAt
)

private fun SafetyEvent.toStatusRequest(): SafetyStatusUpdateRequestDto = SafetyStatusUpdateRequestDto(
    school_code = schoolCode,
    bus_id = busId,
    route_id = routeId,
    driver_id = driverId,
    trip_id = tripId,
    status_type = eventType.name.lowercase(),
    priority = priority.name.lowercase(),
    message = message,
    latitude = latitude,
    longitude = longitude,
    accuracy = accuracy,
    sent_at = recordedAt
)
