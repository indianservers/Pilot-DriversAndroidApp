package com.indianservers.busdriver.data.remote.dto

data class DriverMessageResponseDto(
    val success: Boolean,
    val message: String?,
    val driver_message: DriverMessageDto?
)
