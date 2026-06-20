package com.indianservers.busdriver.domain.model

data class BusConfig(
    val schoolCode: String,
    val busId: String,
    val busNumber: String,
    val routeId: String?,
    val routeName: String?,
    val capacity: Int?,
    val busType: BusType,
    val driverId: String?,
    val driverMobile: String?,
    val helperName: String?,
    val helperMobile: String?,
    val emergencyContact: String?,
    val morningTripEnabled: Boolean,
    val eveningTripEnabled: Boolean,
    val trackingConfig: TrackingConfig,
    val updatedAt: String?
)
