package com.indianservers.busdriver.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.indianservers.busdriver.data.local.entity.TripEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Query(
        """
        SELECT * FROM trips
        WHERE busId = :busId
        AND status IN ('STARTING', 'RUNNING', 'PAUSING', 'PAUSED', 'RESUMING', 'STOPPING')
        ORDER BY updatedAtMillis DESC
        LIMIT 1
        """
    )
    fun observeActiveTrip(busId: String): Flow<TripEntity?>

    @Query(
        """
        SELECT * FROM trips
        WHERE busId = :busId
        AND status IN ('STARTING', 'RUNNING', 'PAUSING', 'PAUSED', 'RESUMING', 'STOPPING')
        ORDER BY updatedAtMillis DESC
        LIMIT 1
        """
    )
    suspend fun getActiveTrip(busId: String): TripEntity?

    @Query("SELECT * FROM trips WHERE localId = :localId LIMIT 1")
    suspend fun getTripByLocalId(localId: String): TripEntity?

    @Query("SELECT * FROM trips WHERE serverTripId = :serverTripId LIMIT 1")
    suspend fun getTripByServerTripId(serverTripId: String): TripEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrip(trip: TripEntity)

    @Query("UPDATE trips SET status = :status, updatedAtMillis = :updatedAtMillis WHERE localId = :localId")
    suspend fun updateTripStatus(localId: String, status: String, updatedAtMillis: Long)

    @Query("DELETE FROM trips WHERE stoppedAt IS NOT NULL AND updatedAtMillis < :olderThanMillis")
    suspend fun deleteOldStoppedTrips(olderThanMillis: Long)
}
