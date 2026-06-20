package com.indianservers.busdriver.data.remote.dto

data class BusConfigDto(
    val school_code: String?,
    val bus_id: String,
    val bus_number: String,
    val route_id: String?,
    val route_name: String?,
    val capacity: Int?,
    val bus_type: String?,
    val driver_id: String?,
    val driver_mobile: String?,
    val helper_name: String?,
    val helper_mobile: String?,
    val emergency_contact: String?,
    val morning_trip_enabled: Boolean?,
    val evening_trip_enabled: Boolean?,
    val tracking_config: TrackingConfigDto?,
    val updated_at: String?
)
