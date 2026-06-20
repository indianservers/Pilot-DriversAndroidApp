package com.indianservers.busdriver.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bus_config")
data class BusConfigEntity(
    @PrimaryKey val busId: String,
    val schoolCode: String,
    val busNumber: String,
    val routeId: String?,
    val routeName: String?,
    val capacity: Int?,
    val busType: String,
    val driverId: String?,
    val driverMobile: String?,
    val helperName: String?,
    val helperMobile: String?,
    val emergencyContact: String?,
    val morningTripEnabled: Boolean,
    val eveningTripEnabled: Boolean,
    val locationUpdateIntervalSeconds: Int,
    val minimumDistanceMeters: Int,
    val stationaryUpdateIntervalSeconds: Int,
    val heartbeatIntervalSeconds: Int,
    val trackingMode: String,
    val updatedAt: String?,
    val cachedAt: Long
)
