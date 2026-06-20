package com.indianservers.busdriver.domain.model

data class QueuedLocationUpdate(
    val id: Long,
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
    val source: String,
    val syncStatus: LocationSyncStatus,
    val retryCount: Int,
    val lastAttemptAtMillis: Long?,
    val lastErrorMessage: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
