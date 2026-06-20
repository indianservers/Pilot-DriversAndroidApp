package com.indianservers.busdriver.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trips",
    indices = [
        Index(value = ["serverTripId"]),
        Index(value = ["busId"]),
        Index(value = ["status"])
    ]
)
data class TripEntity(
    @PrimaryKey val localId: String,
    val serverTripId: String?,
    val schoolCode: String,
    val busId: String,
    val routeId: String?,
    val driverId: String,
    val tripType: String,
    val status: String,
    val startedAt: String?,
    val pausedAt: String?,
    val resumedAt: String?,
    val stoppedAt: String?,
    val startLatitude: Double?,
    val startLongitude: Double?,
    val endLatitude: Double?,
    val endLongitude: Double?,
    val totalDistanceMeters: Float?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
