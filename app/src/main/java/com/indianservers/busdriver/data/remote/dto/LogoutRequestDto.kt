package com.indianservers.busdriver.data.remote.dto

data class LogoutRequestDto(
    val school_code: String,
    val driver_id: String,
    val device_id: String
)
