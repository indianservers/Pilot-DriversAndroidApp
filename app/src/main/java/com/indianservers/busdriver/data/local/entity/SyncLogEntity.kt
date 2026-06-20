package com.indianservers.busdriver.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sync_logs",
    indices = [
        Index(value = ["syncType"]),
        Index(value = ["status"]),
        Index(value = ["startedAtMillis"])
    ]
)
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val syncType: String,
    val status: String,
    val message: String?,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val recordsAttempted: Int,
    val recordsSucceeded: Int,
    val recordsFailed: Int
)
