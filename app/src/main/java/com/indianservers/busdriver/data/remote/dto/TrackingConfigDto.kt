package com.indianservers.busdriver.data.remote.dto

data class TrackingConfigDto(
    val location_update_interval_seconds: Int?,
    val minimum_distance_meters: Int?,
    val stationary_update_interval_seconds: Int?,
    val heartbeat_interval_seconds: Int?,
    val tracking_mode: String?
)
