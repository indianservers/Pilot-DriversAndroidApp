package com.indianservers.busdriver.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.indianservers.busdriver.data.local.entity.SafetyEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SafetyEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: SafetyEventEntity)

    @Query(
        """
        SELECT * FROM safety_events
        WHERE status IN ('PENDING', 'FAILED')
        AND retryCount < :maxRetryCount
        ORDER BY
            CASE priority
                WHEN 'CRITICAL' THEN 0
                WHEN 'HIGH' THEN 1
                ELSE 2
            END,
            createdAtMillis ASC
        LIMIT :limit
        """
    )
    suspend fun getPendingSafetyEvents(limit: Int, maxRetryCount: Int): List<SafetyEventEntity>

    @Query("SELECT COUNT(*) FROM safety_events WHERE status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM safety_events WHERE status = 'FAILED'")
    fun observeFailedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM safety_events WHERE status = 'SENT'")
    fun observeSentCount(): Flow<Int>

    @Query("SELECT * FROM safety_events ORDER BY createdAtMillis DESC LIMIT 1")
    fun observeLatestSafetyEvent(): Flow<SafetyEventEntity?>

    @Query("UPDATE safety_events SET status = 'SENDING', updatedAtMillis = :updatedAtMillis WHERE localId IN (:localIds)")
    suspend fun markSending(localIds: List<String>, updatedAtMillis: Long)

    @Query("UPDATE safety_events SET status = 'SENT', serverEventId = :serverEventId, lastErrorMessage = NULL, updatedAtMillis = :updatedAtMillis WHERE localId = :localId")
    suspend fun markSent(localId: String, serverEventId: String?, updatedAtMillis: Long)

    @Query("UPDATE safety_events SET status = 'FAILED', retryCount = retryCount + 1, lastErrorMessage = :errorMessage, updatedAtMillis = :updatedAtMillis WHERE localId = :localId")
    suspend fun markFailed(localId: String, errorMessage: String, updatedAtMillis: Long)

    @Query("UPDATE safety_events SET status = 'REJECTED', lastErrorMessage = :reason, updatedAtMillis = :updatedAtMillis WHERE localId = :localId")
    suspend fun markRejected(localId: String, reason: String, updatedAtMillis: Long)

    @Query("DELETE FROM safety_events WHERE status = 'SENT' AND updatedAtMillis < :olderThanMillis")
    suspend fun deleteSentOlderThan(olderThanMillis: Long): Int
}
