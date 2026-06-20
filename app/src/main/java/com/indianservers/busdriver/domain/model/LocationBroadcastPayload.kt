package com.indianservers.busdriver.domain.model

data class LocationBroadcastPayload(
    val schoolCode: String,
    val busId: String,
    val routeId: String?,
    val driverId: String,
    val tripId: String,
    val location: BusLocation,
    val sequenceNo: Long,
    val batteryPercent: Int?,
    val networkType: String?,
    val movementStatus: String
)
