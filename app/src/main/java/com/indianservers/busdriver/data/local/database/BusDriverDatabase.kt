package com.indianservers.busdriver.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.indianservers.busdriver.data.local.dao.BusConfigDao
import com.indianservers.busdriver.data.local.dao.LocationUpdateDao
import com.indianservers.busdriver.data.local.dao.SyncLogDao
import com.indianservers.busdriver.data.local.dao.TripDao
import com.indianservers.busdriver.data.local.entity.BusConfigEntity
import com.indianservers.busdriver.data.local.entity.LocationUpdateEntity
import com.indianservers.busdriver.data.local.entity.SyncLogEntity
import com.indianservers.busdriver.data.local.entity.TripEntity

@Database(
    entities = [
        BusConfigEntity::class,
        TripEntity::class,
        LocationUpdateEntity::class,
        SyncLogEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class BusDriverDatabase : RoomDatabase() {
    abstract fun busConfigDao(): BusConfigDao
    abstract fun tripDao(): TripDao
    abstract fun locationUpdateDao(): LocationUpdateDao
    abstract fun syncLogDao(): SyncLogDao
}
