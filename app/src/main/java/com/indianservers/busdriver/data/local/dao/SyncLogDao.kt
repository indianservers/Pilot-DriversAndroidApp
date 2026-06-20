package com.indianservers.busdriver.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.indianservers.busdriver.data.local.entity.SyncLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncLogDao {
    @Insert
    suspend fun insert(log: SyncLogEntity): Long

    @Query("SELECT * FROM sync_logs ORDER BY startedAtMillis DESC LIMIT 1")
    fun observeLatestSyncLog(): Flow<SyncLogEntity?>

    @Query("SELECT * FROM sync_logs ORDER BY startedAtMillis DESC LIMIT :limit")
    suspend fun getRecentLogs(limit: Int): List<SyncLogEntity>

    @Query("DELETE FROM sync_logs WHERE startedAtMillis < :olderThanMillis")
    suspend fun deleteOldLogs(olderThanMillis: Long): Int
}
