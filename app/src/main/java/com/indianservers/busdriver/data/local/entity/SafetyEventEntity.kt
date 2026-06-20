package com.indianservers.busdriver.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "safety_events",
    indices = [
        Index(value = ["busId"]),
        Index(value = ["tripId"]),
        Index(value = ["status"]),
        Index(value = ["eventType"]),
        Index(value = ["createdAtMillis"])
    ]
)
data class SafetyEventEntity(
    @PrimaryKey val localId: String,
    val serverEventId: String?,
    val schoolCode: String,
    val busId: String,
    val routeId: String?,
    val driverId: String,
    val tripId: String?,
    val eventType: String,
    val priority: String,
    val message: String?,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Float?,
    val recordedAt: String,
    val recordedAtMillis: Long,
    val status: String,
    val retryCount: Int,
    val lastErrorMessage: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
