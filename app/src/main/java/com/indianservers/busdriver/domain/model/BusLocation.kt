package com.indianservers.busdriver.domain.model

data class BusLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val speedMetersPerSecond: Float?,
    val bearingDegrees: Float?,
    val altitudeMeters: Double?,
    val recordedAtMillis: Long,
    val provider: String?,
    val isMockLocation: Boolean = false
)
