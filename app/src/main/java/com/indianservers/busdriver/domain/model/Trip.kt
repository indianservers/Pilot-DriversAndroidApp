package com.indianservers.busdriver.domain.model

data class Trip(
    val localId: String,
    val serverTripId: String?,
    val schoolCode: String,
    val busId: String,
    val routeId: String?,
    val driverId: String,
    val tripType: TripType,
    val status: TripStatus,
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
