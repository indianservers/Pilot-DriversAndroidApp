package com.indianservers.busdriver.data.remote.dto

data class PauseTripRequestDto(
    val school_code: String,
    val bus_id: String,
    val route_id: String?,
    val driver_id: String,
    val trip_id: String,
    val paused_at: String,
    val latitude: Double?,
    val longitude: Double?
)
