package com.indianservers.busdriver.data.repository

import android.content.Context
import com.indianservers.busdriver.data.local.dao.SafetyEventDao
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.domain.model.SafetyEventStatus
import com.indianservers.busdriver.domain.model.SafetySyncSummary
import com.indianservers.busdriver.utils.NetworkUtils
import com.indianservers.busdriver.utils.RetryUtils

class SafetySyncRepository(
    private val context: Context,
    private val safetyEventDao: SafetyEventDao,
    private val safetyRepository: SafetyRepository
) {
    suspend fun syncPendingSafetyEvents(
        limit: Int = RetryUtils.SAFETY_EVENT_SYNC_LIMIT,
        maxRetryCount: Int = RetryUtils.SAFETY_EVENT_MAX_RETRY_COUNT
    ): ApiResult<SafetySyncSummary> {
        if (!NetworkUtils.isNetworkAvailable(context)) {
            return ApiResult.Error("Network unavailable. Safety events will sync later.")
        }
        val events = safetyEventDao.getPendingSafetyEvents(limit, maxRetryCount).map { it.toDomain() }
        if (events.isEmpty()) {
            return ApiResult.Success(SafetySyncSummary(0, 0, 0, null, null, "No pending safety events.", null))
        }
        var sent = 0
        var failed = 0
        var lastMessage: String? = null
        for (event in events) {
            val result = safetyRepository.sendEventToServer(
                event = event,
                isEmergency = event.priority.name == "CRITICAL" ||
                    event.eventType.name in setOf("BREAKDOWN", "ACCIDENT", "MEDICAL")
            )
            when (result) {
                is ApiResult.Success -> sent++
                is ApiResult.Error -> {
                    failed++
                    lastMessage = result.message
                    if (result.code == 401 || result.code == 429) break
                }
                ApiResult.Loading -> Unit
            }
        }
        val latest = events.lastOrNull()
        return ApiResult.Success(
            SafetySyncSummary(
                pendingCount = events.size - sent,
                failedCount = failed,
                sentCount = sent,
                lastEventType = latest?.eventType,
                lastEventStatus = if (failed > 0) SafetyEventStatus.FAILED else SafetyEventStatus.SENT,
                lastEventMessage = lastMessage ?: "Safety sync complete.",
                lastEventAtMillis = latest?.recordedAtMillis
            )
        )
    }
}
