package com.indianservers.busdriver.data.remote.dto

data class ResumeTripRequestDto(
    val school_code: String,
    val bus_id: String,
    val route_id: String?,
    val driver_id: String,
    val trip_id: String,
    val resumed_at: String,
    val latitude: Double?,
    val longitude: Double?
)
