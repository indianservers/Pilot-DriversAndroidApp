package com.indianservers.busdriver.data.remote.dto

data class LocationUpdateResponseDto(
    val success: Boolean,
    val message: String?,
    val server_time: String?,
    val accepted_sequence_no: Long?,
    val next_update_interval_seconds: Int?,
    val minimum_distance_meters: Int?,
    val stationary_update_interval_seconds: Int?,
    val heartbeat_interval_seconds: Int?,
    val tracking_mode: String?
)
