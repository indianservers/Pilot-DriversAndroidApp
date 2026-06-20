package com.indianservers.busdriver.data.remote.dto

data class StartTripResponseDto(
    val success: Boolean,
    val message: String?,
    val trip_id: String?,
    val tracking_config: TrackingConfigDto?
)
