package com.indianservers.busdriver.data.remote.dto

data class LoginResponseDto(
    val success: Boolean,
    val message: String?,
    val token: String?,
    val refresh_token: String?,
    val driver: DriverDto?,
    val assigned_buses: List<AssignedBusDto>?
)
