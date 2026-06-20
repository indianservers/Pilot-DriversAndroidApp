package com.indianservers.busdriver.data.remote.dto

data class TripActionResponseDto(
    val success: Boolean,
    val message: String?,
    val trip_id: String?,
    val status: String?,
    val server_time: String?
)
