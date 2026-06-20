package com.indianservers.busdriver.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "location_updates",
    indices = [
        Index(value = ["tripId"]),
        Index(value = ["busId"]),
        Index(value = ["syncStatus"]),
        Index(value = ["sequenceNo"]),
        Index(value = ["createdAtMillis"]),
        Index(value = ["tripId", "sequenceNo"], unique = true)
    ]
)
data class LocationUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val schoolCode: String,
    val busId: String,
    val routeId: String?,
    val driverId: String,
    val tripId: String,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float?,
    val speed: Float?,
    val bearing: Float?,
    val altitude: Double?,
    val recordedAt: String,
    val recordedAtMillis: Long,
    val sequenceNo: Long,
    val batteryPercent: Int?,
    val networkType: String?,
    val movementStatus: String,
    val source: String = "driver_android_app",
    val syncStatus: String,
    val retryCount: Int = 0,
    val lastAttemptAtMillis: Long? = null,
    val lastErrorMessage: String? = null,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
