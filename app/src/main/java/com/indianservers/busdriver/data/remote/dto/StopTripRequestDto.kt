package com.indianservers.busdriver.data.remote.dto

data class StopTripRequestDto(
    val school_code: String,
    val bus_id: String,
    val route_id: String?,
    val driver_id: String,
    val trip_id: String,
    val end_latitude: Double?,
    val end_longitude: Double?,
    val stopped_at: String,
    val total_distance_meters: Float?
)
