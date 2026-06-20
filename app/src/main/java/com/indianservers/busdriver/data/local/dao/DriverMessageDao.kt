package com.indianservers.busdriver.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.indianservers.busdriver.data.local.entity.DriverMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DriverMessageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: DriverMessageEntity)

    @Query("SELECT * FROM driver_messages ORDER BY receivedAtMillis DESC LIMIT 1")
    fun observeLatestMessage(): Flow<DriverMessageEntity?>

    @Query("SELECT * FROM driver_messages ORDER BY receivedAtMillis DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<DriverMessageEntity>

    @Query("UPDATE driver_messages SET isRead = 1 WHERE messageId = :messageId")
    suspend fun markRead(messageId: String)

    @Query("DELETE FROM driver_messages WHERE receivedAtMillis < :olderThanMillis")
    suspend fun deleteOldMessages(olderThanMillis: Long): Int
}
