package com.indianservers.busdriver.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.indianservers.busdriver.data.local.entity.BusConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BusConfigDao {
    @Query("SELECT * FROM bus_config WHERE busId = :busId LIMIT 1")
    fun observeBusConfig(busId: String): Flow<BusConfigEntity?>

    @Query("SELECT * FROM bus_config WHERE busId = :busId LIMIT 1")
    suspend fun getBusConfig(busId: String): BusConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBusConfig(entity: BusConfigEntity)

    @Query("DELETE FROM bus_config WHERE busId = :busId")
    suspend fun deleteBusConfig(busId: String)

    @Query("DELETE FROM bus_config")
    suspend fun clearAll()
}
