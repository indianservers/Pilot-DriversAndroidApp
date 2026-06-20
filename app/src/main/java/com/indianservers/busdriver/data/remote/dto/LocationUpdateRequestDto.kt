package com.indianservers.busdriver.data.remote.dto

data class LocationUpdateRequestDto(
    val school_code: String,
    val bus_id: String,
    val route_id: String?,
    val driver_id: String,
    val trip_id: String,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float?,
    val speed: Float?,
    val bearing: Float?,
    val altitude: Double?,
    val recorded_at: String,
    val sequence_no: Long,
    val battery_percent: Int?,
    val network_type: String?,
    val status: String,
    val source: String = "driver_android_app"
)
