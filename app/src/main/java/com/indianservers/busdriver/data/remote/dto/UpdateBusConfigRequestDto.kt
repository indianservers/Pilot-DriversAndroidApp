package com.indianservers.busdriver.data.remote.dto

data class UpdateBusConfigRequestDto(
    val school_code: String,
    val bus_id: String,
    val driver_id: String,
    val bus_number: String,
    val capacity: Int?,
    val bus_type: String?,
    val helper_name: String?,
    val helper_mobile: String?,
    val emergency_contact: String?,
    val morning_trip_enabled: Boolean,
    val evening_trip_enabled: Boolean,
    val location_update_interval_seconds: Int,
    val minimum_distance_meters: Int,
    val stationary_update_interval_seconds: Int,
    val heartbeat_interval_seconds: Int,
    val tracking_mode: String
)
