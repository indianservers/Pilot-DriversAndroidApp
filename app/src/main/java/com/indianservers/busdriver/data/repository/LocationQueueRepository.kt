package com.indianservers.busdriver.data.repository

import com.indianservers.busdriver.data.local.dao.LocationUpdateDao
import com.indianservers.busdriver.data.local.dao.SyncLogDao
import com.indianservers.busdriver.data.local.entity.LocationUpdateEntity
import com.indianservers.busdriver.data.local.entity.SyncLogEntity
import com.indianservers.busdriver.data.remote.network.ApiResult
import com.indianservers.busdriver.domain.model.LocationBroadcastPayload
import com.indianservers.busdriver.domain.model.LocationSyncStatus
import com.indianservers.busdriver.domain.model.QueuedLocationUpdate
import com.indianservers.busdriver.domain.model.SyncLog
import com.indianservers.busdriver.domain.model.SyncSummary
import com.indianservers.busdriver.utils.DateTimeUtils
import com.indianservers.busdriver.utils.RetryUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

class LocationQueueRepository(
    private val locationUpdateDao: LocationUpdateDao,
    private val syncLogDao: SyncLogDao
) {
    fun observePendingCount(): Flow<Int> = locationUpdateDao.observePendingCount()

    fun observeFailedCount(): Flow<Int> = locationUpdateDao.observeFailedCount()

    fun observeSyncingCount(): Flow<Int> = locationUpdateDao.observeSyncingCount()

    fun observeRejectedCount(): Flow<Int> = locationUpdateDao.observeRejectedCount()

    fun observeSyncSummary(): Flow<SyncSummary> {
        return combine(
            locationUpdateDao.observePendingCount(),
            locationUpdateDao.observeSyncingCount(),
            locationUpdateDao.observeFailedCount(),
            locationUpdateDao.observeRejectedCount(),
            syncLogDao.observeLatestSyncLog()
        ) { pending, syncing, failed, rejected, latest ->
            SyncSummary(
                pendingCount = pending,
                syncingCount = syncing,
                syncedCount = 0,
                failedCount = failed,
                rejectedCount = rejected,
                lastSyncAtMillis = latest?.endedAtMillis ?: latest?.startedAtMillis,
                lastSyncMessage = latest?.message
            )
        }
    }

    suspend fun enqueue(update: QueuedLocationUpdate): ApiResult<Long> {
        if (update.tripId.isBlank()) {
            return ApiResult.Error("No server trip ID. Location not queued.")
        }
        val id = locationUpdateDao.insert(update.toEntity())
        return ApiResult.Success(id)
    }

    suspend fun enqueueFromBroadcastPayload(
        payload: LocationBroadcastPayload,
        reason: String?
    ): ApiResult<Long> {
        if (payload.tripId.isBlank()) {
            return ApiResult.Error("No server trip ID. Location not queued.")
        }
        val now = System.currentTimeMillis()
        return enqueue(
            QueuedLocationUpdate(
                id = 0L,
                schoolCode = payload.schoolCode,
                busId = payload.busId,
                routeId = payload.routeId,
                driverId = payload.driverId,
                tripId = payload.tripId,
                latitude = payload.location.latitude,
                longitude = payload.location.longitude,
                accuracy = payload.location.accuracyMeters,
                speed = payload.location.speedMetersPerSecond,
                bearing = payload.location.bearingDegrees,
                altitude = payload.location.altitudeMeters,
                recordedAt = DateTimeUtils.toIsoTimestamp(payload.location.recordedAtMillis),
                recordedAtMillis = payload.location.recordedAtMillis,
                sequenceNo = payload.sequenceNo,
                batteryPercent = payload.batteryPercent,
                networkType = payload.networkType,
                movementStatus = payload.movementStatus,
                source = "driver_android_app",
                syncStatus = LocationSyncStatus.PENDING,
                retryCount = 0,
                lastAttemptAtMillis = null,
                lastErrorMessage = reason,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun getPendingBatch(
        limit: Int,
        maxRetryCount: Int
    ): List<QueuedLocationUpdate> = locationUpdateDao.getPendingBatch(limit, maxRetryCount).map { it.toDomain() }

    suspend fun markSyncing(updates: List<QueuedLocationUpdate>) {
        val ids = updates.map { it.id }.filter { it > 0L }
        if (ids.isNotEmpty()) {
            locationUpdateDao.markSyncing(ids, System.currentTimeMillis())
        }
    }

    suspend fun markSynced(tripId: String, sequenceNumbers: List<Long>) {
        if (sequenceNumbers.isNotEmpty()) {
            locationUpdateDao.markSyncedByTripAndSequenceNumbers(tripId, sequenceNumbers, System.currentTimeMillis())
        }
    }

    suspend fun markRejected(tripId: String, sequenceNumbers: List<Long>, reason: String) {
        if (sequenceNumbers.isNotEmpty()) {
            locationUpdateDao.markRejectedByTripAndSequenceNumbers(
                tripId = tripId,
                sequenceNumbers = sequenceNumbers,
                reason = reason,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
    }

    suspend fun markFailed(updates: List<QueuedLocationUpdate>, errorMessage: String) {
        val ids = updates.map { it.id }.filter { it > 0L }
        if (ids.isNotEmpty()) {
            locationUpdateDao.markFailed(ids, errorMessage, System.currentTimeMillis())
        }
    }

    suspend fun resetStuckSyncing() {
        locationUpdateDao.resetStuckSyncing(System.currentTimeMillis())
    }

    suspend fun cleanupOldRecords(): Int {
        val now = System.currentTimeMillis()
        val syncedDeleted = locationUpdateDao.deleteSyncedOlderThan(
            now - TimeUnit.DAYS.toMillis(RetryUtils.SYNCED_LOCATION_RETENTION_DAYS)
        )
        val terminalDeleted = locationUpdateDao.deleteTerminalOldRecords(
            maxRetryCount = RetryUtils.LOCATION_SYNC_MAX_RETRY_COUNT,
            olderThanMillis = now - TimeUnit.DAYS.toMillis(RetryUtils.FAILED_LOCATION_RETENTION_DAYS)
        )
        val logsDeleted = syncLogDao.deleteOldLogs(
            now - TimeUnit.DAYS.toMillis(RetryUtils.SYNC_LOG_RETENTION_DAYS)
        )
        return syncedDeleted + terminalDeleted + logsDeleted
    }

    suspend fun logSync(log: SyncLog) {
        syncLogDao.insert(log.toEntity())
    }
}

fun LocationUpdateEntity.toDomain(): QueuedLocationUpdate = QueuedLocationUpdate(
    id = id,
    schoolCode = schoolCode,
    busId = busId,
    routeId = routeId,
    driverId = driverId,
    tripId = tripId,
    latitude = latitude,
    longitude = longitude,
    accuracy = accuracy,
    speed = speed,
    bearing = bearing,
    altitude = altitude,
    recordedAt = recordedAt,
    recordedAtMillis = recordedAtMillis,
    sequenceNo = sequenceNo,
    batteryPercent = batteryPercent,
    networkType = networkType,
    movementStatus = movementStatus,
    source = source,
    syncStatus = runCatching { LocationSyncStatus.valueOf(syncStatus) }.getOrDefault(LocationSyncStatus.FAILED),
    retryCount = retryCount,
    lastAttemptAtMillis = lastAttemptAtMillis,
    lastErrorMessage = lastErrorMessage,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

fun QueuedLocationUpdate.toEntity(): LocationUpdateEntity = LocationUpdateEntity(
    id = id,
    schoolCode = schoolCode,
    busId = busId,
    routeId = routeId,
    driverId = driverId,
    tripId = tripId,
    latitude = latitude,
    longitude = longitude,
    accuracy = accuracy,
    speed = speed,
    bearing = bearing,
    altitude = altitude,
    recordedAt = recordedAt,
    recordedAtMillis = recordedAtMillis,
    sequenceNo = sequenceNo,
    batteryPercent = batteryPercent,
    networkType = networkType,
    movementStatus = movementStatus,
    source = source,
    syncStatus = syncStatus.name,
    retryCount = retryCount,
    lastAttemptAtMillis = lastAttemptAtMillis,
    lastErrorMessage = lastErrorMessage,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

private fun SyncLog.toEntity(): SyncLogEntity = SyncLogEntity(
    id = id,
    syncType = syncType,
    status = status,
    message = message,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    recordsAttempted = recordsAttempted,
    recordsSucceeded = recordsSucceeded,
    recordsFailed = recordsFailed
)
