package com.indianservers.busdriver.data.remote.dto

data class SafetyEventResponseDto(
    val success: Boolean,
    val message: String?,
    val event_id: String?,
    val server_time: String?,
    val status: String?
)
