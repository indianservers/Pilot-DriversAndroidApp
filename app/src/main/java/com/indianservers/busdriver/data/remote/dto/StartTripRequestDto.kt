package com.indianservers.busdriver.data.remote.dto

data class StartTripRequestDto(
    val school_code: String,
    val bus_id: String,
    val route_id: String?,
    val driver_id: String,
    val trip_type: String,
    val start_latitude: Double?,
    val start_longitude: Double?,
    val started_at: String,
    val device_id: String
)
