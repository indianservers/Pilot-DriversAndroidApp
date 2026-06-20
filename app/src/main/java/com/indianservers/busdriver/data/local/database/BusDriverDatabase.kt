package com.indianservers.busdriver.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.indianservers.busdriver.data.local.dao.BusConfigDao
import com.indianservers.busdriver.data.local.entity.BusConfigEntity

@Database(
    entities = [BusConfigEntity::class],
    version = 2,
    exportSchema = true
)
abstract class BusDriverDatabase : RoomDatabase() {
    abstract fun busConfigDao(): BusConfigDao
}
