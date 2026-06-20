package com.indianservers.busdriver.data.repository

import android.content.Context
import com.indianservers.busdriver.data.preferences.SessionManager
import com.indianservers.busdriver.data.remote.api.LocationBroadcastApiService
import com.indianservers.busdriver.data.remote.dto.BatchLocationItemDto
import com.indianservers.busdriver.data.remote.dto.BatchLocationUpdateRequestDto
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.data.remote.network.DynamicRetrofitFactory
import com.indianservers.busdriver.domain.model.BatchSyncResult
import com.indianservers.busdriver.domain.model.QueuedLocationUpdate
import com.indianservers.busdriver.domain.model.SyncLog
import com.indianservers.busdriver.utils.NetworkUtils
import com.indianservers.busdriver.utils.RetryUtils

class SyncRepository(
    private val context: Context,
    private val dynamicRetrofitFactory: DynamicRetrofitFactory,
    private val locationQueueRepository: LocationQueueRepository,
    private val sessionManager: SessionManager
) {
    suspend fun syncPendingLocations(
        batchSize: Int = RetryUtils.LOCATION_SYNC_BATCH_SIZE,
        maxRetryCount: Int = RetryUtils.LOCATION_SYNC_MAX_RETRY_COUNT
    ): ApiResult<BatchSyncResult> {
        if (!NetworkUtils.isNetworkAvailable(context)) {
            return ApiResult.Error("Network unavailable. Pending locations will sync later.")
        }
        val session = sessionManager.getCurrentSession()
        if (!session.isLoggedIn) {
            return ApiResult.Error("Please login again.")
        }

        locationQueueRepository.resetStuckSyncing()
        val initialBatch = locationQueueRepository.getPendingBatch(
            limit = batchSize.coerceIn(25, 50),
            maxRetryCount = maxRetryCount
        )
        if (initialBatch.isEmpty()) {
            return ApiResult.Success(
                BatchSyncResult(
                    success = true,
                    acceptedSequenceNumbers = emptyList(),
                    rejectedSequenceNumbers = emptyList(),
                    message = "No pending locations to sync.",
                    syncedCount = 0,
                    failedCount = 0
                )
            )
        }

        val tripId = initialBatch.first().tripId
        val batch = initialBatch.filter { it.tripId == tripId }
        val startedAt = System.currentTimeMillis()
        locationQueueRepository.markSyncing(batch)

        return try {
            val first = batch.first()
            val api = dynamicRetrofitFactory.createRetrofit().create(LocationBroadcastApiService::class.java)
            val response = api.batchUpdateLocations(
                BatchLocationUpdateRequestDto(
                    school_code = first.schoolCode,
                    bus_id = first.busId,
                    route_id = first.routeId,
                    driver_id = first.driverId,
                    trip_id = first.tripId,
                    updates = batch.map { it.toBatchItemDto() }
                )
            )

            if (response.code() == 401) {
                sessionManager.clearSession()
                val message = "Session expired. Please login again."
                locationQueueRepository.markFailed(batch, message)
                locationQueueRepository.logSync(log(startedAt, "FAILED", message, batch.size, 0, batch.size))
                return ApiResult.Error(message, code = 401)
            }
            if (response.code() == 429) {
                val message = "Server rate limit reached. App will retry later."
                locationQueueRepository.markFailed(batch, message)
                locationQueueRepository.logSync(log(startedAt, "FAILED", message, batch.size, 0, batch.size))
                return ApiResult.Error(message, code = 429)
            }

            val body = response.body()
            if (!response.isSuccessful || body == null || !body.success) {
                val message = body?.message ?: "Batch location sync failed."
                locationQueueRepository.markFailed(batch, message)
                locationQueueRepository.logSync(log(startedAt, "FAILED", message, batch.size, 0, batch.size))
                return ApiResult.Error(message, code = response.code())
            }

            val accepted = body.accepted_sequence_numbers
                ?: return ambiguousAckFailure(startedAt, batch)
            val rejected = body.rejected_sequence_numbers.orEmpty()
            val sent = batch.map { it.sequenceNo }.toSet()
            val acknowledged = (accepted + rejected).toSet()
            val unacknowledged = sent.minus(acknowledged).toList()

            locationQueueRepository.markSynced(tripId, accepted)
            locationQueueRepository.markRejected(tripId, rejected, body.message ?: "Server rejected location update.")
            val failedUnacked = batch.filter { it.sequenceNo in unacknowledged }
            if (failedUnacked.isNotEmpty()) {
                locationQueueRepository.markFailed(failedUnacked, "Server did not acknowledge sequence number.")
            }
            val successCount = accepted.size
            val failedCount = rejected.size + failedUnacked.size
            val message = body.message ?: "Batch sync complete."
            locationQueueRepository.logSync(log(startedAt, "SUCCESS", message, batch.size, successCount, failedCount))
            ApiResult.Success(
                BatchSyncResult(
                    success = true,
                    acceptedSequenceNumbers = accepted,
                    rejectedSequenceNumbers = rejected,
                    message = message,
                    syncedCount = successCount,
                    failedCount = failedCount
                )
            )
        } catch (exception: Exception) {
            val message = exception.message ?: "Batch location sync failed."
            locationQueueRepository.markFailed(batch, message)
            locationQueueRepository.logSync(log(startedAt, "FAILED", message, batch.size, 0, batch.size))
            ApiResult.Error(message, throwable = exception)
        }
    }

    private suspend fun ambiguousAckFailure(
        startedAt: Long,
        batch: List<QueuedLocationUpdate>
    ): ApiResult<BatchSyncResult> {
        val message = "Server did not return accepted sequence numbers."
        locationQueueRepository.markFailed(batch, message)
        locationQueueRepository.logSync(log(startedAt, "FAILED", message, batch.size, 0, batch.size))
        return ApiResult.Error(message)
    }

    private fun log(
        startedAt: Long,
        status: String,
        message: String?,
        attempted: Int,
        succeeded: Int,
        failed: Int
    ): SyncLog {
        return SyncLog(
            id = 0L,
            syncType = "LOCATION_BATCH",
            status = status,
            message = message,
            startedAtMillis = startedAt,
            endedAtMillis = System.currentTimeMillis(),
            recordsAttempted = attempted,
            recordsSucceeded = succeeded,
            recordsFailed = failed
        )
    }
}

private fun QueuedLocationUpdate.toBatchItemDto(): BatchLocationItemDto = BatchLocationItemDto(
    sequence_no = sequenceNo,
    latitude = latitude,
    longitude = longitude,
    accuracy = accuracy,
    speed = speed,
    bearing = bearing,
    altitude = altitude,
    recorded_at = recordedAt,
    battery_percent = batteryPercent,
    network_type = networkType,
    status = movementStatus,
    source = source
)
