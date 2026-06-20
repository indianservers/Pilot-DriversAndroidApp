package com.indianservers.busdriver.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.indianservers.busdriver.data.local.entity.LocationUpdateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationUpdateDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(update: LocationUpdateEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(updates: List<LocationUpdateEntity>): List<Long>

    @Query(
        """
        SELECT * FROM location_updates
        WHERE syncStatus IN ('PENDING', 'FAILED')
        AND retryCount < :maxRetryCount
        ORDER BY tripId ASC, sequenceNo ASC
        LIMIT :limit
        """
    )
    suspend fun getPendingBatch(limit: Int, maxRetryCount: Int): List<LocationUpdateEntity>

    @Query(
        """
        SELECT * FROM location_updates
        WHERE tripId = :tripId
        AND syncStatus IN ('PENDING', 'FAILED')
        AND retryCount < :maxRetryCount
        ORDER BY sequenceNo ASC
        LIMIT :limit
        """
    )
    suspend fun getPendingBatchForTrip(
        tripId: String,
        limit: Int,
        maxRetryCount: Int
    ): List<LocationUpdateEntity>

    @Query("SELECT COUNT(*) FROM location_updates WHERE syncStatus = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM location_updates WHERE syncStatus = 'FAILED'")
    fun observeFailedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM location_updates WHERE syncStatus = 'SYNCING'")
    fun observeSyncingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM location_updates WHERE syncStatus = 'REJECTED'")
    fun observeRejectedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM location_updates WHERE syncStatus = :status")
    suspend fun countByStatus(status: String): Int

    @Query(
        """
        UPDATE location_updates
        SET syncStatus = 'SYNCING',
            lastAttemptAtMillis = :attemptAtMillis,
            updatedAtMillis = :attemptAtMillis
        WHERE id IN (:ids)
        """
    )
    suspend fun markSyncing(ids: List<Long>, attemptAtMillis: Long)

    @Query(
        """
        UPDATE location_updates
        SET syncStatus = 'SYNCED',
            updatedAtMillis = :syncedAtMillis,
            lastErrorMessage = NULL
        WHERE tripId = :tripId
        AND sequenceNo IN (:sequenceNumbers)
        """
    )
    suspend fun markSyncedByTripAndSequenceNumbers(
        tripId: String,
        sequenceNumbers: List<Long>,
        syncedAtMillis: Long
    )

    @Query(
        """
        UPDATE location_updates
        SET syncStatus = 'REJECTED',
            updatedAtMillis = :updatedAtMillis,
            lastErrorMessage = :reason
        WHERE tripId = :tripId
        AND sequenceNo IN (:sequenceNumbers)
        """
    )
    suspend fun markRejectedByTripAndSequenceNumbers(
        tripId: String,
        sequenceNumbers: List<Long>,
        reason: String,
        updatedAtMillis: Long
    )

    @Query(
        """
        UPDATE location_updates
        SET syncStatus = 'FAILED',
            retryCount = retryCount + 1,
            lastErrorMessage = :errorMessage,
            updatedAtMillis = :updatedAtMillis
        WHERE id IN (:ids)
        """
    )
    suspend fun markFailed(ids: List<Long>, errorMessage: String, updatedAtMillis: Long)

    @Query(
        """
        UPDATE location_updates
        SET syncStatus = 'PENDING',
            updatedAtMillis = :updatedAtMillis
        WHERE syncStatus = 'SYNCING'
        """
    )
    suspend fun resetStuckSyncing(updatedAtMillis: Long)

    @Query(
        """
        DELETE FROM location_updates
        WHERE syncStatus = 'SYNCED'
        AND updatedAtMillis < :olderThanMillis
        """
    )
    suspend fun deleteSyncedOlderThan(olderThanMillis: Long): Int

    @Query(
        """
        DELETE FROM location_updates
        WHERE syncStatus IN ('REJECTED', 'FAILED')
        AND retryCount >= :maxRetryCount
        AND updatedAtMillis < :olderThanMillis
        """
    )
    suspend fun deleteTerminalOldRecords(maxRetryCount: Int, olderThanMillis: Long): Int
}
